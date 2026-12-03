
# YouTube Top-K LLD

Interview-focused LLD module with Java/Python parity and progressive versions.

## Files

- [PROBLEM](./PROBLEM.md)
- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md)

## Versions

- `java/v1-basic`, `java/v2-extended`, `java/v3-optimized`
- `python/v1-basic`, `python/v2-extended`, `python/v3-optimized`

## What This Module Covers

Windowed top-K aggregation over large video-view event streams: ingesting view events, maintaining approximate counts with a Count-Min Sketch, tracking the K heaviest hitters in a bounded min-heap, and serving top-K queries per time window.

The core types you will meet in the code are `ViewEventIngestor`, `WindowedTopKAggregator`, `TopKQueryService`, and `WindowStateStore`.

## How to Study It

1. Read [PROBLEM](./PROBLEM.md) first: view-event ingestion, windowed top-K queries, and the version roadmap.
2. Read [APPROACH](./APPROACH.md) for the architectural stance: approximate counting with a Count-Min Sketch and a bounded min-heap for heavy hitters.
3. Read [DESIGN](./DESIGN.md) for the class-level structure: ViewEventIngestor, WindowedTopKAggregator, and TopKQueryService.
4. Read [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) last, with the code open, tracing one window's events into a top-K result.
5. Compare that window's path across v1, v2, and v3: the differences are the interview.

## Version Progression

- `v1-basic`: in-memory baseline with the core data structures and happy-path operations.
- `v2-extended`: abstraction boundaries, richer query flows, and safer state transitions.
- `v3-optimized`: distributed-friendly interfaces, thread-safe structures, and idempotency hooks.

## Interview Focus

Expect questions on why exact counting is infeasible at billions of events, Count-Min Sketch mechanics (width 1000, depth 5, MD5-seeded hashes), the never-undercount invariant, min-heap candidate eviction, tie-breaking by ascending video ID, and window rotation.

## Key Invariants

- Count-Min estimates never undercount valid nonnegative updates; negative view counts are strictly ignored.
- Memory is fixed regardless of the number of unique videos (bounded by sketch dimensions and the size-K heap).
- A video enters the heap only when its estimated count exceeds the heap's smallest; ties break by ascending video ID.
- Window rotation resets state deterministically; behavior is validated against an exact small reference stream.

## Study Checklist

- [ ] Trace one view event through hashing into the Count-Min Sketch counters.
- [ ] Explain why the query returns the minimum of the hashed counters.
- [ ] Walk a heap insertion and eviction for a new top-K candidate.
- [ ] Narrate a window rotation and what state survives.
- [ ] Show how events are partitioned by video ID across aggregator nodes.

## What Interviewers Probe

- Why is an exact per-video counter map impossible at this scale?
- The sketch can overestimate: why is that acceptable for Top K specifically?
- How do ties get broken, and why must tie-breaking be deterministic?
- What happens to the heap when a window rotates?

## Common Mistakes

- Using an exact hash map of counts and claiming it scales.
- Forgetting that CMS overestimates via hash collisions, and not naming the trade-off.
- A heap without deterministic tie-breaking, giving unstable results across runs.
- Accepting negative counts, which breaks the never-undercount invariant.
- Leaving window rotation behavior undefined.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
