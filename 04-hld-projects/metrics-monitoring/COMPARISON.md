# Metrics Monitoring — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table and staff-level analysis.

| System | Similarity | Key difference |
|---|---|---|
| Realtime Metrics Platform | stream + aggregation pattern | metrics-first schema and alert semantics |
| Notification Service | async delivery and retries | channel delivery vs data analytics focus |
| Workflow Orchestration | multi-step reliability concerns | orchestration depth vs data processing depth |

The sharpest contrast is with the Realtime Metrics Platform: this system stores and serves time series for arbitrary tenants and dashboards; the realtime platform is an opinionated analytics pipeline with fixed schema and latency guarantees. The DESIGN names it as the promotion path.

## Client Collection Model

| Option | Client complexity | Backpressure story | Verdict |
|:-------|:------------------|:-------------------|:--------|
| Pull (scrape) | Server must discover and poll every target | Bounded by scrape interval; spikes invisible between scrapes | Rejected: the DESIGN keeps client architectures simple |
| Push via gateway + Kafka (chosen) | Simple SDK/agent | Kafka absorbs the 10x peak as a durable buffer | Chosen per Section 7 |

## Storage Layout

| Option | Cost over 1 year | Query behavior | Verdict |
|:-------|:-----------------|:---------------|:--------|
| Single retention tier | Unaffordable at 42.7B raw points/day | Slows as raw volume grows | Rejected |
| Tiered hot/warm/cold + downsampling (chosen) | Raw 7 days, 1m rollups 30 days, 1h rollups 1 year in S3/Parquet | Each tier serves its resolution; query engine falls back with freshness indicators | Chosen: the DESIGN's explicit trade-off, revisit when S3 is too slow for long-range queries |

## Alert Evaluation Placement

| Option | Alert SLA under query load | Cost | Verdict |
|:-------|:---------------------------|:-----|:--------|
| Alerts from the query path | Degrades - dashboard spikes delay evaluation | None extra | Rejected |
| Dedicated evaluator worker pool (chosen) | Isolated; checkpoints (rule_id, window_start) survive crashes | Extra worker fleet | Chosen: the DESIGN's trade-off row, revisit if pool cost exceeds benefit |

## Cardinality Control Timing

| Option | Blast radius of a bad label | Operational load | Verdict |
|:-------|:----------------------------|:-----------------|:--------|
| Post-hoc cleanup | Runaway series already damaged storage and query latency | Constant incident response | Rejected |
| Enforce caps at write time (chosen) | Dropped labels are visible via `429` and operator views | Quota management | Chosen: prevents runaway incidents at the cost of dropping some dynamic labels |

## Label Indexing

| Option | Filter speed | Memory behavior | Verdict |
|:-------|:-------------|:----------------|:--------|
| Plain hash maps per label | Slow set operations | Unbounded with cardinality | Rejected |
| Roaring Bitmaps -> 64-bit series IDs (chosen) | Fast intersection/union for complex filters | Compact per-series bitmaps | Chosen per Section 4 |

## Migration and reuse
- Reuse queue + idempotency + DLQ patterns.
- Reuse alerting/monitoring controls for operations.
- Isolate control-plane and data-plane concerns early.

## Beginner vs Staff

### Beginner
- Picks tools by brand recognition.
### Staff
- Picks by which invariant each option protects: alert SLA isolation, write-time cardinality bounds, and honest freshness signaling on partial reads.
