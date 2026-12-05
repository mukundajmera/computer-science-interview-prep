"""
Vector store v2: an IVF (inverted file) index that scans only some lists.

v1 compares the query with every vector. v2 groups vectors into `nlist` lists, each
owned by one centroid, and a query scans only the `nprobe` lists whose centroids are
nearest. Fewer vectors are compared, but a true neighbor in an unscanned list is missed.

Simplifications, on purpose:
- The first `nlist` inserted vectors become the centroids. They never move (no k-means).
- Distance is squared Euclidean. Results sort by (distance, id), so ties are stable.
- Not thread safe.
"""

from typing import Any, Dict, List, Optional, Tuple

Result = Tuple[str, float, Dict[str, Any]]


def _dist2(a: List[float], b: List[float]) -> float:
    return sum((x - y) ** 2 for x, y in zip(a, b))


class IVFVectorStore:
    def __init__(self, dimension: int, nlist: int = 4, nprobe: int = 1):
        if dimension < 1:
            raise ValueError("dimension must be at least 1")
        if nlist < 1:
            raise ValueError("nlist must be at least 1")
        if nprobe < 1 or nprobe > nlist:
            raise ValueError("nprobe must be between 1 and nlist")
        self.dimension = dimension
        self.nlist = nlist
        self.nprobe = nprobe
        self.last_scanned = 0  # vectors compared by the latest search
        self._centroids: List[List[float]] = []
        self._lists: List[List[str]] = []
        self._records: Dict[str, Tuple[List[float], Dict[str, Any], int]] = {}

    def add(self, id: str, vector: List[float], metadata: Optional[Dict[str, Any]] = None) -> int:
        """Store a vector and return the index of the list it joined."""
        if len(vector) != self.dimension:
            raise ValueError("Vector must have %d dimensions, got %d" % (self.dimension, len(vector)))
        if id in self._records:
            raise ValueError("Vector with id '%s' already exists" % id)
        if len(self._centroids) < self.nlist:
            self._centroids.append(list(vector))
            self._lists.append([])
            slot = len(self._centroids) - 1
        else:
            slot = self._nearest_lists(vector, 1)[0]
        self._lists[slot].append(id)
        self._records[id] = (list(vector), dict(metadata or {}), slot)
        return slot

    def delete(self, id: str) -> bool:
        if id not in self._records:
            return False
        slot = self._records.pop(id)[2]
        self._lists[slot].remove(id)
        return True

    def size(self) -> int:
        return len(self._records)

    def list_sizes(self) -> List[int]:
        return [len(ids) for ids in self._lists]

    def search(
        self,
        query: List[float],
        top_k: int = 5,
        nprobe: Optional[int] = None,
        filters: Optional[Dict[str, Any]] = None,
    ) -> List[Result]:
        """Approximate search: scan only the `nprobe` nearest lists."""
        probe = self.nprobe if nprobe is None else nprobe
        if probe < 1 or probe > self.nlist:
            raise ValueError("nprobe must be between 1 and nlist")
        self._check_query(query, top_k)
        slots = self._nearest_lists(query, probe)
        ids = [id for slot in slots for id in self._lists[slot]]
        return self._rank(query, ids, top_k, filters)

    def search_exact(
        self, query: List[float], top_k: int = 5, filters: Optional[Dict[str, Any]] = None
    ) -> List[Result]:
        """Brute force over every list, the v1 behavior and the recall baseline."""
        self._check_query(query, top_k)
        return self._rank(query, list(self._records), top_k, filters)

    def _check_query(self, query: List[float], top_k: int) -> None:
        if len(query) != self.dimension:
            raise ValueError("Query vector must have %d dimensions" % self.dimension)
        if top_k < 1:
            raise ValueError("top_k must be at least 1")

    def _nearest_lists(self, vector: List[float], count: int) -> List[int]:
        order = sorted(range(len(self._centroids)), key=lambda i: (_dist2(vector, self._centroids[i]), i))
        return order[:count]

    def _rank(self, query: List[float], ids: List[str], top_k: int, filters: Optional[Dict[str, Any]]) -> List[Result]:
        scored = []
        for id in ids:
            vector, metadata, _ = self._records[id]
            if filters and any(metadata.get(k) != v for k, v in filters.items()):
                continue
            scored.append((_dist2(query, vector), id, metadata))
        self.last_scanned = len(scored)
        scored.sort(key=lambda item: (item[0], item[1]))
        return [(id, dist, metadata) for dist, id, metadata in scored[:top_k]]


if __name__ == "__main__":
    store = IVFVectorStore(dimension=2, nlist=2, nprobe=1)
    for id, vec in [("a", [0.0, 0.0]), ("b", [10.0, 10.0]), ("c", [1.0, 0.0]), ("d", [9.0, 10.0])]:
        store.add(id, vec)
    print(store.list_sizes())
    print(store.search([0.5, 0.0], top_k=2), store.last_scanned)
    print(store.search_exact([0.5, 0.0], top_k=2), store.last_scanned)
