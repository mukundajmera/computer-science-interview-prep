# Social Post Search - Common Pitfalls

## Common pitfalls
1. Using full scans after naming an `InvertedIndex`.
2. Mixing ingestion, query planning, and ranking into one method.
3. Ignoring token normalization and duplicate tokens in a post.
4. Forgetting to update or remove index entries when a post changes state.
5. Returning unbounded results without a deterministic tie-breaker.

6. **Claiming thread safety for the Python index.** Java v2 and v3 both pair `ConcurrentHashMap` maps with synchronized `indexPost`/`deletePost` (there is no v3 switch), but the Python v2/v3 index has no lock and Python v3's `idempotency_keys` is a plain dict. How to notice: look for a `Lock` in the Python files - there is none. Fix: scope concurrency claims to Java, or add a `threading.Lock` to the Python side.
7. **Treating the v3 region parameter as routing.** `upsert`, `delete`, and `get` accept `region` in both languages and ignore it. Fix: describe it as a seam for future routing, not a shipped feature.
8. **Over-promising the idempotency window.** A duplicate key inside 60 seconds returns false; after the window the same key reprocesses and refreshes the timestamp. This is recent-duplicate suppression, not exactly-once semantics, and the key map itself grows unbounded. Fix: name the 60-second value and the eviction gap.
9. **Describing v2+ ranking as term counting.** Only Python v1's `_rank_results` sums raw term frequencies and tie-breaks by post id descending; Java v1 ranks purely by recency (timestamp descending) with no term frequencies; v2/v3 in both languages use BM25 (k1 = 1.5, b = 0.75) with post-id-ascending ties. Why it happens: v1's simple scoring is easier to remember. Fix: name the version before naming the formula.
10. **Assuming a full boolean grammar.** The planner knows OR as a group separator and AND as a no-op, so AND binds tighter by construction and there are no parentheses or NOT. "a OR b AND c" works; "(a OR b) AND c" cannot be expressed. Python v1 sidesteps parsing entirely with separate `search_and` and `search_or` methods. Fix: state the grammar's limits before writing example queries.

## Why these fail interviews
- They miss the project docs' indexing and query-planning boundaries.
- They make search results inconsistent across repeated requests.
- They hide the cost of ranking and bounded-window reads.

## Mitigations
- Define the token-to-post mapping owned by `InvertedIndex`.
- Keep `QueryPlanner` responsible for term combination and candidate selection.
- Make `SearchRankingService` deterministic with explicit tie-breakers.
- Treat ingestion as a replay-safe mutation in v3.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
