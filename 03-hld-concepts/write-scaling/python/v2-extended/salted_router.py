"""Hot-key salting: a key that gets too many writes is spread over several partitions.

The first `hot_threshold` writes of a key go to one partition, hash(key) % partitions. Write number
hot_threshold + 1 turns the key hot. From then on its writes rotate over `salt_count` salted names
(key#0, key#1, ...), and each name hashes to a partition. A key stays hot once it is hot, because its
older writes still sit on the base partition. Reads of a hot key must visit every partition it may use.
The hash is FNV-1a over UTF-8 bytes, so the same key maps to the same partition in every run and language.
"""

from typing import Dict, List


def fnv1a(text: str) -> int:
    value = 2166136261
    for byte in text.encode("utf-8"):
        value = ((value ^ byte) * 16777619) & 0xFFFFFFFF
    return value


class SaltedRouter:
    def __init__(self, partitions: int, hot_threshold: int, salt_count: int):
        if partitions <= 0:
            raise ValueError("partitions must be positive")
        if hot_threshold <= 0:
            raise ValueError("hot_threshold must be positive")
        if salt_count < 2:
            raise ValueError("salt_count must be at least 2")
        self.partitions = partitions
        self.hot_threshold = hot_threshold
        self.salt_count = salt_count
        self._writes: Dict[str, int] = {}

    def _partition(self, name: str) -> int:
        return fnv1a(name) % self.partitions

    def route(self, key: str) -> int:
        """Count one write of `key` and return the partition that should take it."""
        count = self._writes.get(key, 0) + 1
        self._writes[key] = count
        if count <= self.hot_threshold:
            return self._partition(key)
        salt = (count - self.hot_threshold - 1) % self.salt_count
        return self._partition("%s#%d" % (key, salt))

    def is_hot(self, key: str) -> bool:
        return self._writes.get(key, 0) > self.hot_threshold

    def read_partitions(self, key: str) -> List[int]:
        """Partitions that may hold writes of `key`, sorted and without duplicates."""
        found = {self._partition(key)}
        if self.is_hot(key):
            for salt in range(self.salt_count):
                found.add(self._partition("%s#%d" % (key, salt)))
        return sorted(found)


if __name__ == "__main__":
    router = SaltedRouter(partitions=8, hot_threshold=3, salt_count=4)
    print([router.route("celebrity") for _ in range(8)])
    print(router.read_partitions("celebrity"))
