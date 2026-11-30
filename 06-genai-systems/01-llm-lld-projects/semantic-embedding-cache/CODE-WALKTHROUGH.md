# Code Walkthrough: Semantic Embedding Cache

## Core Components

1.  **Cosine Similarity (`cosine_similarity`)**:
    The core mathematical function that drives semantic matching. It calculates the dot product divided by the product of the magnitudes. We include safeguards against division by zero in case of empty or zero vectors.

2.  **The LRU Structure (`TenantCache`)**:
    We leverage Python's `collections.OrderedDict`.
    *   **Insertion**: When a new query is added, its hash is used as the key.
    *   **Capacity Limit**: The `_evict_if_needed()` helper checks if `len(self.exact_cache) > capacity`. If so, it removes elements from the front (`popitem(last=False)`).
    *   **LRU Update**: Upon a cache hit, we call `self.exact_cache.move_to_end(key)`, updating its recency status.

3.  **The Matching Logic (`TenantCache.get`)**:
    *   **Phase 1 (Exact Match)**: We hash the incoming query and perform an $O(1)$ dictionary lookup. If it hits and is not expired, we return immediately.
    *   **Phase 2 (Semantic Match)**: If Phase 1 fails, we iterate linearly over the `OrderedDict` values. We calculate cosine similarity for each non-expired entry. If we find a maximum similarity that exceeds `self.tau`, we treat it as a hit, update the LRU order, and return the response.

4.  **Isolation (`SemanticCache`)**:
    A simple wrapper dictionary `namespaces`. Every `put` and `get` requires a `tenant_id`. If the tenant doesn't exist during a `get`, it's an immediate miss. If it doesn't exist during a `put`, a new `TenantCache` is instantiated dynamically.

## Class Map

| Type | Role | Key members |
|---|---|---|
| `cosine_similarity` | Vector math | dot product, magnitude normalization, zero-vector guard |
| `TenantCache` | Per-tenant store | `exact_cache` (OrderedDict), `capacity`, `tau`, `get`, `put`, `_evict_if_needed` |
| `SemanticCache` | Tenant router | `namespaces` dict, `get`/`put` by `tenant_id` |

## Trace: a semantic cache hit

1. `SemanticCache.get(tenant_id, query, vector, current_time)` routes to `namespaces[tenant_id]`; unknown tenant is an immediate miss.
2. `TenantCache.get` hashes the query (`sha256`) and probes `exact_cache`: hit and unexpired means return now (Phase 1, O(1)).
3. On exact miss, it scans non-expired entries, computing `cosine_similarity` against the stored vectors (Phase 2, O(N)).
4. The best score above `tau` wins: the entry is moved to the LRU end and its response returned.
5. No score above `tau` means a miss; nothing is written, LRU order is unchanged.

## Invariants to verify while reading

- Expiration is checked before both phases return an entry.
- A hit always updates LRU recency via `move_to_end`; a miss never mutates the cache.
- Eviction triggers only after insertion, from the front of the `OrderedDict`.
- Dimension-mismatched or empty vectors are rejected at validation, not mid-scan.

## Suggested reading order

1. `cosine_similarity` first: two minutes, and the guard clauses explain the edge-case policy.
2. `TenantCache.put` and `_evict_if_needed`: the capacity contract.
3. `TenantCache.get`: the two-phase lookup, the heart of the module.
4. `SemanticCache`: short, but it is where the isolation guarantee lives.
5. Tests last: map each fixture to the invariant it pins down.

## Common misreadings

- The semantic scan looks expensive, but it only runs after an exact miss and only over non-expired entries; read the phases as a fast path plus a fallback.
- `move_to_end` on hit is easy to miss but is what makes eviction LRU rather than FIFO.
- Dynamic `TenantCache` creation on `put` is deliberate: unknown-tenant `get` is a miss, not an error.
