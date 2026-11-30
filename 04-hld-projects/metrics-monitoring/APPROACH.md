# Design Approach for Metrics Monitoring

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): Agents/SDKs -> Ingestion Gateway -> Kafka buffer -> TSDB Writer (local SSD WAL) -> tiered hot/warm/cold storage, with a Roaring Bitmap inverted index, a dedicated alert evaluator, and S3/Parquet cold rollups.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 6 min | Metric types, cardinality rules, alerting SLA |
| Capacity estimation | 6 min | Samples/sec, label explosion risk, retention tiers |
| API + data model | 10 min | Write/query contracts, series/chunk schema |
| Architecture | 13 min | Ingestion, TSDB storage, query engine, alert evaluator |
| Deep dives | 7 min | Cardinality guardrails, late data, alert-noise control |
| Wrap-up | 3 min | Migration path to advanced realtime platform |

## Suggested execution order
1. Lock cardinality and retention constraints before storage choice.
2. Define write/query/alert interfaces.
3. Design TSDB hot/warm/cold data path.
4. Add alert evaluation and tenant isolation controls.
5. Close with cost optimization and advanced-variant bridge.

## Framing: Cardinality Is the Product

Open by naming the constraint that kills every naive metrics design: "Each distinct label combination is a series, so cardinality is unbounded unless the product makes it a first-class contract." The DESIGN's scenario - 50,000 servers x 100 metrics each, emitting every 10s - lands at 500,000 samples/sec steady and 42.7B points/day; at that volume one tenant's runaway label can damage every tenant's query latency. Set the targets before drawing: 99.95% availability, query p95 under 2 seconds for 24-hour windows, alert evaluation under 30 seconds.

## Estimation: Storage, Not Bandwidth

- Ingress is only ~10 MB/s average at ~20 bytes per compressed sample - bandwidth is trivial. The design problem is 42.7B points/day of storage and index management.
- Raw 16 bytes/point is ~683 GB/day; Gorilla-compressed at a measured ~1.37 bytes/point is ~58 GB/day; WAL + replication adds ~146 GB/day - total ~204 GB/day. State that 1.37 bytes is the Gorilla paper's workload-specific measured result, not a promised ratio.
- Retention math forces the tier decision: keeping 10s-resolution raw forever is what the DESIGN calls unaffordable, so aggressive downsampling is a requirement, not an optimization.

## API + Data Model: Series Identity First

Define the write path (`POST /metrics/write` with tenant, metric, labels, timestamp, value) and the query path (`GET /query?expr=...&from=...&to=...` with aggregation, downsampling, and label filters) from PROBLEM. Then the identity trick that makes label queries fast: map each (metric_name, label_set_hash, tenant_id) to a 64-bit `series_id` and index label sets with Roaring Bitmaps, so complex filters become bitmap intersections.

## Architecture: One Path for Writes, One for Reads, One for Alerts

1. **Ingestion Gateway** authenticates, enforces cardinality quotas, and rejects early (`429` when a tenant exceeds its budget).
2. **Kafka buffer** (partitioned by `hash(tenant_id, metric)`) absorbs the 10x peak (5M samples/sec) and acts as the durable replay log.
3. **TSDB Writer** appends to local SSD WAL, then updates in-memory Gorilla-compressed chunks - the WAL ack gives read-after-write for ingest; rollups are eventually consistent.
4. **Query Engine** serves from hot (in-memory/SSD), warm, and cold (S3/Parquet) tiers with explicit freshness indicators when data is partial.
5. **Alert Evaluator** is a dedicated stream worker pool - deliberately decoupled from the query path so dashboard spikes cannot delay alert SLAs.

## Deep Dives to Prepare

- **Gorilla compression:** delta-of-delta timestamps + XOR value encoding; be ready to say why the measured 1.37 bytes/point is not derivable from subgroup bucket means.
- **Downsampling pipeline:** 10s raw hot (7 days) -> 1m rollups (30 days) -> 1h rollups (1 year, S3/Parquet).
- **Alert correctness:** evaluator checkpoints (rule_id, window_start) so a worker crash replays missed windows; alert fingerprints suppress duplicate notifications.
- **Failure isolation:** per-tenant Kafka partitions and write-time caps so one tenant's metric storm cannot OOM the shared writer.

## Wrap-Up

Restate the three load-bearing choices: cardinality enforced at write time, Kafka as the backpressure and replay boundary, and a separate alert path with its own SLA.

## Beginner vs Staff

### Beginner
- Designs a table of samples and a query loop.
### Staff
- Designs the guardrails first - who may create series, what happens when data is late or partial, and which path owns the alert SLA - then hangs the storage tiers off those contracts.
