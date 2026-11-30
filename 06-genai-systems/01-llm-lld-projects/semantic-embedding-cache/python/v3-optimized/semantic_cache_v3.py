"""v3-optimized semantic embedding cache: indexed norms and heap expiry.

v1's semantic lookup is O(N * D) with a large constant: its
cosine_similarity recomputes BOTH vector norms on every comparison
(three full passes over each candidate), and every get first scans all
entries to drop expired ones. This track keeps v1's exact selection
semantics (same tau threshold, same best-match-wins rule, same LRU
order, same per-tenant isolation, same TTL/capacity behavior) and cuts
the constant factors with two indexes:

- **Precomputed norms**: each entry's embedding norm is computed once at
  put time; a lookup costs one dot-product pass per candidate instead of
  three passes.
- **Expiry heap**: expirations live in a min-heap, so cleanup pops only
  entries that have actually expired instead of scanning every entry on
  every get. Stale heap entries (evicted or overwritten) are skipped
  lazily.

`operation_counts` reports floating-point multiplies and cleanup scans
so the difference is measurable in operation counts, not wall time. v1
and v2 are untouched.
"""

import heapq
import math
import time
import sys
import os
from collections import OrderedDict
from typing import Any, Dict, List, Optional

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from semantic_cache import CacheEntry, compute_hash


class IndexedTenantCache:
    """Same semantics as v1 TenantCache with precomputed norms + expiry heap."""

    def __init__(self, capacity: int, tau: float) -> None:
        if capacity < 1:
            raise ValueError("capacity must be at least 1")
        self.capacity = capacity
        self.tau = tau
        self.exact_cache: "OrderedDict[str, CacheEntry]" = OrderedDict()
        self._norms: Dict[str, float] = {}
        self._expiry_heap = []  # (expiration_time, q_hash), stale entries skipped lazily
        self._counts = {"multiply_ops": 0, "cleanup_scans": 0}

    def operation_counts(self):
        return dict(self._counts)

    def _evict_if_needed(self) -> None:
        while len(self.exact_cache) > self.capacity:
            q_hash, _ = self.exact_cache.popitem(last=False)
            self._norms.pop(q_hash, None)

    def _cleanup_expired(self, current_time: float) -> None:
        # v1 expiry rule: an entry is expired iff current_time > expiration_time.
        heap = self._expiry_heap
        while heap and heap[0][0] < current_time:
            _, q_hash = heapq.heappop(heap)
            self._counts["cleanup_scans"] += 1
            entry = self.exact_cache.get(q_hash)
            # Skip stale heap entries: the entry was evicted or overwritten.
            if entry is not None and entry.expiration_time < current_time:
                del self.exact_cache[q_hash]
                self._norms.pop(q_hash, None)

    def put(self, query: str, embedding: List[float], response: Any,
            ttl_seconds: float, current_time: float) -> None:
        q_hash = compute_hash(query)
        entry = CacheEntry(query, embedding, response, current_time + ttl_seconds)
        self.exact_cache[q_hash] = entry
        self.exact_cache.move_to_end(q_hash)
        norm = 0.0
        for x in embedding:
            norm += x * x
            self._counts["multiply_ops"] += 1
        self._norms[q_hash] = math.sqrt(norm)
        heapq.heappush(self._expiry_heap, (entry.expiration_time, q_hash))
        self._evict_if_needed()

    def get(self, query: str, embedding: List[float], current_time: float) -> Optional[Any]:
        self._cleanup_expired(current_time)

        q_hash = compute_hash(query)
        if q_hash in self.exact_cache:
            entry = self.exact_cache[q_hash]
            if not entry.is_expired(current_time):
                self.exact_cache.move_to_end(q_hash)
                return entry.response

        query_norm = 0.0
        for x in embedding:
            query_norm += x * x
            self._counts["multiply_ops"] += 1
        query_norm = math.sqrt(query_norm)
        if query_norm == 0.0:
            return None

        best_key: Optional[str] = None
        best_sim = -1.0
        for key, entry in self.exact_cache.items():
            if entry.is_expired(current_time):
                continue
            entry_norm = self._norms[key]
            if entry_norm == 0.0:
                continue
            dot = 0.0
            for a, b in zip(embedding, entry.embedding):
                dot += a * b
                self._counts["multiply_ops"] += 1
            sim = dot / (query_norm * entry_norm)
            if sim >= self.tau and sim > best_sim:
                best_sim = sim
                best_key = key

        if best_key is not None:
            self.exact_cache.move_to_end(best_key)
            return self.exact_cache[best_key].response
        return None


class SemanticCacheV3:
    """Multi-tenant facade with v1's API and the v3 indexed tenant caches."""

    def __init__(self, capacity: int = 1000, tau: float = 0.90) -> None:
        if not (0.0 <= tau <= 1.0):
            raise ValueError("tau must be between 0 and 1")
        self.capacity = capacity
        self.tau = tau
        self._tenant_caches: Dict[str, IndexedTenantCache] = {}

    def _get_tenant_cache(self, tenant_id: str) -> IndexedTenantCache:
        if tenant_id not in self._tenant_caches:
            self._tenant_caches[tenant_id] = IndexedTenantCache(self.capacity, self.tau)
        return self._tenant_caches[tenant_id]

    @staticmethod
    def _now(current_time: Optional[float]) -> float:
        return current_time if current_time is not None else time.time()

    def put(self, tenant_id: str, query: str, embedding: List[float], response: Any,
            ttl_seconds: float = 3600.0, current_time: Optional[float] = None) -> None:
        if not query:
            raise ValueError("Query string cannot be empty")
        if not embedding:
            raise ValueError("Embedding vector cannot be empty")
        self._get_tenant_cache(tenant_id).put(
            query, embedding, response, ttl_seconds, self._now(current_time))

    def get(self, tenant_id: str, query: str, embedding: List[float],
            current_time: Optional[float] = None) -> Optional[Any]:
        return self._get_tenant_cache(tenant_id).get(query, embedding, self._now(current_time))

    def operation_counts(self) -> Dict[str, Dict[str, int]]:
        return {tenant: cache.operation_counts()
                for tenant, cache in self._tenant_caches.items()}
