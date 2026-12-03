# YouTube Top-K - Common Pitfalls

## Common pitfalls
1. Sorting all videos on every `TopKQueryService` request.
2. Counting views globally while ignoring the window requested by the problem.
3. Not defining tie-breakers for videos with equal counts.
4. Double-counting retried view events in v3.
5. Letting old window state grow forever.
6. Replacing the heap root on an equal count. The implementations evict only when the new estimate is strictly greater than the root (the gate in `WindowState.update`, both languages' v2 and v3); replacing on ties makes the same query return different winners across runs.
7. Quoting Count-Min estimates as exact counts. With width 1000 and depth 5, collisions can overestimate a video's count; estimates never undercount valid nonnegative updates, but "exactly 4,120 views" is a claim the structure does not support.
8. Deduplicating without a TTL, or with none at all. v3 claims idempotency keys for 60,000 ms in both languages; an unbounded dedup set leaks memory, and no dedup double-counts transport retries.
9. Bucketing late events by arrival time. Windows are keyed by event time (`eventTimeMs // 3,600,000`); arrival-time bucketing silently corrupts the previous hour's ranking.
10. Dropping evicted windows entirely. Python v3 keeps at most 5 windows in memory but can restore an older one from the repository; without persistence, "top-K of two hours ago" is unanswerable.
11. Assuming the probabilistic path is exempt from testing. The strong approach validates CMS plus heap behavior against a small exact reference stream, covering ties, eviction, empty windows and rotation; skipping that comparison ships a structure whose errors you have never seen.

## Why these fail interviews
- They miss the documented windowed aggregation model.
- They make top-K results non-deterministic across repeated queries.
- They hide the memory and cleanup costs of event-stream aggregation.

## Mitigations
- Make `WindowStateStore` the owner of per-window counts and cleanup.
- Maintain bounded top-K state or a heap-oriented update path per active window.
- Use stable tie-breakers such as count, timestamp, then video id.
- Add event identifiers for replay-safe ingestion.
- Bucket every event by its own timestamp, never by arrival time.
- Evict heap entries only on a strictly greater estimate; sort ties by video id.
- Bound the number of resident windows and persist the rest for reload.
- Treat sketch counts as estimates with one-sided error: never smaller than the true count, sometimes larger.
- Validate the probabilistic path against a small exact reference stream before trusting it at scale.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
