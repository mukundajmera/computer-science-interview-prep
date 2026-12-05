# AI Search Engine

Multi-tenant AI search engine (Perplexity-style): query decomposition, hybrid retrieval, cross-encoder reranking, grounded generation with citations, streamed answers.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake backends behind model-call interfaces (decomposer, embedder, retriever, reranker, generator); no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 pipeline with both caches (decomposition and result) keyed by (tenant_id, query) instead of the query alone; `tenant_id` is required, trimmed of surrounding spaces and case-sensitive; fake backends only |
| v3-optimized | `python/v3-optimized/` | Done: v1 pipeline that skips the decomposition call for short queries without "and" (counted in `decomposition_skips`); not combined with v2 tenant scoping; fake backends only |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [INTERVIEW-QA.md](INTERVIEW-QA.md).
