"""v3-optimized broker: partitioned topics, bounded queues with
backpressure, and a per-subscriber cursor.

v1 delivers through consumer-group shared offsets; v2 caps partitions
with reject-newest backpressure because its index-based offsets cannot
survive eviction. v3's cursors are ABSOLUTE offsets, so a full
partition may evict its oldest message once every subscriber's cursor
has passed it - and only then. A publish that would drop an unconsumed
message is rejected: that rejection is the backpressure signal, now
driven by the slowest subscriber instead of by raw capacity.

Polling advances the subscriber's cursor (poll-commits), matching the
at-most-once cursor semantics Kafka exposes with auto-commit.

Cross-language: identical cursor, eviction and rejection semantics as
the Java v3-optimized CursorSubscriptionBroker.
"""

import os
import sys
import threading
from collections import deque

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))

from message import Message


class CursorPartition:
    """One bounded partition whose retention is cursor-aware."""

    def __init__(self, partition_id: int, max_size: int):
        self.id = partition_id
        self.max_size = max_size
        self._log = deque()
        self.base_offset = 0
        self.next_offset = 0
        self.rejected_count = 0

    def size(self) -> int:
        return len(self._log)

    def append(self, message_id, topic_name, payload, key, timestamp_millis,
               min_subscriber_cursor):
        """Append, evicting the oldest retained message only when every
        subscriber cursor has passed it. Returns None (backpressure)
        when eviction would drop an unconsumed message."""
        if len(self._log) >= self.max_size:
            if min_subscriber_cursor <= self.base_offset:
                self.rejected_count += 1
                return None  # slowest subscriber still needs the oldest message
            self._log.popleft()
            self.base_offset += 1
        message = Message(message_id, topic_name, payload, key,
                          timestamp_millis, self.id, self.next_offset)
        self.next_offset += 1
        self._log.append(message)
        return message

    def read_from(self, cursor: int, max_messages: int):
        """Messages at or after the absolute cursor, oldest first."""
        out = []
        for message in self._log:
            if message.offset >= cursor:
                out.append(message)
                if len(out) >= max_messages:
                    break
        return out


class CursorSubscriptionBroker:
    def __init__(self, topic_name: str, partition_count: int, max_partition_size: int):
        if partition_count < 1:
            raise ValueError("partition_count must be >= 1")
        self.topic_name = topic_name
        self.partition_count = partition_count
        self._partitions = [CursorPartition(i, max_partition_size) for i in range(partition_count)]
        self._cursors = {}
        self._round_robin = 0
        self._sequence = 0
        self._clock_millis = 0
        self._locks = [threading.Lock() for _ in range(partition_count)]

    def _partition_for(self, key) -> int:
        """Keyed messages hash to one partition (ordering per key); keyless round-robin."""
        if key is not None:
            return hash(key) % self.partition_count
        partition_id = self._round_robin % self.partition_count
        self._round_robin += 1
        return partition_id

    def _min_cursor(self, partition_id: int) -> int:
        if not self._cursors:
            return self._partitions[partition_id].next_offset
        return min(c[partition_id] for c in self._cursors.values())

    def publish(self, payload: str, key=None):
        """Publish; returns the Message, or None when backpressure rejected it."""
        partition_id = self._partition_for(key)
        partition = self._partitions[partition_id]
        with self._locks[partition_id]:
            self._sequence += 1
            self._clock_millis += 1
            return partition.append(f"msg-{self._sequence}", self.topic_name, payload, key,
                                    self._clock_millis, self._min_cursor(partition_id))

    def subscribe(self, subscriber_id: str, from_beginning: bool) -> None:
        """Register a subscriber; from_beginning starts its cursors at the retained base."""
        self._cursors[subscriber_id] = [
            p.base_offset if from_beginning else p.next_offset
            for p in self._partitions
        ]

    def poll(self, subscriber_id: str, max_messages_per_partition: int):
        """Poll up to max_messages_per_partition per partition; advances the cursor."""
        if subscriber_id not in self._cursors:
            raise ValueError(f"unknown subscriber: {subscriber_id}")
        cursors = self._cursors[subscriber_id]
        out = []
        for partition in self._partitions:
            with self._locks[partition.id]:
                messages = partition.read_from(cursors[partition.id], max_messages_per_partition)
                if messages:
                    cursors[partition.id] = messages[-1].offset + 1
                    out.extend(messages)
        return out

    def lag(self, subscriber_id: str, partition_id: int) -> int:
        """Unconsumed message count for one subscriber on one partition."""
        if subscriber_id not in self._cursors:
            raise ValueError(f"unknown subscriber: {subscriber_id}")
        return self._partitions[partition_id].next_offset - self._cursors[subscriber_id][partition_id]

    def rejected_count(self, partition_id: int) -> int:
        return self._partitions[partition_id].rejected_count

    def base_offset(self, partition_id: int) -> int:
        return self._partitions[partition_id].base_offset
