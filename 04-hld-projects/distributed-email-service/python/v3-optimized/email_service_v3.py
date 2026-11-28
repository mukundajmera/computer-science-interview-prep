"""v3-optimized email service.

Builds on v2-extended (async fail-closed ingestion, outbound rate limiting,
order-independent threading) with the three optimizations the project docs
name:

1. Per-user partitioned search index (PITFALLS #2, global search index
   bottleneck): searchable documents live in a PerUserSearchIndex
   partitioned by user_id - a query only ever touches the searching user's
   own partition, so write contention and scan cost stay local to one user
   instead of a single monolithic index for the whole user base. Search
   semantics are exactly v2's (Inbox/Sent/Drafts, case-insensitive substring
   over subject/body/sender, same result order): the partition is lazily
   reconciled at search time, so messages added directly to a folder
   (Drafts), edited bodies, and deleted messages are all reflected.
2. Real-time new-mail notifications (FOLLOW-UPS #1): a NotificationService
   (the Redis Pub/Sub stand-in) publishes a small NEW_MAIL payload -
   {"type", "folder", "unread_count"} - to a user's subscribers the moment
   the delivery pipeline writes the message, so clients wait on a push
   instead of polling. Subscribers are isolated: a raising listener is
   counted and skipped, never blocking delivery or other listeners.
3. Body offload to object storage (PITFALLS #4): raw bodies are written to
   a simulated object store and mailbox metadata keeps only the pointer
   (body_ref); EmailMessage.body lazy-loads from the store on first
   access. One physical copy per message: the sender's Sent copy and every
   recipient copy carry the same body_ref (the "50 recipients, 50 copies?"
   probe - no). Inbound ingestion offloads BEFORE enqueuing (payload
   durable before the 250 OK) and fails closed (returns False, a transient
   4xx) if the store is unavailable, matching the v2 queue-outage
   contract. If the queue is down after a successful offload the orphaned
   body is left for object-store lifecycle GC (not simulated).

Only EmailMessage instances of the v3 class are offloaded; v1/v2-typed
messages pass through with their inline bodies (indexing and
notifications still apply).

Two hardening changes over v2's pipeline:
- The rate limiter checks quota WITHOUT consuming a slot before the body
  offload, and records the send only after the offload succeeded, so a
  fail-closed store outage never burns a sender's quota.
- The async worker delivers each queued entry independently: a failing
  delivery is requeued (held in memory if the queue itself is down) and
  dead-lettered after max_inbound_attempts (default 3), so one bad
  message can neither block nor silently drop the rest of a batch.
"""

import copy
import uuid
from typing import Callable, Dict, List, Optional

from email_service_v2 import (
    EmailMessage as EmailMessageV2,
    EmailService as EmailServiceV2,
    IngestionQueue,
    QueueUnavailableError,
    RateLimitExceededError,
)
from thread_aggregator_v3 import ThreadAggregator  # noqa: F401  (re-exported)


class ObjectStoreError(Exception):
    """Raised when the simulated object store is unavailable (injected)."""


class ObjectStore:
    """Simulated object store (S3 stand-in) for raw email bodies, with a
    failure-injection hook and a put counter for storage-amplification
    tests."""

    def __init__(self, bucket: str = "email-bodies"):
        self.bucket = bucket
        self.objects: Dict[str, str] = {}
        self.put_count = 0
        self._fail_next = 0

    def inject_failures(self, count: int) -> None:
        self._fail_next = count

    def put(self, data: str) -> str:
        if self._fail_next > 0:
            self._fail_next -= 1
            raise ObjectStoreError("simulated object-store outage")
        uri = f"s3://{self.bucket}/{uuid.uuid4()}"
        self.objects[uri] = data
        self.put_count += 1
        return uri

    def get(self, uri: str) -> str:
        return self.objects[uri]


class EmailMessage(EmailMessageV2):
    """v3 message: the body can be offloaded to the object store, in which
    case the instance keeps only body_ref and .body lazy-loads (and
    caches) the content on first access."""

    def __init__(self, *args, **kwargs):
        self._body: Optional[str] = ""
        self.body_ref: Optional[str] = None
        self._object_store: Optional[ObjectStore] = None
        super().__init__(*args, **kwargs)  # sets .body via the setter

    @property
    def body(self) -> str:
        if self._body is None:
            self._body = self._object_store.get(self.body_ref)
        return self._body

    @body.setter
    def body(self, value: str) -> None:
        self._body = value

    def peek_body(self) -> str:
        """Body text without caching it on this instance. Indexing reads
        bodies through here so an offloaded body is not re-materialized
        into the metadata copy."""
        if self._body is not None:
            return self._body
        return self._object_store.get(self.body_ref)

    def offload_body_to(self, store: ObjectStore, body_ref: str) -> None:
        """Point this message at an already-stored body and drop the
        inline copy."""
        self._object_store = store
        self.body_ref = body_ref
        self._body = None

    def __deepcopy__(self, memo):
        # Copies share the object store (never deep-copied) and the
        # body_ref: one physical body per message, however many copies.
        cls = self.__class__
        out = cls.__new__(cls)
        memo[id(self)] = out
        for key, value in self.__dict__.items():
            if key == "_object_store":
                out.__dict__[key] = value
            else:
                out.__dict__[key] = copy.deepcopy(value, memo)
        return out


class NotificationService:
    """Pub/sub stand-in (FOLLOW-UPS #1): subscribers get a small NEW_MAIL
    payload the moment a message lands, so clients never poll."""

    def __init__(self):
        self._subscribers: Dict[str, List[Callable[[dict], None]]] = {}
        self.listener_error_count = 0

    def subscribe(self, user_id: str, listener: Callable[[dict], None]) -> None:
        self._subscribers.setdefault(user_id, []).append(listener)

    def unsubscribe(self, user_id: str, listener: Callable[[dict], None]) -> None:
        listeners = self._subscribers.get(user_id, [])
        if listener in listeners:
            listeners.remove(listener)

    def publish(self, user_id: str, event: dict) -> None:
        for listener in list(self._subscribers.get(user_id, [])):
            try:
                listener(event)
            except Exception:
                # Subscriber isolation: a broken listener must never block
                # mail delivery or other subscribers (at-most-once push).
                self.listener_error_count += 1


class PerUserSearchIndex:
    """Search partitioned by user_id (PITFALLS #2): each user's searchable
    documents form an independent partition - a query touches only the
    searching user's partition, never a global index. The match predicate
    is exactly v2's (case-insensitive substring over subject/body/sender).
    """

    def __init__(self):
        # user_id -> {message_id: {"subject","body","sender"}}
        self.partitions: Dict[str, Dict[str, dict]] = {}

    def index_message(self, user_id: str, message) -> None:
        if isinstance(message, EmailMessage):
            body = message.peek_body()  # never re-materialize an offloaded body
        else:
            body = message.body  # v1/v2-typed message: body is inline
        self.partitions.setdefault(user_id, {})[message.message_id] = {
            "subject": message.subject,
            "body": body,
            "sender": message.sender,
        }

    def matching_ids(self, user_id: str, query_lower: str) -> set:
        out = set()
        for message_id, doc in self.partitions.get(user_id, {}).items():
            if (query_lower in doc["subject"].lower()
                    or query_lower in doc["body"].lower()
                    or query_lower in doc["sender"].lower()):
                out.add(message_id)
        return out

    def partition_size(self, user_id: str) -> int:
        return len(self.partitions.get(user_id, {}))

    def partition_count(self) -> int:
        return len(self.partitions)

    def reconcile(self, user_id: str, searchable_messages) -> None:
        """Refreshes the user's partition against the messages currently in
        the searched folders: indexes new or edited messages (exact v2
        semantics for direct Drafts adds and body edits) and drops entries
        for messages no longer searchable (deleted/trashed), keeping the
        partition bounded and never stale."""
        partition = self.partitions.setdefault(user_id, {})
        live_ids = set()
        for message in searchable_messages:
            live_ids.add(message.message_id)
            body = (message.peek_body() if isinstance(message, EmailMessage)
                    else message.body)
            doc = partition.get(message.message_id)
            if (doc is None or doc["subject"] != message.subject
                    or doc["body"] != body or doc["sender"] != message.sender):
                self.index_message(user_id, message)
        for stale_id in set(partition) - live_ids:
            del partition[stale_id]


class EmailService(EmailServiceV2):
    """v3-optimized email service (see module header). Same public API as
    v2, plus object_store / notifications / search_index collaborators."""

    def __init__(self, *args, object_store: Optional[ObjectStore] = None,
                 notification_service: Optional[NotificationService] = None, **kwargs):
        super().__init__(*args, **kwargs)
        self.object_store = object_store if object_store is not None else ObjectStore()
        self.notifications = (
            notification_service if notification_service is not None else NotificationService())
        self.search_index = PerUserSearchIndex()
        self.max_inbound_attempts = 3
        self._inbound_attempts: Dict[str, int] = {}
        self.dead_letters: list = []
        self._held_for_retry: list = []

    # --- v3 item 3: body offload ---

    def _offload_body(self, message) -> None:
        """Store the body once and point the message at it. Copies made
        after this call carry the same body_ref (one physical copy);
        messages already offloaded are skipped."""
        if not isinstance(message, EmailMessage) or message.body_ref is not None:
            return
        body_ref = self.object_store.put(message.body)  # raises ObjectStoreError
        message.offload_body_to(self.object_store, body_ref)

    # --- outbound path (v2 protocol + offload, indexing, notification) ---

    def _check_rate_limit_without_consuming(self, sender_id: str) -> None:
        """Raises RateLimitExceededError when over quota WITHOUT consuming a
        slot. send_email checks before the offload so a rejected send costs
        nothing, and records only after the offload succeeded, so a failed
        offload (store outage, fail-closed) never burns a quota slot."""
        if self.max_sends_per_window is None:
            return
        now = self._clock()
        window_start = now - self.rate_window_seconds
        timestamps = [t for t in self._send_timestamps.get(sender_id, []) if t > window_start]
        self._send_timestamps[sender_id] = timestamps
        if len(timestamps) >= self.max_sends_per_window:
            raise RateLimitExceededError(
                f"sender {sender_id} exceeded {self.max_sends_per_window} sends per {self.rate_window_seconds}s window")

    def _record_send(self, sender_id: str) -> None:
        if self.max_sends_per_window is None:
            return
        self._send_timestamps.setdefault(sender_id, []).append(self._clock())

    def send_email(self, sender_id: str, message) -> None:
        # Check quota WITHOUT consuming it first: a send that fails later
        # (store outage) must not burn a slot.
        self._check_rate_limit_without_consuming(sender_id)
        # ObjectStoreError propagates: nothing is delivered (fail closed).
        self._offload_body(message)
        self._record_send(sender_id)

        sender_mailbox = self.get_mailbox(sender_id)
        sender_copy = copy.deepcopy(message)
        sender_copy.mark_as_read()
        sender_mailbox.add_message("Sent", sender_copy)
        self.search_index.index_message(sender_id, sender_copy)

        all_recipients = set(message.to_recipients + message.cc_recipients + message.bcc_recipients)
        for recipient_id in all_recipients:
            self.receive_email(recipient_id, copy.deepcopy(message))

    # --- inbound paths ---

    def receive_email(self, recipient_id: str, message) -> None:
        """Direct internal delivery (v1 parity, used by send_email)."""
        self._offload_body(message)
        super().receive_email(recipient_id, message)
        self.search_index.index_message(recipient_id, message)
        # v3 item 2: notify the moment the delivery pipeline writes.
        mailbox = self.get_mailbox(recipient_id)
        folder = mailbox.message_folder_mapping.get(message.message_id)
        self.notifications.publish(recipient_id, {
            "type": "NEW_MAIL",
            "folder": folder,
            "unread_count": mailbox.get_unread_count(folder),
        })

    def receive_email_inbound(self, recipient_id: str, message) -> bool:
        """External SMTP ingestion: the payload lands in the object store
        BEFORE the pointer is enqueued, and the worker fails closed (4xx)
        if either the store or the queue is unavailable."""
        try:
            self._offload_body(message)
        except ObjectStoreError:
            return False
        return super().receive_email_inbound(recipient_id, message)

    def is_spam(self, message) -> bool:
        """Same predicate as v1/v2, but classification reads an offloaded
        body through peek_body() so the pipeline does not re-materialize
        it into the metadata copy."""
        if isinstance(message, EmailMessage):
            body_lower = message.peek_body().lower()
        else:
            body_lower = message.body.lower()
        subject_lower = message.subject.lower()
        for kw in self.spam_keywords:
            if kw in body_lower or kw in subject_lower:
                return True
        return False

    # --- inbound worker (v2 drain + per-entry retry) ---

    def process_pending(self) -> int:
        """Async worker: like v2, but a failing delivery no longer loses the
        rest of the drained batch. Each entry is delivered independently; a
        failure is requeued (or held in _held_for_retry when the queue
        itself is down - the message was already accepted with a 250 OK, so
        it must not be dropped) and dead-lettered after
        max_inbound_attempts (default 3)."""
        if self._held_for_retry:
            still_held = []
            for recipient_id, message in self._held_for_retry:
                try:
                    self.ingestion_queue.enqueue(recipient_id, message)
                except Exception:
                    still_held.append((recipient_id, message))
            self._held_for_retry = still_held
        delivered = 0
        for recipient_id, message in self.ingestion_queue.drain():
            try:
                self.receive_email(recipient_id, message)
                delivered += 1
                self._inbound_attempts.pop(message.message_id, None)
            except Exception:
                attempts = self._inbound_attempts.get(message.message_id, 0) + 1
                self._inbound_attempts[message.message_id] = attempts
                if attempts >= self.max_inbound_attempts:
                    self.dead_letters.append((recipient_id, message))
                else:
                    try:
                        self.ingestion_queue.enqueue(recipient_id, message)
                    except Exception:
                        self._held_for_retry.append((recipient_id, message))
        return delivered

    # --- search (v3 item 1: per-user partition only) ---

    def search_messages(self, user_id: str, query: str) -> list:
        """v2 semantics exactly: any message in Inbox/Sent/Drafts matches,
        however it got there (send, delivery, or a direct Drafts add). The
        partition is reconciled lazily at search time: unindexed or edited
        messages are (re)indexed on the spot, and entries for messages no
        longer in a searched folder are dropped so the index stays bounded
        and never goes stale."""
        mailbox = self.get_mailbox(user_id)
        searchable = []
        for folder in ["Inbox", "Sent", "Drafts"]:
            searchable.extend(mailbox.get_messages_in_folder(folder))
        self.search_index.reconcile(user_id, searchable)
        matching_ids = self.search_index.matching_ids(user_id, query.lower())
        return [msg for msg in searchable if msg.message_id in matching_ids]
