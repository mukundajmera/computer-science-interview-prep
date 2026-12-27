# 🏆 Coach Answer: YouTube Top K — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute

Design an in-memory and distributed-friendly Top-K trending videos aggregator over tumbling time windows. Exact per-video hash maps do not fit in memory at YouTube scale, so the canonical design pairs a **Count-Min Sketch** (default `width = 1000`, `depth = 5`, certainty `1 - e^(-depth)`) with a bounded Min-Heap of size `K` for `O(1)` sketch memory per window and `O(log K)` heap updates.

## Requirements to confirm

- **Functional:** Ingest `(videoId, timestamp)` view events into tumbling windows (`WindowedTopKAggregator`), query Top-K results (`TopKQueryService`), and persist/rotate window state (`WindowStateStore`, `DistributedRepository`).
- **Non-functional:** Guarantee that CMS never undercounts nonnegative updates; bound memory per window regardless of unique video count; handle high write concurrency on the sketch; deduplicate replayed stream events via `IdempotencyStore` in `v3-optimized`.

## Core design

Each tumbling window owns an independent `WindowState` containing a Count-Min Sketch and a bounded Min-Heap of size `K`. When a view event arrives, deterministic seeded hashes (such as MD5 per depth row) increment `depth` counters in the CMS using lock-free structures (`AtomicIntegerArray` or `LongAdder`), and the minimum across rows gives the estimated count. If the estimate exceeds the Min-Heap root (or the video is already in the heap), the heap updates under a `ReentrantReadWriteLock` in `O(log K)` time; ties favor the incumbent.

Across versions, `v1-basic` builds an unwindowed in-memory baseline, `v2-extended` adds tumbling windows and CMS boundaries, and `v3-optimized` adds `IdempotencyStore` (TTL-based deduplication) and `DistributedRepository` for Kafka-partitioned aggregators merged by a scatter-gather Query Node.

## Key trade-offs

- **Count-Min Sketch + Min-Heap vs. exact `HashMap` counting:** CMS bounds memory to `width × depth` counters instead of `O(unique_videos)`, trading bounded overestimation from hash collisions for fixed memory.
- **Lock-free CMS updates vs. locking the whole `WindowState`:** Using `AtomicIntegerArray` / `LongAdder` on the heavily contended sketch keeps writes fast while reserving `ReentrantReadWriteLock` for the small size-`K` heap.
- **Tumbling windows vs. sliding windows:** Independent `WindowState` instances rotate cleanly on window boundaries and evict cleanly, whereas sliding windows require maintaining finer sub-buckets.

## Failure modes and follow-ups

- **Kafka rebalance replays inflating counts:** At-least-once stream retries would double-count views in the CMS; `v3-optimized` uses `IdempotencyStore` with a TTL to claim and deduplicate view events before incrementing.
- **Empty window queries:** Querying a window with zero events falls back to `WindowStateStore` and returns `[]` rather than throwing a null pointer exception.
- **Tie-breaking and eviction misses:** When a candidate's CMS estimate equals or is less than the Min-Heap root, the heap leaves the incumbent in place.

## Go deeper

Read the full worked example, version roadmap, and distributed notes in **[Read the Strong Answer here](../02-lld-projects/youtube-top-k/STRONG-ANSWER.md)**.
