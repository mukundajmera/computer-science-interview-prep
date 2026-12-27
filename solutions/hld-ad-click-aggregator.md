# Ad Click Aggregator — HLD

## The problem in one minute
An ad click aggregator ingests high-volume click and impression events, deduplicates client retries, filters invalid traffic, and computes near-real-time metrics for advertiser dashboards and billing. In a large ad network, baseline traffic can reach 10B impressions and 100M clicks per day, with bursty peaks up to 2M click events/sec and roughly 2% duplicate retries. Because billing-grade counters cannot tolerate silent drops or double-counting, the system must decouple durable event acceptance from stream aggregation and make backfill and late-event correction first-class paths.

## Requirements to confirm
- **Functional:** Ingest click and impression events with event-time timestamps and idempotency keys (`event_id`); deduplicate retries; aggregate counts and CTR by tenant, campaign, ad group, publisher, and time window; serve advertiser dashboards; support late-event corrections and auditable backfills.
- **Non-functional:** 99.99% ingestion availability and 99.9% query availability; p95 write latency under 50 ms and p95 dashboard query latency under 200 ms; dashboard freshness within 1 minute; zero data loss for acknowledged events; GDPR/CCPA compliance via IP hashing.

## Core design
Clients send clicks to `POST /api/v1/click-events` (or `/api/v1/events/clicks`). The API Gateway enforces IP-based rate limits and validates the schema, extracting `event_id` as the idempotency key before appending the raw event to an immutable log (Kafka) partitioned by event date and campaign or event hash, then returning `202 Accepted`.

Stream aggregators consume from the log, check a TTL-backed `dedup_index` to drop duplicate retries, and apply real-time heuristic fraud filtering. Accepted events are grouped into event-time `aggregate_bucket` records keyed by tenant, window, granularity, and dimensions. Watermarks close normal windows, while late-arriving events append deltas to a `correction_log` using deterministic mutation IDs so replays never double-count. Dashboard reads hit precomputed `aggregate_bucket` storage and surface a "corrected through" watermark. Raw events tier down to cheaper cold object storage while hot aggregates stay in fast OLAP storage.

## Key trade-offs
- **Near-real-time dashboards with eventual correction vs. blocking for stragglers:** Serving precomputed buckets immediately keeps p95 reads under 200 ms, while late events update historical numbers through `correction_log` rather than delaying dashboards.
- **Tiered raw and aggregate storage vs. keeping all raw events hot:** Retaining 10B daily raw impressions in hot storage is cost-prohibitive; rolling them up in streaming jobs and archiving raw logs to cold storage controls cost while preserving replayability.
- **Salted subkeys with query-time merge vs. single-key aggregation:** Splitting hot campaign keys across subkeys avoids partition skew during major events, at the cost of a lightweight merge on read.

## Failure modes and follow-ups
- **Late-arriving events after watermark closure:** Route late events to a correction path that writes deterministic delta updates to `correction_log` and updates the "corrected through" watermark.
- **Hot campaign partition skew:** Detect skewed `campaign_id` keys, salt them across multiple stream partitions, and merge partial buckets at query time.
- **Replay or backfill double-counting:** Derive deterministic mutation IDs from `(event_id, window, bucket_key)` so replaying raw logs into `aggregate_bucket` is idempotent.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/ad-click-aggregator/STRONG-ANSWER.md).
