"""Hash and range partitioning with dedicated placement for hot keys.

v1 sends every key through the hash. v2 adds a small directory: a key can be
pinned to one partition, so a heavy tenant gets an isolated partition while
every other key keeps its hash placement.
"""

from typing import Dict, List, Tuple
import zlib


class DataPartitioner:
    def __init__(self, partition_count: int):
        if isinstance(partition_count, bool) or not isinstance(partition_count, int) or partition_count <= 0:
            raise ValueError("partition_count must be > 0")
        self._partition_count = partition_count
        self._pins = {}  # type: Dict[str, int]

    def hash_partition(self, key: str) -> int:
        if not isinstance(key, str):
            raise ValueError("key must be a string")
        return zlib.crc32(key.encode("utf-8")) % self._partition_count

    def pin(self, key: str, partition: int) -> None:
        """Send `key` to `partition` from now on, whatever its hash says."""
        if not isinstance(key, str):
            raise ValueError("key must be a string")
        if isinstance(partition, bool) or not isinstance(partition, int):
            raise ValueError("partition must be an int")
        if partition < 0 or partition >= self._partition_count:
            raise ValueError("partition out of range")
        self._pins[key] = partition

    def unpin(self, key: str) -> bool:
        """Remove a pin. Returns True when the key was pinned."""
        return self._pins.pop(key, None) is not None

    def pinned_count(self) -> int:
        return len(self._pins)

    def route(self, key: str) -> int:
        """The pinned partition when there is one, else the hash partition."""
        if not isinstance(key, str):
            raise ValueError("key must be a string")
        if key in self._pins:
            return self._pins[key]
        return self.hash_partition(key)

    def range_partition(self, value: int, ranges: List[Tuple[int, int]]) -> int:
        if not ranges:
            raise ValueError("ranges must not be empty")
        previous_end = 0
        has_previous = False
        for start, end in ranges:
            if start > end:
                raise ValueError("range boundaries are invalid")
            if has_previous and start <= previous_end:
                raise ValueError("ranges must be ordered and non-overlapping")
            previous_end = end
            has_previous = True
        for index, (start, end) in enumerate(ranges):
            if start <= value <= end:
                return index
        raise ValueError("value outside configured ranges")


if __name__ == "__main__":
    p = DataPartitioner(4)
    print("hash:", p.hash_partition("big-tenant"))
    p.pin("big-tenant", 1)
    print("pinned:", p.route("big-tenant"), "other:", p.route("small-tenant"))
