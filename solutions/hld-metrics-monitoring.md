# Metrics Monitoring — HLD

## The problem in one minute
A metrics monitoring system ingests time-series samples (counters, gauges, histograms with labels), powers engineering dashboards, and evaluates alert rules reliably. At 500,000 samples/sec steady state across 50,000 servers—and 5M samples/sec at peak, totaling ~42.7B points/day—the hardest problem is not raw sample volume alone, but uncontrolled label cardinality. Unbounded tag combinations can blow up inverted indexes, memory, and query latency unless cardinality is enforced on the write path.

## Requirements to confirm
- **Functional:** Ingest counter, gauge, and histogram samples with labels; query time-series across ranges with aggregations; evaluate threshold and multi-window burn-rate alert rules; inspect and enforce per-tenant cardinality limits.
- **Non-functional:** 99.95% availability; p95 query latency under 2 seconds for 24-hour windows; alert evaluation delay under 30 seconds; 5M samples/sec peak throughput; no silent data loss after ACK; tenant isolation.

## Core design
Agents send batches to `POST /api/v1/metrics/write`. The Ingestion Gateway authenticates tenants, enforces cardinality budgets, and buffers samples into Kafka. TSDB writers consume from Kafka, map `(metric_name, label_set_hash, tenant_id)` to a 64-bit `series_id` using a Roaring Bitmap inverted index, append to a local SSD WAL, and compress recent `sample_chunk` blocks in memory and on SSD (Gorilla-style compression averages ~1.37 bytes/sample in its benchmark workload, ~204 GB/day total including WAL and replicas).

Compaction and rollup jobs downsample older raw chunks (past 7 days) into `rollup_chunk` aggregates stored in cold object storage (Parquet on S3). The Query Engine plans queries across hot raw chunks and cold rollups, returning freshness and partial-result metadata. Crucially, Continuous Alert Evaluation runs as a dedicated stream-evaluation pool separate from ad-hoc dashboard queries so dashboard traffic spikes never violate the 30-second alert SLA.

## Key trade-offs
- **Write-time cardinality enforcement vs. permissive ingestion:** Rejecting or dropping offending labels at the gateway protects cluster stability, whereas allowing unbounded series can crash queries and storage.
- **Tiered hot TSDB + cold downsampled rollups vs. uniform raw retention:** Downsampling into `rollup_chunk`s dramatically cuts 1-year storage costs while keeping long-range queries fast.
- **Dedicated alert evaluator vs. shared query engine:** Isolating alert evaluation from user dashboard spikes guarantees predictable alert latency.

## Failure modes and follow-ups
- **Cardinality explosion (e.g., user IDs in labels):** Enforce per-tenant series quotas at ingestion, drop or reject high-cardinality labels with `429`, and expose `/cardinality` diagnostics.
- **Late-arriving samples and evaluator failover:** Buffer late samples within a bounded window and replay recent state on evaluator failover so alerts do not miss firing.
- **Alert fatigue and flapping:** Deduplicate notifications and use multi-window burn-rate `alert_rule` models rather than single-point thresholds.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/metrics-monitoring/STRONG-ANSWER.md).
