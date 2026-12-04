# Social Post Search - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies post ingestion, keyword queries, ranking, invalid mutations, and idempotency scope |
| Indexing design | 25% | Separates `PostIngestionService`, `InvertedIndex`, `QueryPlanner`, and `SearchRankingService` |
| Query correctness | 25% | Handles token normalization, multi-term planning, deterministic ranking, and stale-post updates |
| Performance and bounds | 20% | Explains indexed lookup, O(1)/O(log n) writes, bounded result windows, and ranking cost |
| Extensibility and communication | 15% | Walks v1 to v3 from in-memory index to repository boundaries, alternate stores, and thread-safe updates |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: "index posts, search keywords." Solid: asks about updates and deletes, multi-term queries, and idempotency scope. Strong: also asks what `region` means on v3's API - an unused routing seam in both languages today.
- **Indexing design.** Weak: one map of post id to text, scanned per query. Solid: term-to-postings sets plus per-document term frequencies and lengths, with delete-then-reindex on update (Java v2 and v3 both pair `ConcurrentHashMap` maps with synchronized mutations). Strong: also names what the Python index lacks - no lock on mutations or on the v3 idempotency map.
- **Query correctness.** Weak: substring matching. Solid: one shared `Tokenizer` on write and query paths, OR-group/AND-group planning, BM25 with named constants. Strong: states the ranking per version - BM25 with post-id-ascending ties in v2/v3, term-frequency sums with post-id-descending ties in Python v1, recency-only in Java v1 - and notes Python v1 answers with separate `search_and` and `search_or` methods rather than a parsed query string.
- **Performance and bounds.** Weak: "hash map, so it is fast." Solid: O(1) posting lookups, bounded result windows, BM25 cost proportional to matched terms times candidate docs. Strong: adds the costs that grow - delete/re-index work per edit and the unbounded 60-second idempotency map.
- **Extensibility and communication.** Weak: "add a real search engine later." Solid: walks v1's single service to v2's four-component split to v3's idempotent, concurrency-ready writes. Strong: walks it per language, noting Python reaches v3's API without v3's thread safety.

## Performance bands
- `1/5`: scans every post for every search with no index or ranking boundary.
- `3/5`: builds an inverted index but under-explains updates, ranking, or deterministic query results.
- `5/5`: clear ingestion/index/query/ranking split with bounded reads, update handling, idempotent ingestion, and v3 storage/concurrency tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
