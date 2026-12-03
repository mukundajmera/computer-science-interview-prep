
# YouTube Top-K LLD

## Problem Statement

Windowed top-K aggregation over large video-view event streams.

---

### Scope and users
The system serves one query: "which K videos have the most views in a given time window?" The users are an internal analytics API serving a trending page (reads) and a view-event pipeline (writes). Events arrive continuously, may be retried by the transport, and can arrive out of order. v2 and v3 are parallel across both languages; v1 diverges: Java v1 is a `VideoRankingService` keeping exact counts in a `ConcurrentHashMap` (its `resetWindow` just clears the map), while Python v1 is a `ViewEventIngestor` built on a Count-Min Sketch and a bounded heap.

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

## Core Types

- `ViewEventIngestor`
- `WindowedTopKAggregator`
- `TopKQueryService`
- `WindowStateStore`

### Constraints
- Standard library only in both languages; Java 11+, Python 3.8+.
- Tumbling windows are 1 hour: a window key is `(eventTimeMs // 3,600,000) * 3,600,000` (v2 and v3).
- Count-Min Sketch defaults are width 1000, depth 5, with deterministic MD5-based hashing per depth.
- Bounded memory: the top-K heap holds at most K entries per window; v2 and v3 keep at most 5 window states in memory in both languages.

### Example scenarios
1. **Replayed event**: the transport delivers view event `e7` twice. v3's `IdempotencyStore.claim(e7, 60000)` succeeds on the first delivery and fails on the retry within 60 seconds, so the Count-Min Sketch is incremented once.
2. **Late event**: a view with timestamp 40 minutes ago arrives now. It is bucketed by event time into the 1-hour window it belongs to, not the currently active window; if that window was evicted from memory, v3 restores it from the repository before updating.
3. **Tie at the boundary**: K=2 and the heap root is `(count=1, v2)` when `v3` also reaches an estimate of 1. The challenger does not evict the incumbent because eviction requires a strictly greater estimate; the final ranking breaks remaining ties by ascending video id.

### Out of scope
- Exact global counts (ad-payout-grade accuracy); the sketch trades exactness for O(1) memory per key.
- Real stream processors and brokers; ingestion is behind interfaces with in-memory implementations.
- Sliding or session windows; only tumbling 1-hour windows are implemented.

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
