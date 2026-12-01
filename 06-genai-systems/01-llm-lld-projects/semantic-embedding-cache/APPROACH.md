# Approach: Semantic Embedding Cache

## Implementation Strategy

### 1. Vector Math Utilities
First, implement a robust `cosine_similarity` function. It must handle dot product computation and vector magnitude normalization.
* **Edge Cases**: Must handle zero-magnitude vectors gracefully (returning 0.0) and enforce length equality between the compared vectors.

### 2. Time and Hashing Abstractions
* **Time**: Accept a `current_time` parameter in methods like `get` and `put`. This makes testing deterministic by avoiding hardcoded `time.time()` calls inside the logic.
* **Hashing**: Use a fast cryptographic hash like `sha256` to convert the string query into a unique identifier.

### 3. Eviction Mechanisms
Use an `OrderedDict`. 
* **LRU**: When an item is accessed (via exact match or semantic match), move it to the end of the `OrderedDict` using `move_to_end(key)`. When the dictionary size exceeds the capacity, call `popitem(last=False)` to remove the least recently used element from the front.
* **TTL**: Implement a lazy expiration check. Before returning any entry during a `get` scan, check if `current_time > expiration_time`. If so, skip it (or proactively delete it).

### 4. Tenant Orchestration
Create a high-level `SemanticCache` class that acts as a router. It holds a dictionary mapping `tenant_id` strings to `TenantCache` instances. All operations are routed to the specific tenant's instance to guarantee namespace isolation.

### 5. Testing & Interfaces
To adhere to the bounded component scope, tests must use injected model-independent and provider-independent interfaces. 
* **Deterministic Fixtures**: Use strict, deterministic explicit normal, error, cancellation, and privacy fixtures for all assertions (e.g., verifying exact score matching and tie-breaking logic), ensuring offline, wall-clock independent test execution.
* **Boundaries & Guarantees**: Explicitly enforce privacy and tenant boundaries through multi-tenant isolation fixtures. 
* **Approximations**: Explicitly name standard-library approximations (like naive list-based cosine similarity) when replacing real external embedding or tokenization service interfaces.

## Key Design Decisions

| Decision | Rationale | Alternative Rejected |
|---|---|---|
| `sha256` for exact-match keys | Deterministic, collision-resistant, stdlib | Plain string keys (memory, case-sensitivity surprises) |
| `OrderedDict` for LRU | Stdlib `move_to_end` / `popitem(last=False)` give exact LRU semantics | Hand-rolled linked list (bug surface, no payoff) |
| Lazy TTL expiration on `get` | No background sweeper needed; expired entries never returned | Eager sweeper thread (concurrency, test complexity) |
| Linear scan for semantic phase | Simple and correct for interview-scale capacity | ANN index (IVF/HNSW) at this size is over-engineering |
| Tenant router (`SemanticCache` over `TenantCache`) | Namespace isolation by construction | Shared cache with tenant-tagged keys (leak risk) |
| Injected `current_time` | Deterministic, wall-clock-free tests | Hidden `time.time()` calls |

## Risks and Mitigations

- **O(N) semantic scan latency**: acceptable at baseline capacity; the FOLLOW-UPS file names the ANN/vector-database path when it is not.
- **Threshold (`tau`) miscalibration**: too low returns wrong cached answers, too high never hits; expose `tau` as constructor config and test boundary values exactly at and around it.
- **Tenant cache growth**: a `put` for a new tenant instantiates a `TenantCache` dynamically; document the lifecycle so tenants are not unbounded in a real deployment.
- **Zero-magnitude vectors**: `cosine_similarity` returns 0.0 rather than raising; a 0.0 similarity can never pass a positive `tau`, so degenerate embeddings safely miss.

## Invariants

- Exact match is O(1) and checked before any semantic work.
- A returned entry is never expired: TTL is validated before both exact and semantic returns.
- `tau` comparison is deterministic; tie-breaking behavior is covered by fixtures.
- Tenants share nothing: a `get` under one `tenant_id` can never observe another tenant's entries.

## Test Strategy

- Exact hit, semantic hit (score just above `tau`), and miss (just below) fixtures.
- Expired entry skipped in both phases; TTL <= 0 cancels immediately.
- LRU order verified after hits and after eviction at capacity.
- Cross-tenant isolation fixture: identical queries under two tenants never collide.
- All fixtures deterministic: injected time, fixed vectors, no network or wall clock.
