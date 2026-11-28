"""ConsumerGroup coordinating competing consumers with per-partition offsets."""

import threading
from typing import Dict, List

from consumer import Consumer
from partition import Partition


class ConsumerGroup:
    """Manages competing Consumer instances subscribed to a topic.

    Each message in a partition is dispatched to exactly one consumer in the group
    via round-robin selection, while per-partition offsets guarantee strict ordering
    and catch-up delivery of retained messages without duplicating prior deliveries.

    Lock ordering invariant: ConsumerGroup acquires its own lock before calling
    Partition.read_from(), whereas Partition.append() never calls ConsumerGroup.

    Time Complexity: O(1) add; O(C) remove where C is group size; O(K) deliver_pending
    where K is unread message count.
    Space Complexity: O(C + P) where P is the number of tracked partitions.
    """

    def __init__(self, group_id: str) -> None:
        if not group_id or not group_id.strip():
            raise ValueError("Group id must not be empty or blank")
        self._group_id = group_id
        self._consumers: List[Consumer] = []
        self._next_offset_by_partition: Dict[int, int] = {}
        self._round_robin_cursor = 0
        self._lock = threading.RLock()

    @property
    def group_id(self) -> str:
        """Consumer group identifier."""
        return self._group_id

    def add_consumer(self, consumer: Consumer) -> None:
        """Register a consumer in this group if not already present."""
        if consumer is None or not consumer.consumer_id or not consumer.consumer_id.strip():
            raise ValueError("Consumer and consumer_id must not be empty or blank")
        with self._lock:
            for existing in self._consumers:
                if existing.consumer_id == consumer.consumer_id:
                    return
            self._consumers.append(consumer)

    def remove_consumer(self, consumer_id: str) -> bool:
        """Remove the consumer with the given id; return True if removed."""
        if not consumer_id:
            return False
        with self._lock:
            before = len(self._consumers)
            self._consumers = [
                c for c in self._consumers if c.consumer_id != consumer_id
            ]
            return len(self._consumers) < before

    def get_consumers(self) -> List[Consumer]:
        """Return a snapshot list of active consumers in this group."""
        with self._lock:
            return list(self._consumers)

    def is_empty(self) -> bool:
        """Return True if this group currently has no active consumers."""
        with self._lock:
            return len(self._consumers) == 0

    def get_next_offset(self, partition_id: int) -> int:
        """Return the next unread offset for partition_id (0 if never consumed)."""
        with self._lock:
            return self._next_offset_by_partition.get(partition_id, 0)

    def deliver_pending(self, partition: Partition) -> int:
        """Deliver all unread messages from partition to active consumers in order.

        Exceptions raised by a consumer callback are caught to isolate faults so
        other consumer groups and the broker remain unaffected.

        Returns:
            Number of messages dispatched in this call.
        """
        with self._lock:
            if not self._consumers:
                return 0
            partition_id = partition.id
            next_offset = self._next_offset_by_partition.get(partition_id, 0)
            pending = partition.read_from(next_offset)
            delivered = 0

            for message in pending:
                if not self._consumers:
                    break
                target = self._consumers[self._round_robin_cursor % len(self._consumers)]
                self._round_robin_cursor += 1
                self._next_offset_by_partition[partition_id] = message.offset + 1
                delivered += 1
                try:
                    target.consume(message)
                except Exception:
                    pass
            return delivered
