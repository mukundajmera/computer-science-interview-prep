"""Manual-ack consumer group with at-least-once redelivery (v2, FOLLOW-UPS.md #2).

v1's ConsumerGroup advances a partition's offset BEFORE the consumer
callback runs, so a crash or exception right after delivery loses the
message for the group. AcknowledgingConsumerGroup delivers without
advancing: the committed offset moves only when ack() confirms an
offset, and un-acked messages are redelivered by the next poll().

Cross-language: identical poll/ack/redelivery semantics as the Java
v2-extended AcknowledgingConsumerGroup.
"""
import threading
from typing import Dict, List, Optional

from consumer import Consumer
from message import Message
from partition import Partition


class AcknowledgingConsumerGroup:
    """Competing-consumers group with explicit offset acknowledgement.

    poll() dispatches up to max_messages unread messages per call in
    order, round-robin across consumers, WITHOUT advancing the committed
    offset. A consumer exception aborts the rest of the batch (ordering
    is preserved) and leaves the message un-acked. ack() advances the
    committed offset past a processed message; anything not acked is
    redelivered by a later poll(), giving at-least-once delivery.
    """

    def __init__(self, group_id: str) -> None:
        if not group_id or not group_id.strip():
            raise ValueError("group_id must not be empty or blank")
        self._group_id = group_id
        self._consumers: List[Consumer] = []
        self._round_robin_cursor = 0
        self._committed: Dict[int, int] = {}
        self._delivered_hw: Dict[int, int] = {}
        # RLock (round-1 review fix): a consumer callback may ack() or
        # committed_offset() inline during poll() without deadlocking.
        self._lock = threading.RLock()

    @property
    def group_id(self) -> str:
        return self._group_id

    def add_consumer(self, consumer: Consumer) -> None:
        if consumer is None:
            raise ValueError("consumer must not be None")
        with self._lock:
            self._consumers.append(consumer)

    def get_consumers(self) -> List[Consumer]:
        with self._lock:
            return list(self._consumers)

    def committed_offset(self, partition_id: int) -> int:
        """Next un-acked offset for partition_id (0 if nothing acked)."""
        with self._lock:
            return self._committed.get(partition_id, 0)

    def delivered_high_water(self, partition_id: int) -> int:
        """Highest offset actually handed to a consumer (-1 if none)."""
        with self._lock:
            return self._delivered_hw.get(partition_id, -1)

    def note_delivered(self, partition_id: int, offset: int) -> None:
        """Advance the delivered high-water mark. Called by poll() for
        every dispatched message and by wrappers (e.g. the retrying
        group) that dispatch through their own loop."""
        with self._lock:
            current = self._delivered_hw.get(partition_id, -1)
            if offset > current:
                self._delivered_hw[partition_id] = offset

    def poll(self, partition: Partition, max_messages: int = 1) -> int:
        """Dispatch up to max_messages unread messages; returns dispatched.

        Stops at the first consumer exception so per-partition order is
        preserved; the failed message and everything after it stay
        un-acked and redeliver on the next poll.
        """
        if max_messages < 1:
            raise ValueError("max_messages must be at least 1")
        with self._lock:
            if not self._consumers:
                return 0
            next_offset = self._committed.get(partition.id, 0)
            pending = partition.read_from(next_offset)
            dispatched = 0
            for message in pending[:max_messages]:
                target = self._consumers[self._round_robin_cursor % len(self._consumers)]
                self._round_robin_cursor += 1
                self.note_delivered(partition.id, message.offset)
                try:
                    target.consume(message)
                except Exception:
                    break
                dispatched += 1
            return dispatched

    def ack(self, partition_id: int, offset: int) -> None:
        """Commit that every message up to and including offset is done.

        Raises ValueError for an offset the group never delivered
        (round-1 review fix): a stale or buggy ack must not silently
        skip unseen messages, which would break at-least-once.
        """
        if partition_id < 0:
            raise ValueError("partition_id must be non-negative")
        if offset < 0:
            raise ValueError("offset must be non-negative")
        with self._lock:
            if offset > self._delivered_hw.get(partition_id, -1):
                raise ValueError(
                    "offset {} was never delivered to group {}".format(
                        offset, self._group_id))
            current = self._committed.get(partition_id, 0)
            if offset + 1 > current:
                self._committed[partition_id] = offset + 1
