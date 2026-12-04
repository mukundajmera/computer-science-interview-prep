"""Hash and range partitioning with write salting for hot keys.

v2 let one heavy key be pinned to a single partition. v3 adds salting: a hot
key is marked with a fan-out K, its writes spread over K salted sub-keys
(`key#0` to `key#K-1`), and a read goes to every partition those sub-keys use.
"""

from typing import Dict, List, Tuple
import zlib


class DataPartitioner:
    def __init__(self, partition_count: int):
        if isinstance(partition_count, bool) or not isinstance(partition_count, int) or partition_count <= 0:
            raise ValueError("partition_count must be > 0")
        self._partition_count = partition_count
        self._pins = {}  # type: Dict[str, int]
        self._fanout = {}  # type: Dict[str, int]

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
        if key in self._fanout:
            raise ValueError("key is spread")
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

    def spread(self, key: str, fanout: int) -> None:
        """Mark `key` hot: its writes use `fanout` salted sub-keys. A pinned key cannot be spread."""
        if not isinstance(key, str):
            raise ValueError("key must be a string")
        if isinstance(fanout, bool) or not isinstance(fanout, int):
            raise ValueError("fanout must be an int")
        if fanout < 2:
            raise ValueError("fanout must be at least 2")
        if key in self._pins:
            raise ValueError("key is pinned")
        self._fanout[key] = fanout

    def unspread(self, key: str) -> bool:
        """Stop salting a key. Returns True when it was spread."""
        return self._fanout.pop(key, None) is not None

    def hot_key_count(self) -> int:
        return len(self._fanout)

    def write_partition(self, key: str, salt: int) -> int:
        """Partition for one write. A hot key uses sub-key `salt mod fanout`; others use `route`."""
        if isinstance(salt, bool) or not isinstance(salt, int):
            raise ValueError("salt must be an int")
        fanout = self._fanout.get(key)
        if fanout is None:
            return self.route(key)
        return self.hash_partition("%s#%d" % (key, salt % fanout))

    def read_partitions(self, key: str) -> List[int]:
        """Every partition a read must visit, sorted and without repeats."""
        fanout = self._fanout.get(key)
        if fanout is None:
            return [self.route(key)]
        return sorted({self.hash_partition("%s#%d" % (key, i)) for i in range(fanout)})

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
    p.pin("small-tenant", 3)
    print("pinned:", p.route("small-tenant"))
    p.spread("big-tenant", 3)
    print("writes:", [p.write_partition("big-tenant", n) for n in range(6)])
    print("reads visit:", p.read_partitions("big-tenant"))
