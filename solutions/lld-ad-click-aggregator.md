# Ad Click Aggregator — LLD

## The problem in one minute

Design an in-memory, standard-library-only ad click aggregation pipeline that ingests click events (`event_id`, `ad_id`, `user_id`, `timestamp`), deduplicates them so each click affects billing aggregates exactly once, assigns clicks to event-time windows (such as 1-minute tumbling or sliding windows), and serves aggregated counts per ad. Deterministic unit tests rely on mocked time rather than `sleep()`, and the progressive design (`v1-basic` through `v3-optimized`) scales from single-threaded exact dedup to `O(1)` sharded concurrent ingestion with explicit watermark handling.

## Requirements to confirm

- **Validation:** Reject empty inputs or invalid event payloads (missing fields or null events) predictably by throwing `IllegalArgumentException` in Java or `ValueError` in Python.
- **Exact deduplication:** Ensure duplicate `event_id` values affect billing counts at most once; probabilistic filters may only accelerate an exact check.
- **Event-time windowing and late data:** Assign windows strictly by `eventTime` (not processing time) and discard or dead-letter late events (such as events arriving 5 minutes past processing time or behind the current watermark).
- **Querying and performance:** Serve counts via `getClicksForAd(adId, windowStart)` with `O(1)` ingestion time and thread-safe concurrent updates in `v3-optimized`.

## Core design

`AdClickAggregator` orchestrates ingestion and delegates to modular components across versions. `EventDeduplicator` combines a `SimpleBloomFilter` (bitset) with an exact hash set so Bloom hits trigger an exact lookup, preventing false-positive billing drops. `WindowStrategy` computes event-time tumbling or overlapping sliding window keys (`getOverlappingWindows(eventTime)`), while `QueryService` reads aggregated counts. In `v2-extended`, `FraudRule` checks plug into the pipeline alongside explicit late-event filtering. In `v3-optimized`, `PartitionRouter` hashes keys across stripes in `ShardedStateStore` for lock-striped concurrent increments, and `WatermarkManager` pairs with `LateEventHandler` to route excessively delayed events to a dead-letter path.

## Key trade-offs

- **Bloom filter plus exact hash set vs. Bloom filter alone:** A standalone Bloom filter introduces false positives that would silently drop valid billable clicks; pairing it with an exact set keeps `O(1)` average lookup while preserving exactness, at the cost of `O(E)` memory for distinct event IDs.
- **Lock-striped `ShardedStateStore` vs. a single global lock:** Routing keys through `PartitionRouter` across multiple thread locks scales concurrent write throughput, trading slightly more complex partition management.
- **Event-time windowing with watermarks vs. processing-time bucketing:** Event-time assignment keeps aggregates accurate when clicks arrive out of order, requiring explicit `LateEventHandler` policies to bound memory for stragglers.

## Failure modes and follow-ups

- **Unbounded deduplication memory (`O(E)`):** Storing every `event_id` indefinitely exhausts RAM; interviewers will ask how to expire old dedup keys by window TTL or partition state by time bucket.
- **Late-arriving bursts and watermark tuning:** Events arriving past the 5-minute watermark are discarded or dead-lettered; discuss balancing watermark delay against billing completeness and replaying DLQ events.
- **Hot-key `ad_id` contention:** A viral ad hashes to a single partition in `PartitionRouter`; follow up with thread-local pre-aggregation or sub-sharding hot keys before merging.

## Go deeper

To view the complete coach answer, see the [Strong Answer](../02-lld-projects/ad-click-aggregator/STRONG-ANSWER.md).
