# Follow-ups: Semantic Embedding Cache

## Mandatory Interview Baseline
- O(1) exact match
- O(N) semantic similarity with `tau` threshold
- LRU eviction based on ordered structures
- TTL expiration (and immediate cancellation via TTL <= 0)
- Tenant isolation
- Strict input validation for empty queries/vectors and mismatched dimensions

## Optional Staff Follow-ups
*Note: All follow-ups below represent optional, unimplemented extensions and are not part of the mandatory interview baseline.*

### 1. How would you scale this to millions of cached queries?
A linear scan $O(N)$ for semantic similarity will degrade latency unacceptably. We would need to introduce an Inverted File Index (IVF) or a Hierarchical Navigable Small World (HNSW) graph to perform Approximate Nearest Neighbor (ANN) search, trading a slight bit of accuracy for $O(\log N)$ or sub-linear search times. We would likely transition from an in-memory application cache to a distributed Vector Database (like Milvus, Pinecone, or RedisVL).

### 2. How do you handle cache invalidation for system prompts?
If the underlying LLM system prompt changes (e.g., the assistant's persona is updated), all previously cached responses are now invalid, even if the semantic query matches. We would need to implement cache versioning, where the cache key includes a hash of the current system prompt or application configuration version.

### 3. Can we return partial matches?
Currently, if a similarity is `> tau`, we return the exact cached response. A follow-up feature could involve returning the cached response alongside the similarity score. If the score is between 0.85 and 0.95, the application layer might decide to inject the cached response into the LLM context as a "few-shot example" rather than returning it directly to the user, allowing the LLM to synthesize a slightly better answer faster.

## Expected direction per follow-up

1. **Scaling to millions**: the honest sequence is measure first, then ANN. IVF or HNSW buys sub-linear lookup at the cost of recall; a vector database buys distribution at the cost of operational complexity. Name what each trade loses, not just what it buys.
2. **System-prompt invalidation**: version the cache key with a hash of the prompt/config. The subtle half: old-version entries should age out naturally via TTL rather than a flush, unless the change is safety-critical, in which case flush by version prefix.
3. **Partial matches**: returning score-with-response lets the caller choose. The 0.85-0.95 band as few-shot context is a strong answer because it converts a marginal cache into a latency-saving hint without risking a wrong direct answer.

## Additional follow-ups to prepare

1. **How do you pick and validate `tau`?**
   - *Answer strategy*: Offline evaluation over a labeled query-pair set; choose `tau` at the precision target the product can tolerate, and re-validate whenever the embedding model changes, since scores are not comparable across models.
2. **What happens on embedding-model upgrades?**
   - *Answer strategy*: Old and new embeddings live in different vector spaces; namespace entries by model version and let old entries expire via TTL.
3. **How would you bound memory across tenants?**
   - *Answer strategy*: Per-tenant capacity already bounds each cache; add a global budget with LRU across tenants, or quota by tenant tier.

## Interviewer probes to prepare

- *Probe*: "A tenant floods the cache with unique queries. What happens to other tenants?"
  - *Response*: Nothing: per-tenant `TenantCache` instances isolate capacity; the flooding tenant evicts only its own entries.
- *Probe*: "Two queries score exactly `tau`. Hit or miss?"
  - *Response*: Whatever the comparison operator says, and it must be one consistent choice covered by a fixture; boundary behavior is a test, not a vibe.

## Questions to ask back

- "Is a wrong semantic hit worse than a miss for this product? That sets `tau`."
- "Are tenants billed or rate-limited per cache usage?"
- "Does the cache need to survive process restarts, or is it ephemeral?"

## Level expectations

- **Mid-level**: the full mandatory baseline plus a clear statement of the O(N) scan limit.
- **Senior**: ANN options with their recall trade, and versioned invalidation for prompt changes.
- **Staff**: `tau` calibration as a product decision, model-upgrade namespacing, and cross-tenant memory budgeting.
