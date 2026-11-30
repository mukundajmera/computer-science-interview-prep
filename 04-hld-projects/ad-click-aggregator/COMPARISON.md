# Ad Click Aggregator — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table.

| System | Similarity | Key difference |
|---|---|---|
| Realtime Metrics Platform | stream + aggregation pattern | metrics-first schema and alert semantics |
| Notification Service | async delivery and retries | channel delivery vs data analytics focus |
| Workflow Orchestration | multi-step reliability concerns | orchestration depth vs data processing depth |

The sharpest contrast is with a generic metrics platform: same stream-aggregation skeleton, but click aggregation carries billing semantics - dedup correctness, correction audit trails, and dispute-grade raw retention are product requirements here, not operational nice-to-haves.

## Serving Store

| Option | Fit for sub-200ms OLAP rollups | Why / why not |
|:-------|:-------------------------------|:--------------|
| ClickHouse / Druid (chosen) | Yes - columnar, pre-aggregated merge trees | Built for time-series rollups at this ingest rate |
| PostgreSQL | No at this scale | Row store; dashboard scans compete with writes; revisit only if heavy joins dominate |
| Cache-only aggregates | No | Eviction loses billing history; cache is a query accelerator, not the store |

## Dedup State

| Option | Exactness | Cost at scale | Verdict |
|:-------|:----------|:--------------|:--------|
| Redis exact key set with TTL (chosen for v1) | Exact within lateness window | Network round-trip per event | Chosen: simple, exact, fast enough at 10K/s |
| Flink-local RocksDB state (chosen at 10x) | Exact within checkpoint semantics | No network hop; bigger state management | The DESIGN's named 10x migration |
| Probabilistic filters (HLL/Bloom) alone | Approximate | Cheapest | Rejected for billing: prefilter only, never authoritative |

## Async Processing Model

| Option | Stateful exactly-once windowing | Operational cost | Verdict |
|:-------|:--------------------------------|:-------------------|:--------|
| Kafka + Flink (chosen) | Yes - checkpoints + 2PC + idempotent sinks | Highest | Chosen: billing-grade correctness requires stateful processing |
| RabbitMQ + custom workers | No native windowing/checkpointing | Lower ops, higher code | Rejected: rebuilds Flink's hard parts badly |
| Batch (hourly Spark) only | Exact but stale | Lowest latency-cost | Rejected: fails the < 60s freshness requirement |

## Late-Event Handling

| Option | Freshness | Completeness | Verdict |
|:-------|:----------|:-------------|:--------|
| Drop late events | Highest | Silent undercount; billing disputes | Rejected |
| Unbounded lateness | Windows never close; state grows forever | Highest | Rejected |
| Watermark + bounded lateness + DLQ + batch correction (chosen) | Windows close on schedule | Late billable events corrected via audited batch path | Chosen: the explicit middle |

## Migration and reuse
- Reuse queue + idempotency + DLQ patterns.
- Reuse alerting/monitoring controls for operations.
- Isolate control-plane and data-plane concerns early.

## Beginner vs Staff

### Beginner
- Picks the cheapest dedup option and treats it as exact.
### Staff
- Prices each option against the two SLOs it must serve at once - freshness and billing exactness - and keeps the approximate/exact boundary explicit.
