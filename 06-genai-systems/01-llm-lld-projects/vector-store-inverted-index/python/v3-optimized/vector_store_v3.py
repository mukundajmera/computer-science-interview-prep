"""
Vector Store & Inverted Index - v3-optimized.

Keeps the full v2 store - NSW-style adjacency graph with delete-healing,
ef_search and strict_recall approximate search, RLock serialization - and
adds the optimization the project's own name and design point to: the
**inverted index** on metadata.

v1/v2 evaluate a metadata pre-filter by scanning every stored entry's
metadata dict: a filtered exact KNN query costs N metadata evaluations
plus up to N similarity computations. v3's ``IndexedVectorStore``
maintains postings ``(key, value) -> {ids}`` alongside the store
(updated on add / replace / delete), so ``query_similarity`` with an
equality ``filter_meta`` resolves candidates by index lookup and
computes cosine similarity only for matching candidates: K metadata
evaluations and |candidates| similarity computations instead of N of
each. Unfiltered queries and filter values that are not hashable fall
back to the exact v2 scan, so results are identical in every case.

The difference is measurable in operation counts, not wall time:
``operation_counts()`` reports ``metadata_evaluations``,
``similarity_computations`` and ``index_lookups``; the tests assert the
exact counts for a fixed workload (e.g. 6 similarity computations for a
filter matching 6 of 60 vectors, versus 60 unfiltered) and identical
ranked results against the real v2 store.

The v2 module is loaded once as a shared ``sys.modules`` instance so
``VectorEntry`` and ``cosine_similarity`` are the same objects here and
in tests. Standard library only. Python 3.8 compatible. v1 and v2 are
untouched.

Index freshness note: postings snapshot each entry's metadata at
add/replace time, matching how the store owns the dict thereafter;
mutating a stored entry's metadata dict in place is outside the v1/v2
contract and is not tracked by any version.
"""

import heapq
import importlib.util
import os
import sys
from typing import Any, Dict, List, Optional, Set, Tuple

_SHARED_NAME = "vector_store_v2_shared"


def _load_v2():
    if _SHARED_NAME in sys.modules:
        return sys.modules[_SHARED_NAME]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v2-extended", "vector_store_v2.py"))
    spec = importlib.util.spec_from_file_location(_SHARED_NAME, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[_SHARED_NAME] = module
    spec.loader.exec_module(module)
    return module


_v2 = _load_v2()

VectorEntry = _v2.VectorEntry
cosine_similarity = _v2.cosine_similarity
InMemoryVectorStore = _v2.InMemoryVectorStore


def _hashable(value: Any) -> bool:
    try:
        hash(value)
    except TypeError:
        return False
    return True


class IndexedVectorStore(_v2.InMemoryVectorStore):
    """
    v2 store plus a metadata inverted index for filtered exact search.

    Same public API and results as v2. Filtered ``query_similarity``
    resolves candidates from postings instead of scanning every entry.
    """

    def __init__(self, dimension: int, M: int = 5):
        """Initializes the v2 store plus empty postings and counters. O(1)."""
        super().__init__(dimension=dimension, M=M)
        # Postings: metadata key -> value -> set of vector ids.
        self._index: Dict[str, Dict[Any, Set[str]]] = {}
        self._metadata_evaluations = 0
        self._similarity_computations = 0
        self._index_lookups = 0

    # --- index maintenance -------------------------------------------------

    def _index_entry(self, entry: VectorEntry) -> None:
        for key, value in entry.metadata.items():
            if not _hashable(value):
                continue
            self._index.setdefault(key, {}).setdefault(value, set()).add(entry.id)

    def _unindex_entry(self, entry: VectorEntry) -> None:
        for key, value in entry.metadata.items():
            if not _hashable(value):
                continue
            values = self._index.get(key)
            if values is None:
                continue
            ids = values.get(value)
            if ids is None:
                continue
            ids.discard(entry.id)
            if not ids:
                del values[value]
                if not values:
                    del self._index[key]

    # --- store API (v2 signatures, unchanged) ------------------------------

    def add_vector(self, id: str, vector: List[float], metadata: Dict[str, Any]) -> None:
        """Adds or replaces a vector, keeping postings in sync. O(N * d)."""
        with self._lock:
            if id in self.vectors:
                self._unindex_entry(self.vectors[id])
            super().add_vector(id, vector, metadata)
            self._index_entry(self.vectors[id])

    def delete_vector(self, id: str) -> bool:
        """Deletes a vector and its postings; v2 graph healing unchanged."""
        with self._lock:
            if id not in self.vectors:
                return False
            self._unindex_entry(self.vectors[id])
            return super().delete_vector(id)

    def _candidate_ids(self, filter_meta: Dict[str, Any]) -> Optional[Set[str]]:
        """
        Postings intersection for an equality filter, or None when the
        index cannot answer (a filter value is unhashable) and the caller
        must use the v2 scan.
        """
        candidates: Optional[Set[str]] = None
        for key, value in filter_meta.items():
            if not _hashable(value):
                return None
            self._index_lookups += 1
            ids = self._index.get(key, {}).get(value, set())
            # Entries whose stored value under ``key`` is unhashable cannot
            # equal a hashable filter value, so the postings set is exact.
            candidates = set(ids) if candidates is None else candidates & ids
            if not candidates:
                return set()
        return candidates if candidates is not None else set()

    def query_similarity(self, query_vector: List[float], top_k: int = 5,
                         filter_meta: Optional[Dict[str, Any]] = None
                         ) -> List[Tuple[VectorEntry, float]]:
        """
        Exact KNN with metadata pre-filtering, index-accelerated.

        With a hashable equality filter, candidates come from the postings
        intersection: K index lookups and |candidates| similarity
        computations instead of N metadata evaluations and up to N
        similarity computations. Otherwise the exact v2 scan runs. Results
        (and tie order) are identical to v2 either way.
        """
        if len(query_vector) != self.dimension:
            raise ValueError(f"Query vector dimension must be {self.dimension}.")

        with self._lock:
            candidates: Optional[Set[str]] = None
            if filter_meta:
                candidates = self._candidate_ids(filter_meta)

            if candidates is not None:
                # Index path: rank candidates in v2's insertion-order tie
                # semantics (highest similarity, earliest inserted first).
                positions = {vid: pos for pos, vid in enumerate(self.vectors)}
                scored = []
                for vid in candidates:
                    entry = self.vectors.get(vid)
                    if entry is None:  # defensive; postings track the store
                        continue
                    sim = cosine_similarity(query_vector, entry.vector)
                    self._similarity_computations += 1
                    scored.append((sim, positions[vid], entry))
                scored.sort(key=lambda item: (-item[0], item[1]))
                return [(entry, sim) for sim, _, entry in scored[:top_k]]

            # v2 scan path (no filter, or unhashable filter value), counted.
            results = []
            for entry in list(self.vectors.values()):
                if filter_meta:
                    match = True
                    for k, v in filter_meta.items():
                        self._metadata_evaluations += 1
                        if entry.metadata.get(k) != v:
                            match = False
                            break
                    if not match:
                        continue
                sim = cosine_similarity(query_vector, entry.vector)
                self._similarity_computations += 1
                results.append((sim, entry))
            top_results = heapq.nlargest(top_k, results, key=lambda x: x[0])
            return [(entry, sim) for sim, entry in top_results]

    def reset_operation_counts(self) -> None:
        """Resets the operation counters (e.g. after bulk-loading)."""
        with self._lock:
            self._metadata_evaluations = 0
            self._similarity_computations = 0
            self._index_lookups = 0

    def operation_counts(self) -> Dict[str, int]:
        """Operation counters: the measurable v3 difference."""
        with self._lock:
            return {
                "metadata_evaluations": self._metadata_evaluations,
                "similarity_computations": self._similarity_computations,
                "index_lookups": self._index_lookups,
                "indexed_keys": len(self._index),
            }
