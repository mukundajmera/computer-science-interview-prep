"""Bounded partitions with reject-newest back-pressure (v2, FOLLOW-UPS.md #1).

v1 partitions grow without bound, so a slow or offline consumer lets the
broker OOM. BoundedPartition caps the retained log and REJECTS the newest
append when full (the producer sees the rejection and can slow down).
Drop-oldest is deliberately NOT offered: v1 offsets are log indices, so
evicting from the front would silently re-key every retained offset.

Cross-language: identical capacity, rejection and counter semantics as
the Java v2-extended BoundedPartition / BoundedTopic.
"""
import threading
from dataclasses import dataclass
from typing import List, Optional, Tuple

from message import Message
from partition import Partition
from partition_strategy import PartitionStrategy


class BoundedPartition:
    """A capacity-capped view over a v1 Partition.

    append() returns None when the partition is full (reject-newest);
    rejections are counted for observability. Reads delegate to the
    underlying partition, so offset semantics are unchanged.
    """

    def __init__(self, partition: Partition, max_size: int) -> None:
        if partition is None:
            raise ValueError("partition must not be None")
        if max_size < 1:
            raise ValueError("max_size must be at least 1")
        self._partition = partition
        self._max_size = max_size
        self._lock = threading.Lock()
        self._rejected_count = 0

    @property
    def id(self) -> int:
        return self._partition.id

    @property
    def max_size(self) -> int:
        return self._max_size

    @property
    def rejected_count(self) -> int:
        """Appends rejected because the partition was full."""
        with self._lock:
            return self._rejected_count

    def append(
        self,
        message_id: str,
        topic_name: str,
        payload: str,
        key: Optional[str],
        timestamp_millis: int,
    ) -> Optional[Message]:
        """Append if under capacity; return None (and count) when full."""
        with self._lock:
            if self._partition.size() >= self._max_size:
                self._rejected_count += 1
                return None
            return self._partition.append(
                message_id=message_id,
                topic_name=topic_name,
                payload=payload,
                key=key,
                timestamp_millis=timestamp_millis,
            )

    def read_from(self, start_offset: int) -> List[Message]:
        return self._partition.read_from(start_offset)

    def size(self) -> int:
        return self._partition.size()


@dataclass(frozen=True)
class PublishResult:
    """Outcome of a bounded publish: accepted carries the Message,
    rejected carries a human-readable reason."""

    accepted: bool
    message: Optional[Message]
    reason: Optional[str]


class BoundedTopic:
    """A topic whose partitions enforce BoundedPartition capacity.

    publish() never raises on a full partition: it returns
    PublishResult(accepted=False, reason=...) so producers can react
    (slow down, retry later, or shed load). Mirrors v1 Topic's API.
    """

    def __init__(
        self,
        name: str,
        partition_count: int,
        partition_strategy: PartitionStrategy,
        max_partition_size: int,
    ) -> None:
        if not name or not name.strip():
            raise ValueError("Topic name must not be empty or blank")
        if partition_count < 1:
            raise ValueError("partition_count must be at least 1")
        if partition_strategy is None:
            raise ValueError("partition_strategy must not be None")
        self._name = name
        self._partition_strategy = partition_strategy
        self._partitions: Tuple[BoundedPartition, ...] = tuple(
            BoundedPartition(Partition(i), max_partition_size)
            for i in range(partition_count)
        )

    @property
    def name(self) -> str:
        return self._name

    @property
    def partition_count(self) -> int:
        return len(self._partitions)

    @property
    def partitions(self) -> Tuple[BoundedPartition, ...]:
        return self._partitions

    def get_partition(self, partition_id: int) -> BoundedPartition:
        return self._partitions[partition_id]

    def publish(
        self,
        message_id: str,
        payload: str,
        key: Optional[str],
        timestamp_millis: int,
    ) -> PublishResult:
        """Route via the strategy and append, rejecting when full."""
        partition_id = self._partition_strategy.select_partition(
            key, len(self._partitions)
        )
        partition = self._partitions[partition_id]
        message = partition.append(
            message_id=message_id,
            topic_name=self._name,
            payload=payload,
            key=key,
            timestamp_millis=timestamp_millis,
        )
        if message is None:
            return PublishResult(
                accepted=False,
                message=None,
                reason="partition {} full (max {} messages)".format(
                    partition_id, partition.max_size),
            )
        return PublishResult(accepted=True, message=message, reason=None)
