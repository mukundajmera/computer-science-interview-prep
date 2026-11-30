# Embedding Service - Follow-Up Questions

## Follow-up questions
1. How would you handle dynamic batching with timeout windows to maximize GPU throughput?
2. How do you handle quantization (e.g. float32 to int8 or binary embeddings) to reduce cache size?
3. How would you route embedding requests across multiple regional model endpoints for high availability?
4. How do you handle dimensional projection (e.g. Matryoshka embeddings)?
5. How would you detect embedding drift when updating the underlying model?

## Variants and extensions
- Multi-modal embeddings (CLIP image + text).
- Distributed cache backends (Redis vector cache).
- Matryoshka 2D truncation.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Expected direction per question

1. **Dynamic batching**: accumulate requests into a micro-batch until a size cap or a timeout window closes, whichever first; the trade is added latency per request versus GPU utilization, so the timeout belongs in the latency budget, not an afterthought.
2. **Quantization**: int8 or binary embeddings shrink cache and memory footprint; the cost is recall drift, so similarity thresholds must be re-calibrated on the quantized space, not reused from float32.
3. **Regional routing**: route by latency and health with failover; the trap is cache locality, since a request served by a different region misses the local cache, so keys must be region-agnostic or caches replicated.
4. **Matryoshka projection**: store full-dimension vectors and truncate on read for cheap tiers; validation must assert the requested prefix length is one the model was trained to support.
5. **Drift detection**: re-embed a fixed probe set on model update and compare score distributions against the old model; a shift beyond tolerance means cache invalidation and threshold re-calibration.

## Level expectations

- **Mid-level**: batching trade-offs, cache-key namespacing, zero-norm guards.
- **Senior**: quantization recall impact, regional cache locality, drift detection with a probe set.
- **Staff**: capacity planning across regions, versioned cache namespaces on model upgrade, and when truncation tiers are worth the serving complexity.

## Interviewer probes to prepare

- *Probe*: "Your p99 latency doubled after enabling batching. What happened?"
  - *Response*: The timeout window is too wide for the arrival rate; low traffic means every request waits for the window. Tune the window down or flush early on size.
- *Probe*: "You swapped the embedding model. Old cached vectors: keep or drop?"
  - *Response*: Drop or namespace them away; vectors from different models live in different spaces, so mixing them silently corrupts similarity results.

## Questions to ask back

- "What is the per-request latency budget, and how much of it can batching spend?"
- "Are quantized and full-precision embeddings served to the same callers?"
- "Is the cache shared across regions or local?"

## Extension interactions

- Quantization and Matryoshka truncation compose: a truncated int8 vector is the cheapest serving tier, but both recall hits stack, so thresholds need a combined calibration.
- Regional routing interacts with drift detection: a model rollout that reaches regions at different times creates cross-region score incomparability until the probe set passes everywhere.
- Distributed cache backends change the invalidation story: model-version namespacing becomes a key-prefix operation instead of a local flush.

## Cross-links for deeper reading

- The pitfalls file's cache-key namespace rule is the foundation for the drift and routing questions above.
- The DESIGN names the batching and cache interfaces these extensions hang off.
