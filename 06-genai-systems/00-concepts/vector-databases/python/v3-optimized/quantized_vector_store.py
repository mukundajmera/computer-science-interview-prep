"""
Vector store v3: scalar quantization with an exact rerank.

Each vector is kept twice: the full float vector, and an 8-bit code per dimension
(one byte instead of eight for a Python float64 in a packed array). A search ranks
every code first, which is cheap, keeps the best `top_k * rerank_factor` candidates,
and re-scores only those with the full vectors. A larger `rerank_factor` recovers
results that rounding pushed down, at the price of more exact comparisons.

Simplifications, on purpose:
- One fixed value range [lo, hi] for all dimensions. Values outside it are clamped.
- Code = floor((x - lo) / step + 0.5), step = (hi - lo) / 255, clamped to 0..255.
- Distance is squared Euclidean, ties break on id. Not thread safe.
"""

from typing import Any, Dict, List, Optional, Tuple

Result = Tuple[str, float, Dict[str, Any]]


def _dist2(a: List[float], b: List[float]) -> float:
    return sum((x - y) ** 2 for x, y in zip(a, b))


class QuantizedVectorStore:
    def __init__(self, dimension: int, lo: float = -1.0, hi: float = 1.0, rerank_factor: int = 4):
        if dimension < 1:
            raise ValueError("dimension must be at least 1")
        if hi <= lo:
            raise ValueError("hi must be greater than lo")
        if rerank_factor < 1:
            raise ValueError("rerank_factor must be at least 1")
        self.dimension = dimension
        self.lo = lo
        self.step = (hi - lo) / 255
        self.rerank_factor = rerank_factor
        self.last_reranked = 0  # candidates re-scored exactly by the latest search
        self._records: Dict[str, Tuple[List[float], List[int], Dict[str, Any]]] = {}

    def encode(self, vector: List[float]) -> List[int]:
        return [min(255, max(0, int((x - self.lo) / self.step + 0.5))) for x in vector]

    def decode(self, codes: List[int]) -> List[float]:
        return [self.lo + c * self.step for c in codes]

    def add(self, id: str, vector: List[float], metadata: Optional[Dict[str, Any]] = None) -> None:
        if len(vector) != self.dimension:
            raise ValueError("Vector must have %d dimensions, got %d" % (self.dimension, len(vector)))
        if id in self._records:
            raise ValueError("Vector with id '%s' already exists" % id)
        self._records[id] = (list(vector), self.encode(vector), dict(metadata or {}))

    def delete(self, id: str) -> bool:
        return self._records.pop(id, None) is not None

    def size(self) -> int:
        return len(self._records)

    def code_bytes(self) -> int:
        """Bytes the codes need: one per dimension per vector."""
        return len(self._records) * self.dimension

    def float_bytes(self) -> int:
        """Bytes the full vectors need at 8 bytes per float64."""
        return len(self._records) * self.dimension * 8

    def search(self, query: List[float], top_k: int = 5, filters: Optional[Dict[str, Any]] = None) -> List[Result]:
        if len(query) != self.dimension:
            raise ValueError("Query vector must have %d dimensions" % self.dimension)
        if top_k < 1:
            raise ValueError("top_k must be at least 1")
        approx = []
        for id, (_, codes, metadata) in self._records.items():
            if filters and any(metadata.get(k) != v for k, v in filters.items()):
                continue
            approx.append((_dist2(query, self.decode(codes)), id))
        approx.sort()
        shortlist = [id for _, id in approx[: top_k * self.rerank_factor]]
        self.last_reranked = len(shortlist)
        exact = [(_dist2(query, self._records[id][0]), id) for id in shortlist]
        exact.sort()
        return [(id, dist, self._records[id][2]) for dist, id in exact[:top_k]]


if __name__ == "__main__":
    store = QuantizedVectorStore(dimension=1, lo=0.0, hi=255.0, rerank_factor=2)
    store.add("a", [10.1])
    store.add("z", [10.4])
    print(store.search([10.4], top_k=1), store.last_reranked)
    print(store.code_bytes(), store.float_bytes())
