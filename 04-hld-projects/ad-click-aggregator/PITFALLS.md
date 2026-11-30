# Ad Click Aggregator — Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the pipeline in [DESIGN.md](./DESIGN.md): API Gateway -> Ingestion (validate + hash IP) -> Kafka immutable log -> Flink (dedup, fraud filter, windowing) -> idempotent ClickHouse upserts, with S3/Iceberg archive and DLQ-based late-event correction.

1. Using processing-time windows when interview asks for event-time correctness.
   *Signal: metrics shift when the pipeline is slow or replayed; the same click counts in different windows depending on when the system happened to see it.*
   *Fix: window on event time with bounded out-of-order watermarks; processing time is an operational metric, never a billing dimension.*

2. No dedup key strategy, causing revenue inflation from repeated delivery.
   *Signal: billing counters drift above independent measurements; advertiser disputes cluster around clients with flaky networks (the ones that retry most).*
   *Fix: require `event_id` at the ingestion boundary and deduplicate exactly-once against a TTL'd exact store (Redis/RocksDB) inside the lateness window.*

3. Rebuilding aggregates from mutable state without immutable event logs.
   *Signal: after a bug in aggregation logic, nobody can recompute correct historical numbers - the old state was overwritten in place.*
   *Fix: the raw log is the source of truth (Kafka retention + S3/Iceberg archive); aggregates are recomputable artifacts. Replay into a new table, verify, then swap the read alias.*

4. Dropping late events silently instead of applying watermark policy.
   *Signal: mobile-heavy campaigns undercount; totals change mysteriously when the daily batch runs, with no audit trail explaining the delta.*
   *Fix: explicit lateness policy - 10-minute allowed lateness updates live windows, a side-output DLQ catches extreme lateness, and a daily batch correction applies DLQ events with a visible correction log.*

5. Ignoring hot-key skew for popular campaigns/ad-groups.
   *Signal: one Kafka partition saturates during a viral campaign while the rest of the cluster idles; ingest lag alerts fire per-partition.*
   *Fix: salt the partition key for hot campaigns and use adaptive hot-key splitting; measure per-partition lag, not just cluster throughput.*

6. Mixing serving schema with ingestion schema, leading to poor query performance.
   *Signal: dashboard queries scan raw events and blow the p95 < 200ms read target; the serving store becomes the bottleneck at 1M peak impressions/sec ingest.*
   *Fix: pre-aggregated 1-minute buckets in an OLAP store (ClickHouse/Druid) for reads; raw events live in the log/archive for replay and disputes. Two schemas, two purposes.*

7. Claiming "exactly-once" because the tools advertise it.
   *Signal: the design says "Kafka + Flink = exactly-once" and cannot answer what happens when the sink commits but the checkpoint does not.*
   *Fix: state the guarantee precisely - processing exactly-once comes from Flink checkpoints and named offsets; end-to-end visibility requires idempotent sinks (upserts replacing by window+dimensions key). No blanket claim spans an unsupported sink.*

8. Using approximate structures for billing dedup.
   *Signal: a probabilistic filter (HyperLogLog, Bloom) is the only dedup stage, and a duplicate click ID changes billing totals twice.*
   *Fix: approximate structures prefilter and detect anomalies (IP swarms); the authoritative billing dedup is an exact key lookup. The DESIGN names this distinction explicitly - keep it.*

9. Treating fraud filtering as an afterthought on the read path.
   *Signal: fraud reports are computed from the same aggregates advertisers see, so filtered traffic was already counted in dashboards and bills.*
   *Fix: filter early in the stream (before aggregation), record rejected events with reasons in a fraud log, and keep fraud counters as separate aggregate columns.*

10. No operator visibility into lag, duplicates, and corrections.
    *Signal: the first sign of a pipeline problem is an advertiser email, not an internal dashboard.*
    *Fix: first-class operator metrics - ingest lag per partition, duplicate rate, hot campaigns, late-event correction volume, replay job status - as explicit API surfaces, not log grepping.*

## How to avoid them
- Keep immutable event logs and recomputable aggregates.
- Declare watermark, lateness budget, and correction/backfill path.
- Add skew-aware partitioning and adaptive hot-key splitting.

## Beginner vs Staff

### Beginner
- Optimizes the happy-path throughput and says "exactly-once" as a product feature.
### Staff
- Optimizes the correction path: what happens when events are late, duplicated, replayed, or fraudulent - and how each is visible and auditable.
