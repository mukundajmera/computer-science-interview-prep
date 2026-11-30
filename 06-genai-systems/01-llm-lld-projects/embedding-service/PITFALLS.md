## Common pitfalls
1. Missing cache key namespace for different embedding models or dimensions, causing collision bugs.
2. Inefficient batching that embeds all items individually rather than batching cache misses.
3. Floating point zero division when performing L2 normalization on empty or zero vectors.
4. Memory leaks due to unbounded cache growth without eviction or TTL expiration.
5. Inconsistent vector dimensionality across calls if models are swapped without validation.

## Why these fail interviews
- Exposes lack of understanding of high-throughput ML inference bottlenecks.
- Causes silent mathematical corruption (cache key collisions across different vector spaces).

## Mitigations
- Include `(model_name, dimension, text_hash)` in cache keys.
- Deduplicate batch inputs and query cache first, only embedding the delta.
- Check epsilon / zero norm before vector division.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Additional pitfalls to prepare

1. **Batching without deduplication.** *Signal:* the same text embedded twice in one batch, wasting GPU time. *Fix:* dedupe within the batch and query the cache before embedding, so only the true delta hits the model. *Validation:* a batch fixture with duplicate inputs asserts one embedding call per unique text.
2. **Cache keys that ignore model version.** *Signal:* after a model upgrade, similarity results quietly degrade because old vectors answer new queries. *Fix:* `(model_name, dimension, text_hash)` namespacing, as the mitigations state, with a version bump forcing a cold cache. *Validation:* post-upgrade test asserting no cross-version hits.
3. **Timeout-less dynamic batching.** *Signal:* tail latency explodes at low traffic. *Fix:* flush on size or window, whichever first. *Validation:* low-arrival-rate test asserting bounded wait.
4. **Treating normalization as optional.** *Signal:* cosine scores inconsistent across code paths. *Fix:* L2-normalize exactly once, at embedding time, with a zero-norm epsilon guard. *Validation:* a zero-vector fixture asserting a defined result, not NaN.

## The pattern underneath

These are cache-correctness and math-hygiene bugs, not scale bugs. The two roots: a cache key that does not uniquely identify the vector space (model, dimension, text), and floating-point edge cases (zero norm, mixed precision) handled by convention instead of code.

## Review cues

- Does the cache key include model and dimension unprompted?
- Is dedup-before-embed stated as a rule or discovered in review?
- Where does normalization happen, and how many times?

## Recovery moves

- If batching appears without a timeout, ask for the tail-latency story at 1 QPS.
- If the cache key is `text_hash` alone, ask what a model swap does.
- If normalization is mentioned twice, ask which one is authoritative.

## Pre-submission checklist

- [ ] Cache key = (model_name, dimension, text_hash).
- [ ] Batches deduped; only cache misses reach the model.
- [ ] Zero-norm vectors handled before division.
- [ ] Cache has eviction or TTL; memory is bounded.
- [ ] Dimension validated per call.

## Level expectations

- **Mid-level**: namespaced cache keys and the zero-norm guard.
- **Senior**: dedup-before-embed as a stated rule, plus the model-version invalidation story.
- **Staff**: bounded memory as a design constraint (eviction policy named, capacity justified), not an operational afterthought.
