"""
Streaming Token Aggregator - v3-optimized.

Keeps the full v2 contract - bounded ring buffer, RLock + condition
variable, drop-oldest backpressure, deadline-based timeout, cancellation
propagation, bounded Last-Event-ID replay, metrics - and adds the
optimization the design points to: **batched draining**.

v1/v2 acquire the lock once per chunk: a consumer draining N buffered
chunks pays N lock acquisitions and emits N separate SSE writes. v3's
``read_stream(..., batch_size=B)`` acquires the lock ONCE per batch and
pops up to B buffered chunks in that single critical section, so
draining N chunks costs ceil(N/B) lock acquisitions instead of N. Order,
backpressure, timeout, cancellation and replay semantics are unchanged -
only the drain granularity changes.

The difference is measurable in operation counts, not wall time:
``metrics()`` reports ``read_batches`` (lock acquisitions spent on
draining) alongside v2's counters, and the tests assert the exact
acquisition count for a fixed workload at batch_size 1 vs 16.

Standard library only. Python 3.8 compatible. v1 and v2 are untouched.
"""

import threading
import time
import typing
from collections import deque
from dataclasses import dataclass


@dataclass
class StreamChunk:
    """One generated token or text chunk; ``index`` doubles as the SSE event id."""
    index: int
    text: str
    is_final: bool
    finish_reason: typing.Optional[str] = None


class BatchedTokenAggregator:
    """
    Thread-safe bounded ring buffer with batched consumer draining.

    ``write_chunk`` is O(1). A ``read_stream`` batch pops up to
    ``batch_size`` chunks under ONE lock acquisition: O(B) per batch,
    ceil(N/B) acquisitions to drain N chunks. Space is
    O(max_size + replay_capacity), same as v2.
    """

    def __init__(self, max_size: int = 100, replay_capacity: int = 0,
                 batch_size: int = 16):
        """
        Same validation as v2, plus ``batch_size`` (positive int): the
        maximum chunks popped per lock acquisition in ``read_stream``.
        """
        if not isinstance(max_size, int) or isinstance(max_size, bool) or max_size <= 0:
            raise ValueError("max_size must be a positive integer.")
        if not isinstance(replay_capacity, int) or isinstance(replay_capacity, bool) \
                or replay_capacity < 0:
            raise ValueError("replay_capacity must be a non-negative integer.")
        if not isinstance(batch_size, int) or isinstance(batch_size, bool) or batch_size <= 0:
            raise ValueError("batch_size must be a positive integer.")
        self._max_size = max_size
        self._batch_size = batch_size
        self._buffer: typing.List[typing.Optional[StreamChunk]] = [None] * self._max_size
        self._head = 0
        self._tail = 0
        self._size = 0
        self._lock = threading.RLock()
        self._not_empty = threading.Condition(self._lock)
        self._closed = False
        self._cancelled = False
        self._cancel_reason: typing.Optional[str] = None
        self._dropped = 0
        self._history: typing.Deque[StreamChunk] = deque(maxlen=replay_capacity or None)
        self._retain_history = replay_capacity > 0
        self._written = 0
        self._read = 0
        self._replayed = 0
        self._read_batches = 0

    @property
    def is_cancelled(self) -> bool:
        """True once cancel() has been called; the producer polls this. O(1)."""
        with self._lock:
            return self._cancelled

    @property
    def cancel_reason(self) -> typing.Optional[str]:
        """The reason passed to cancel(), if any. O(1)."""
        with self._lock:
            return self._cancel_reason

    def cancel(self, reason: typing.Optional[str] = None) -> None:
        """
        Client-side cancellation, unchanged from v2: unblocks waiting
        consumers, ends the stream, causes later writes to be ignored.
        Idempotent. O(1).
        """
        with self._lock:
            if not self._cancelled:
                self._cancelled = True
                self._cancel_reason = reason
            self._closed = True
            self._not_empty.notify_all()

    def write_chunk(self, chunk: StreamChunk) -> None:
        """
        Appends a chunk, dropping the oldest on overflow (v2 backpressure,
        unchanged). Writes after close or cancel are ignored. O(1).
        """
        with self._lock:
            if self._closed:
                return

            if self._size == self._max_size:
                self._head = (self._head + 1) % self._max_size
                self._size -= 1
                self._dropped += 1

            self._buffer[self._tail] = chunk
            self._tail = (self._tail + 1) % self._max_size
            self._size += 1
            self._written += 1

            if self._retain_history:
                self._history.append(chunk)

            if chunk.is_final:
                self._closed = True

            self._not_empty.notify_all()

    def read_stream(self, timeout_sec: float = 1.0,
                    last_event_id: typing.Optional[int] = None,
                    batch_size: typing.Optional[int] = None) -> typing.Generator[str, None, None]:
        """
        Yields chunk texts in order. With ``batch_size`` (default: the
        aggregator's configured batch size), each lock acquisition pops up
        to that many buffered chunks at once; ``batch_size=1`` reproduces
        v2's per-chunk drain exactly. Timeout, close, cancellation and
        Last-Event-ID replay semantics are v2's, unchanged.
        """
        if batch_size is None:
            batch_size = self._batch_size
        if not isinstance(batch_size, int) or isinstance(batch_size, bool) or batch_size <= 0:
            raise ValueError("batch_size must be a positive integer.")

        replayed_max: typing.Optional[int] = None

        if last_event_id is not None:
            with self._lock:
                history_snapshot = [c for c in self._history if c.index > last_event_id]
                self._replayed += len(history_snapshot)
            for chunk in history_snapshot:
                yield chunk.text
                replayed_max = chunk.index

        while True:
            deadline = time.monotonic() + timeout_sec
            batch: typing.List[StreamChunk] = []

            with self._lock:
                while self._size == 0 and not self._closed:
                    time_left = deadline - time.monotonic()
                    if time_left <= 0:
                        break
                    self._not_empty.wait(timeout=time_left)

                if self._size > 0:
                    # ONE acquisition drains up to batch_size chunks.
                    self._read_batches += 1
                    while self._size > 0 and len(batch) < batch_size:
                        chunk = self._buffer[self._head]
                        self._buffer[self._head] = None
                        self._head = (self._head + 1) % self._max_size
                        self._size -= 1
                        batch.append(chunk)  # type: ignore[arg-type]
                    self._read += len(batch)
                elif self._closed:
                    break

            if not batch:
                # Timed out waiting for the first chunk of a batch.
                break

            for chunk in batch:
                if replayed_max is not None and chunk.index <= replayed_max:
                    # Already delivered by the replay phase; skip the duplicate.
                    continue
                yield chunk.text

    def format_sse_event(self, event_type: str, data: str,
                         event_id: typing.Optional[typing.Union[int, str]] = None) -> str:
        """Formats one SSE event; identical to v2. O(len(data))."""
        lines = []
        if event_id is not None:
            lines.append(f"id: {event_id}")
        if event_type:
            lines.append(f"event: {event_type}")

        for line in data.split("\n"):
            lines.append(f"data: {line}")

        lines.append("")
        lines.append("")
        return "\n".join(lines)

    def metrics(self) -> typing.Dict[str, typing.Any]:
        """
        v2's counters plus ``read_batches``: the number of lock
        acquisitions spent draining. O(1).
        """
        with self._lock:
            return {
                "written": self._written,
                "read": self._read,
                "dropped": self._dropped,
                "replayed": self._replayed,
                "buffered": self._size,
                "closed": self._closed,
                "cancelled": self._cancelled,
                "read_batches": self._read_batches,
                "batch_size": self._batch_size,
            }
