# Embedding Service — Interview Scoring Rubric

Use this rubric to evaluate design quality and implementation thinking consistently for the Embedding Service project.

> Related: [PROBLEM](./PROBLEM.md) · [APPROACH](./APPROACH.md) · [DESIGN](./DESIGN.md)

---

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies embedding dimension, batching constraints, caching TTL, and normalization requirements. |
| Domain model quality | 25% | Clean abstraction of `EmbeddingModel`, `EmbeddingCache`, `EmbeddingService`, and metric trackers. |
| Batching & Caching correctness | 25% | Robust cache key hashing, TTL expiration, capacity eviction, and efficient batch deduction. |
| Normalization & Math | 20% | Proper L2 normalization, handling of zero vectors and floating point precision. |
| Extensibility & Tests | 15% | Uses Strategy pattern for models, deterministic mock model for testing, zero third-party deps. |

## Performance bands

- `1/5`: Tightly coupled code directly calling an external API without caching, normalization, or abstractions.
- `3/5`: Implements basic caching and service class, but lacks clean interfaces or correct batch cache deduction.
- `5/5`: Elegant Strategy pattern for models, thread-safe ready, O(1) cache with TTL and LRU/FIFO eviction, deterministic tests.

### Worked example: batch cache deduction

A 5/5 candidate walks one batch concretely: a request carries 100 texts, 30 hit the cache, so exactly 70 go to the model. The batch call must not re-embed the 30 hits, must not return entries past their TTL, and must insert the 70 fresh vectors, evicting only per the stated TTL + oldest-entry capacity policy. A 3/5 answer caches but re-embeds hits or evicts blindly; a 1/5 answer calls the provider once per text.

### What separates the bands

- **1/5 to 3/5:** the jump is a cache with a hashed key plus a service class between callers and the model.
- **3/5 to 5/5:** the jump is correctness under pressure - TTL expiry, capacity eviction (LRU or FIFO, stated explicitly), thread-safe access, and batch deduction that sends only misses to the model.
- **Normalization:** a 5/5 answer explains why L2 normalization matters (cosine similarity becomes a dot product) and handles the zero-vector edge instead of dividing by zero.
- **Extensibility:** the Strategy pattern for `EmbeddingModel` means a new provider is a new class, not a rewrite; a 5/5 answer says what stays unchanged when the model changes.
- **Testing:** strong answers use a deterministic mock model with fixed dimensions, so tests assert exact vectors and cache behavior without any network call.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
