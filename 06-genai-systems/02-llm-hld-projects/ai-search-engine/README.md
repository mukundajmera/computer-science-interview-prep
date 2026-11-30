# AI Search Engine

Multi-tenant AI search engine (Perplexity-style): query decomposition, hybrid retrieval, cross-encoder reranking, grounded generation with citations, streamed answers.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake backends behind model-call interfaces (decomposer, embedder, retriever, reranker, generator); no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [INTERVIEW-QA.md](INTERVIEW-QA.md).
