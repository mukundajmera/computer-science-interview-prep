# YouTube Top-K - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies view ingestion, time windows, top-K queries, invalid events, and idempotency scope |
| Aggregation model | 25% | Separates `ViewEventIngestor`, `WindowedTopKAggregator`, `TopKQueryService`, and `WindowStateStore` |
| Top-K correctness | 25% | Maintains deterministic ranking per window with clear tie-breakers and replay-safe event handling |
| Performance and storage bounds | 20% | Explains O(1)/O(log n) updates, indexed/windowed lookup, bounded K reads, and window-state cleanup |
| Extensibility and communication | 15% | Walks v1 to v3 from in-memory aggregation to repository boundaries, thread safety, and distributed-friendly interfaces |

### What weak, solid and strong look like per criterion
- **Requirements clarity.** Weak: "count views and sort". Solid: asks about window length, K, late events, retries and where results are served. Strong: also pins determinism (same stream, same ranking) and what accuracy the consumer needs.
- **Aggregation model.** Weak: one service doing ingestion, counting and queries. Solid: separates ingestor, windowed aggregator, query service and window-state store, as v2's interfaces do. Strong: explains why reads and writes scale differently and where each piece lives in a partitioned deployment.
- **Top-K correctness.** Weak: a hash map plus a full sort per query. Solid: Count-Min Sketch (width 1000, depth 5) with a bounded K min-heap, strictly-greater eviction and video-id tie-breaking. Strong: adds replay safety via v3's idempotency claim (60-second TTL) and can state the sketch's one-sided error: never undercounts, can overestimate.
- **Performance and storage bounds.** Weak: unbounded maps per video and per window. Solid: O(1) sketch memory per key, O(log K) heap updates, bounded K reads. Strong: bounds resident windows (Python v3 keeps 5) and persists window state for reload instead of dropping it.
- **Extensibility and communication.** Weak: "put it in Redis". Solid: walks v1 in-memory maps to v2's interfaces and windowing to v3's repository and idempotency contracts. Strong: says what would move to a real stream processor and what the interfaces already isolate.

## Performance bands
- `1/5`: stores all events and sorts every query without a window model.
- `3/5`: counts views per video but under-explains windowing, ties, retries, or cleanup.
- `5/5`: clear windowed aggregation with deterministic top-K results, idempotent ingest, bounded query cost, and v3 concurrency/storage tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
