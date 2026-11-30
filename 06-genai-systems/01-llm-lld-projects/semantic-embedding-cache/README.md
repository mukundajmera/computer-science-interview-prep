# Semantic Embedding Cache

In-memory semantic cache for LLM responses: exact-hash lookups plus cosine-similarity matching over embeddings, with per-tenant isolation, TTLs and LRU capacity bounds.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: precomputed embedding norms (one dot-product pass per candidate instead of three) and a min-heap expiry index (no full-cache scan per get); v1 selection semantics unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md), [CODE-WALKTHROUGH.md](CODE-WALKTHROUGH.md).
