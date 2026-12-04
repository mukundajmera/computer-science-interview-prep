"""Cassandra table model v3: v2 plus tombstone garbage collection (compaction with gc grace).

v2 keeps every tombstone forever, so heavy deletes make a partition slower to
scan. v3 adds `compact`, which drops tombstones older than the gc grace
period. The grace period exists because a tombstone that is dropped too early
cannot hide a late old write any more, so that write brings the row back.
"""

from dataclasses import dataclass
from typing import Any, Dict, List, Optional


@dataclass(frozen=True)
class Row:
    partition_key: str
    clustering_key: int
    columns: Dict[str, Any]
    timestamp: int


@dataclass(frozen=True)
class _Cell:
    timestamp: int
    columns: Optional[Dict[str, Any]]  # None marks a tombstone


def _check_int(name: str, value: int) -> None:
    if isinstance(value, bool) or not isinstance(value, int):
        raise ValueError("%s must be an int" % name)


class SimpleCassandraTable:
    def __init__(self) -> None:
        self._partitions = {}  # type: Dict[str, Dict[int, _Cell]]

    def _check_cell(self, partition_key: str, clustering_key: int, timestamp: int) -> None:
        if not isinstance(partition_key, str) or not partition_key.strip():
            raise ValueError("partition_key must be a non-blank string")
        _check_int("clustering_key", clustering_key)
        _check_int("timestamp", timestamp)
        if timestamp < 0:
            raise ValueError("timestamp must not be negative")

    def upsert(self, partition_key: str, clustering_key: int, columns: Dict[str, Any], timestamp: int) -> bool:
        """Store a row. Returns False when a cell with a timestamp at or after this one already exists."""
        self._check_cell(partition_key, clustering_key, timestamp)
        if not isinstance(columns, dict):
            raise ValueError("columns must be a dict")
        partition = self._partitions.setdefault(partition_key, {})
        existing = partition.get(clustering_key)
        if existing is not None and existing.timestamp >= timestamp:
            return False
        partition[clustering_key] = _Cell(timestamp, dict(columns))
        return True

    def delete(self, partition_key: str, clustering_key: int, timestamp: int) -> bool:
        """Write a tombstone. Returns True when it hid a live row.

        A tombstone wins a timestamp tie, as in Cassandra. A delete of a missing
        row still stores the tombstone, because the delete must also cover
        writes that arrive later with an older timestamp.
        """
        self._check_cell(partition_key, clustering_key, timestamp)
        partition = self._partitions.setdefault(partition_key, {})
        existing = partition.get(clustering_key)
        if existing is not None and existing.timestamp > timestamp:
            return False
        partition[clustering_key] = _Cell(timestamp, None)
        return existing is not None and existing.columns is not None

    def get(self, partition_key: str, clustering_key: int) -> Optional[Row]:
        cell = self._partitions.get(partition_key, {}).get(clustering_key)
        if cell is None or cell.columns is None:
            return None
        return Row(partition_key, clustering_key, dict(cell.columns), cell.timestamp)

    def query_partition(self, partition_key: str) -> List[Row]:
        partition = self._partitions.get(partition_key, {})
        rows = []
        for clustering_key in sorted(partition):
            row = self.get(partition_key, clustering_key)
            if row is not None:
                rows.append(row)
        return rows

    def query_range(self, partition_key: str, start: int, end: int) -> List[Row]:
        return [r for r in self.query_partition(partition_key) if start <= r.clustering_key <= end]

    def partition_size(self, partition_key: str) -> int:
        return len(self.query_partition(partition_key))

    def tombstone_count(self, partition_key: str) -> int:
        partition = self._partitions.get(partition_key, {})
        return sum(1 for cell in partition.values() if cell.columns is None)

    def compact(self, now: int, gc_grace: int) -> int:
        """Drop tombstones that are at least `gc_grace` old at time `now`. Returns how many."""
        _check_int("now", now)
        _check_int("gc_grace", gc_grace)
        if now < 0 or gc_grace < 0:
            raise ValueError("now and gc_grace must not be negative")
        purged = 0
        for partition_key in list(self._partitions):
            partition = self._partitions[partition_key]
            for clustering_key in list(partition):
                cell = partition[clustering_key]
                if cell.columns is None and now - cell.timestamp >= gc_grace:
                    del partition[clustering_key]
                    purged += 1
            if not partition:
                del self._partitions[partition_key]
        return purged


if __name__ == "__main__":
    table = SimpleCassandraTable()
    table.upsert("user-1", 1, {"event": "login"}, timestamp=10)
    table.delete("user-1", 1, timestamp=20)
    print("tombstones before compact:", table.tombstone_count("user-1"))
    print("purged at now=100, grace=50:", table.compact(100, 50))
    print("late old write applied after purge:", table.upsert("user-1", 1, {"event": "stale"}, timestamp=15))
