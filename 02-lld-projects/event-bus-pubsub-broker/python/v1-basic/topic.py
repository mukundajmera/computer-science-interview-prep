"""Topic entity owning an ordered tuple of partitions and a partitioning strategy."""

from typing import Optional, Tuple

from message import Message
from partition import Partition
from partition_strategy import PartitionStrategy


class Topic:
    """Logical channel split into one or more ordered Partition logs.

    Time Complexity: O(P) to initialize P partitions; O(1) partition lookup by index.
    Space Complexity: O(P + M) where M is total retained messages across partitions.
    """

    def __init__(
        self,
        name: str,
        partition_count: int,
        partition_strategy: PartitionStrategy,
    ) -> None:
        if not name or not name.strip():
            raise ValueError("Topic name must not be empty or blank")
        if partition_count < 1:
            raise ValueError("Partition count must be at least 1")
        if partition_strategy is None:
            raise ValueError("Partition strategy must not be None")
        self._name = name
        self._partition_strategy = partition_strategy
        self._partitions: Tuple[Partition, ...] = tuple(
            Partition(i) for i in range(partition_count)
        )

    @property
    def name(self) -> str:
        """Topic name."""
        return self._name

    @property
    def partition_count(self) -> int:
        """Number of partitions in this topic."""
        return len(self._partitions)

    @property
    def partition_strategy(self) -> PartitionStrategy:
        """Partitioning strategy configured for this topic."""
        return self._partition_strategy

    @property
    def partitions(self) -> Tuple[Partition, ...]:
        """Immutable tuple of all partitions in index order."""
        return self._partitions

    def get_partition(self, partition_id: int) -> Partition:
        """Return the partition for the given zero-based partition_id."""
        return self._partitions[partition_id]

    def publish(
        self,
        message_id: str,
        payload: str,
        key: Optional[str],
        timestamp_millis: int,
    ) -> Message:
        """Select a target partition via strategy and append the message."""
        partition_id = self._partition_strategy.select_partition(
            key, len(self._partitions)
        )
        return self._partitions[partition_id].append(
            message_id=message_id,
            topic_name=self._name,
            payload=payload,
            key=key,
            timestamp_millis=timestamp_millis,
        )
