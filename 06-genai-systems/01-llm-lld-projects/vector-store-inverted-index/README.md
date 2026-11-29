# Vector Store & Inverted Index

In-memory vector store with exact KNN search, an HNSW-inspired single-layer adjacency graph for approximate search, and equality metadata filtering.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: the namesake inverted index on metadata (postings `(key, value) -> ids` maintained on add/replace/delete; filtered exact KNN resolves candidates by index lookup instead of scanning every entry's metadata, with per-query `metadata_evaluations` / `similarity_computations` / `index_lookups` counters); v2 graph, traversal and result ordering unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
