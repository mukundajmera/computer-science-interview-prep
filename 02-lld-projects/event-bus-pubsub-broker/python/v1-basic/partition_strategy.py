"""Partitioning strategies for mapping message keys to partition indices."""

from abc import ABC, abstractmethod
import threading
from typing import Optional
import zlib


class PartitionStrategy(ABC):
    """Strategy interface for selecting a target partition index for a message."""

    @abstractmethod
    def select_partition(self, key: Optional[str], partition_count: int) -> int:
        """Select a zero-based partition index in [0, partition_count - 1].

        Args:
            key: Optional routing key; may be None.
            partition_count: Number of partitions in the topic (must be >= 1).

        Returns:
            Selected partition index.

        Raises:
            ValueError: If partition_count < 1.
        """


class RoundRobinPartitionStrategy(PartitionStrategy):
    """Distributes messages evenly across partitions in round-robin order.

    Thread-safe via a lightweight lock guarding the monotonic sequence counter.

    Time Complexity: O(1) per selection.
    Space Complexity: O(1).
    """

    def __init__(self) -> None:
        self._counter = 0
        self._lock = threading.Lock()

    def select_partition(self, key: Optional[str], partition_count: int) -> int:
        if partition_count < 1:
            raise ValueError("Partition count must be at least 1")
        with self._lock:
            index = self._counter
            self._counter += 1
        return index % partition_count


class KeyHashPartitionStrategy(PartitionStrategy):
    """Routes keyed messages using unsigned CRC-32 over UTF-8 key bytes,
    falling back to round-robin when key is None.

    Using zlib.crc32 on UTF-8 bytes rather than Python's salted hash() ensures
    deterministic, cross-language parity with Java's java.util.zip.CRC32.

    Time Complexity: O(K) where K is the UTF-8 byte length of key; O(1) when None.
    Space Complexity: O(K) for UTF-8 encoding of key.
    """

    def __init__(self) -> None:
        self._fallback = RoundRobinPartitionStrategy()

    def select_partition(self, key: Optional[str], partition_count: int) -> int:
        if partition_count < 1:
            raise ValueError("Partition count must be at least 1")
        if key is None:
            return self._fallback.select_partition(None, partition_count)
        crc = zlib.crc32(key.encode("utf-8")) & 0xFFFFFFFF
        return crc % partition_count
