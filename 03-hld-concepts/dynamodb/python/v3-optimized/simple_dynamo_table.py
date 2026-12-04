"""Interview-scale DynamoDB table model with PK/SK, conditional writes and an asynchronous GSI.

v2 adds `put_item_if`, a conditional write: `expected=None` means the item
must not exist yet, a dict means it must exist with those attribute values.
v3 makes the GSI eventually consistent, as DynamoDB's is. Writes and deletes
reach the base table at once but queue an index update, and `query_gsi` only
sees what `apply_gsi_updates` has applied. Updates apply oldest first, so
`apply_gsi_updates(max_updates=1)` moves the index one write forward. A GSI
defined on a table that already has items starts out with those items.
"""

from dataclasses import dataclass
from typing import Any, Dict, List, Optional, Tuple


@dataclass(frozen=True)
class Item:
    partition_key: str
    sort_key: str
    attributes: Dict[str, Any]


@dataclass(frozen=True)
class GsiDefinition:
    name: str
    partition_attr: str
    sort_attr: Optional[str] = None


class SimpleDynamoTable:
    def __init__(self) -> None:
        self._table: Dict[str, Dict[str, Item]] = {}
        self._indexes: Dict[str, GsiDefinition] = {}
        self._gsi_items: Dict[str, Dict[Tuple[str, str], Item]] = {}
        self._gsi_pending: List[Tuple[str, str, str, Optional[Item]]] = []

    def define_gsi(self, name: str, partition_attr: str, sort_attr: Optional[str] = None) -> None:
        self._indexes[name] = GsiDefinition(name=name, partition_attr=partition_attr, sort_attr=sort_attr)
        applied: Dict[Tuple[str, str], Item] = {}
        for partition in self._table.values():
            for item in partition.values():
                applied[(item.partition_key, item.sort_key)] = item
        self._gsi_items[name] = applied

    def pending_gsi_updates(self) -> int:
        """How many writes the index has not seen yet."""
        return len(self._gsi_pending)

    def apply_gsi_updates(self, max_updates: Optional[int] = None) -> int:
        """Apply queued index updates, oldest first. Returns how many were applied."""
        count = len(self._gsi_pending) if max_updates is None else min(max_updates, len(self._gsi_pending))
        for _ in range(count):
            _, partition_key, sort_key, item = self._gsi_pending.pop(0)
            for applied in self._gsi_items.values():
                if item is None:
                    applied.pop((partition_key, sort_key), None)
                else:
                    applied[(partition_key, sort_key)] = item
        return count

    def put_item(self, partition_key: str, sort_key: str, attributes: Dict[str, Any]) -> None:
        partition = self._table.setdefault(partition_key, {})
        item = Item(partition_key=partition_key, sort_key=sort_key, attributes=dict(attributes))
        partition[sort_key] = item
        self._gsi_pending.append(("put", partition_key, sort_key, item))

    def put_item_if(self, partition_key: str, sort_key: str, attributes: Dict[str, Any],
                    expected: Optional[Dict[str, Any]] = None) -> bool:
        """Write only if the current item matches `expected`. Returns True if it wrote."""
        current = self.get_item(partition_key, sort_key)
        if expected is None:
            if current is not None:
                return False
        else:
            if current is None:
                return False
            for name, value in expected.items():
                if name not in current.attributes or current.attributes[name] != value:
                    return False
        self.put_item(partition_key, sort_key, attributes)
        return True

    def get_item(self, partition_key: str, sort_key: str) -> Optional[Item]:
        partition = self._table.get(partition_key)
        if partition is None:
            return None
        return partition.get(sort_key)

    def delete_item(self, partition_key: str, sort_key: str) -> bool:
        partition = self._table.get(partition_key)
        if partition is None:
            return False
        removed = partition.pop(sort_key, None) is not None
        if removed:
            self._gsi_pending.append(("delete", partition_key, sort_key, None))
        return removed

    def query(self, partition_key: str) -> List[Item]:
        partition = self._table.get(partition_key, {})
        return [partition[key] for key in sorted(partition.keys())]

    def query_range(self, partition_key: str, start_sort_key: str, end_sort_key: str) -> List[Item]:
        return [
            item
            for item in self.query(partition_key)
            if start_sort_key <= item.sort_key <= end_sort_key
        ]

    def query_gsi(self, index_name: str, gsi_partition_value: str) -> List[Item]:
        definition = self._indexes.get(index_name)
        if definition is None:
            return []

        results: List[Item] = []
        for item in self._gsi_items[index_name].values():
            if item.attributes.get(definition.partition_attr) == gsi_partition_value:
                results.append(item)

        if definition.sort_attr is not None:
            results.sort(key=lambda item: str(item.attributes.get(definition.sort_attr, "")))
        return results

    def scan(self, limit: int, offset: int = 0) -> List[Item]:
        all_items: List[Item] = []
        for partition in self._table.values():
            all_items.extend(partition.values())
        all_items.sort(key=lambda item: item.sort_key)

        start = min(offset, len(all_items))
        end = min(start + limit, len(all_items))
        return all_items[start:end]
