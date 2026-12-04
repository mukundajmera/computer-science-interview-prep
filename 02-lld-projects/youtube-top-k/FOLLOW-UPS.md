# YouTube Top-K - Follow-Up Questions

## Follow-up questions
1. How would `ViewEventIngestor` deduplicate retried view events?
2. What data structure would `WindowedTopKAggregator` use for frequent top-K queries?
3. How do you define window boundaries for late or out-of-order events?
4. What tie-breaker makes top-K results deterministic when counts match?
5. How should `WindowStateStore` expire old windows without breaking active queries?

### Strong-answer outlines
1. **Dedup retried view events**: claim an idempotency key before counting. v3's `IdempotencyStore.claim(key, 60000)` returns false for a key already claimed within 60,000 ms, and the ingestor skips the event (Java and Python v3). Trade-off: a TTL that is too short re-counts late stragglers; too long grows the claim store.
2. **Structure for frequent top-K queries**: a bounded min-heap of size K per window beside the Count-Min Sketch. An event updates the sketch; heap members are re-heapified and new videos enter freely below K, but evicting the root requires a strictly greater estimate, an O(log K) path (the gate in `WindowState.update`, both languages' v2 and v3). Trade-off: heap answers are approximate because sketch counts are.
3. **Window boundaries for late or out-of-order events**: bucket by event time, not arrival time. The window key is `(eventTimeMs // 3,600,000) * 3,600,000`, so a late event updates the historical window it belongs to; v3 reloads that window from the `DistributedRepository` if it was evicted. Trade-off: event-time correctness needs per-window state and reloads, arrival-time is simpler and wrong.
4. **Deterministic tie-breaker**: two rules together. Eviction requires a strictly greater estimate, so an equal-count challenger never displaces an incumbent; the final ranking in `topK`/`top_k` then sorts ties by ascending video id (both languages, v2 and v3). Name both, or repeated queries can disagree.
5. **Expiring old windows safely**: bound in-memory windows (Python v3 `max_windows = 5`) and persist each window's state (Python's `WindowState` serializes its sketch table and heap with `json.dumps`; Java's `toPayload` writes a custom comma/pipe/semicolon format instead). A query for an evicted window falls back to the repository instead of failing. Trade-off: restoration adds read latency to cold-window queries.

Each outline names the mechanism in the code and ends with the trade-off an interviewer is listening for.

## Variants and extensions
1. Top-K by region, channel, or category.
2. Sliding windows instead of fixed windows.
3. Approximate heavy-hitter tracking.
4. External stream processor behind the aggregation interface.

## Interviewer probes to prepare
- "Why not sort all videos on every query?"
- "What is the source of truth for a window's count?"
- "What changes when events arrive late?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
