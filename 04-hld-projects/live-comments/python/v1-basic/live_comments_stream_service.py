"""Live comments v1: public boundary plus the in-memory core.

A bounded append-only comment log per stream, synchronous fan-out to
subscribers with bounded-queue backpressure, and cursor-based replay.
Behaves exactly like the Java v1.

Boundary mapping (public interface names kept): create(owner_id, payload)
posts a comment by owner_id to the default stream and returns its id;
get_by_id(id) fetches a comment body; mutate(id, payload, key) edits a
comment body, idempotent per key.
"""
import threading
import uuid
from dataclasses import dataclass
from datetime import datetime
from enum import Enum
from typing import Dict, List, Optional, Protocol


class LiveCommentsStreamService(Protocol):
    """Live Comments System - v1 service boundary."""

    def create(self, owner_id: str, payload: str) -> str: ...
    def get_by_id(self, object_id: str) -> Optional[str]: ...
    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None: ...


@dataclass
class Comment:
    """A single comment in a stream's append-only log."""
    comment_id: str
    stream_id: str
    author_id: str
    body: str
    cursor: str          # "p01:<12-digit monotonic seq>"
    server_ts: datetime
    visible: bool = True  # moderation flag


class SubscriberStatus(str, Enum):
    ACTIVE = "active"
    LAGGED = "lagged"


class Subscriber:
    """A fan-out target with a bounded pending queue (backpressure).
    When more than max_pending comments queue up, the subscriber is marked
    lagged and stops receiving pushes; it must catch up via the replay
    cursor and resubscribe (v2 adds flow-control protocols)."""

    def __init__(self, subscriber_id: str, max_pending: int) -> None:
        if max_pending <= 0:
            raise ValueError("max_pending must be positive")
        self.subscriber_id = subscriber_id
        self._max_pending = max_pending
        self._pending: List[Comment] = []
        self._status = SubscriberStatus.ACTIVE
        self._lock = threading.Lock()

    def offer(self, comment: Comment) -> bool:
        """Queue a comment; returns False (and lags) on overflow."""
        with self._lock:
            if self._status == SubscriberStatus.LAGGED:
                return False
            if len(self._pending) >= self._max_pending:
                self._status = SubscriberStatus.LAGGED
                self._pending.clear()  # must re-fetch through the replay path
                return False
            self._pending.append(comment)
            return True

    def poll(self) -> List[Comment]:
        """Drain everything queued so far."""
        with self._lock:
            drained = list(self._pending)
            self._pending.clear()
            return drained

    @property
    def status(self) -> SubscriberStatus:
        with self._lock:
            return self._status

    def resume(self) -> None:
        """Rejoin after catching up through the replay path."""
        with self._lock:
            self._status = SubscriberStatus.ACTIVE

    def pending_count(self) -> int:
        with self._lock:
            return len(self._pending)


@dataclass
class ReplayResult:
    """Result of a replay call; gap=True means the cursor fell out of the buffer."""
    comments: List[Comment]
    gap: bool


class _StreamLog:
    def __init__(self) -> None:
        self.comments: List[Comment] = []
        self.subscribers: Dict[str, Subscriber] = {}
        self.next_seq = 0


class InMemoryLiveCommentsStreamService:
    """In-memory v1 core for live comments.

    Cursors follow DESIGN.md: "<partition>:<12-digit seq>", v1 uses the
    single partition p01. The per-stream log retains the last 2,000
    comments (the DESIGN replay window); replaying from an evicted cursor
    reports a gap instead of silently skipping.
    """

    DEFAULT_STREAM = "default"
    REPLAY_RETENTION = 2000
    _PARTITION = "p01"

    def __init__(self) -> None:
        self._streams: Dict[str, _StreamLog] = {}
        self._comments_by_id: Dict[str, Comment] = {}
        self._applied_mutations: set = set()
        self._lock = threading.Lock()

    # --- stream-level core --------------------------------------------------
    def post_comment(self, stream_id: str, author_id: str, body: str) -> Comment:
        if not body or not body.strip():
            raise ValueError("comment body is required")
        with self._lock:
            log = self._streams.setdefault(stream_id, _StreamLog())
            log.next_seq += 1
            comment = Comment(
                comment_id=str(uuid.uuid4()),
                stream_id=stream_id,
                author_id=author_id,
                body=body,
                cursor=self._format_cursor(log.next_seq),
                server_ts=datetime.now(),
            )
            log.comments.append(comment)
            if len(log.comments) > self.REPLAY_RETENTION:
                log.comments.pop(0)
            self._comments_by_id[comment.comment_id] = comment
            for subscriber in log.subscribers.values():
                subscriber.offer(comment)  # overflow lags that subscriber only
            return comment

    def subscribe(self, stream_id: str, subscriber: Subscriber) -> None:
        with self._lock:
            self._streams.setdefault(stream_id, _StreamLog()) \
                .subscribers[subscriber.subscriber_id] = subscriber

    def unsubscribe(self, stream_id: str, subscriber_id: str) -> None:
        with self._lock:
            log = self._streams.get(stream_id)
            if log is not None:
                log.subscribers.pop(subscriber_id, None)

    def replay(self, stream_id: str, cursor: Optional[str], limit: int) -> ReplayResult:
        """Comments strictly after the cursor (oldest first), up to limit.
        A null/empty cursor replays from the oldest retained comment.
        gap=True means the cursor is older than the retained window."""
        with self._lock:
            log = self._streams.get(stream_id)
            if log is None or limit <= 0:
                return ReplayResult([], False)
            if not cursor:
                return ReplayResult(list(log.comments[:limit]), False)
            after_seq = self._parse_seq(cursor)
            # Gap check: the cursor points before the oldest retained comment.
            if log.comments and after_seq < self._parse_seq(log.comments[0].cursor) - 1:
                return ReplayResult([], True)
            result = [c for c in log.comments
                      if self._parse_seq(c.cursor) > after_seq][:limit]
            return ReplayResult(result, False)

    def _format_cursor(self, seq: int) -> str:
        return f"{self._PARTITION}:{seq:012d}"

    @staticmethod
    def _parse_seq(cursor: str) -> int:
        partition, _, seq = cursor.partition(":")
        if not seq:
            raise ValueError(f"malformed cursor: {cursor}")
        return int(seq)

    # --- LiveCommentsStreamService boundary ---------------------------------
    def create(self, owner_id: str, payload: str) -> str:
        return self.post_comment(self.DEFAULT_STREAM, owner_id, payload).comment_id

    def get_by_id(self, object_id: str) -> Optional[str]:
        comment = self._comments_by_id.get(object_id)
        if comment is None or not comment.visible:
            return None
        return comment.body

    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        """Edit a comment body once per idempotency key; replays are no-ops."""
        with self._lock:
            if idempotency_key in self._applied_mutations:
                return
            comment = self._comments_by_id.get(object_id)
            if comment is not None:
                comment.body = mutation_payload
            self._applied_mutations.add(idempotency_key)

    def set_visible(self, comment_id: str, visible: bool) -> None:
        """Moderation: hide/unhide a comment (kept in the log for audit)."""
        with self._lock:
            comment = self._comments_by_id.get(comment_id)
            if comment is None:
                raise ValueError(f"unknown comment: {comment_id}")
            comment.visible = visible
