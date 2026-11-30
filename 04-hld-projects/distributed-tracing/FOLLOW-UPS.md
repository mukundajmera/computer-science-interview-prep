# Follow-up Questions: Distributed Tracing

Grouped by level, with the expected answer direction. Everything here builds on `DESIGN.md` - the W3C `traceparent` propagation, sidecar batching, Kafka buffer partitioned by `trace_id`, tail-sampling workers, and ClickHouse storage.

## Mid Level

1. **How do you handle clock skew between servers when visualizing a trace?**
   *Direction: Do not trust wall-clock timestamps across machines. Rely on causal relationships - a child span must sit inside its parent's start/end window - and clamp or shift the child's timeline relative to the parent when it falls outside. Report skew rather than silently correcting large offsets.*

2. **How does tail-based sampling work if spans for the same trace arrive at different worker nodes?**
   *Direction: It does not work unless routing is stateful. Partition the Kafka topic by `trace_id` so every span of a trace lands on the same partition and therefore the same consumer worker, which can hold the whole trace in its local buffer.*

3. **What happens if a trace takes longer than the 30-second buffering window?**
   *Direction: The trace fragments. A late span opens a new window and is judged on its own; if it has no error or latency signal it is dropped, leaving an incomplete trace in storage. Mitigate by sizing the window to the p99.9 trace duration, not the average.*

4. **Why not have applications POST spans directly to the collector over HTTP?**
   *Direction: That puts a network call on the application's critical path and violates the < 2ms tail-latency overhead constraint. The local sidecar receives spans on localhost (UDP or gRPC), batches and compresses them, so the app thread never blocks on telemetry.*

5. **Why Kafka between the gateway and workers instead of writing straight to ClickHouse?**
   *Direction: Ingestion must not fail when storage degrades. Kafka is the durable shock absorber: when ClickHouse slows or goes down, workers pause consumption, Kafka buffers ~600 MB/s of spans, and the backlog drains after recovery with no telemetry loss.*

## Senior Level

6. **Head-based sampling at 1% is dropping exactly the traces you care about. How do you fix the design?**
   *Direction: Rare errors and p99 latency spikes are statistically invisible at 1%. Move to tail-based sampling: sample 100% at the edge, buffer whole traces in the ingestion workers, and keep only traces with an error span or duration above the p99 threshold (> 1s in the design). Accept the cost: 100% of spans traverse the network and workers need large stateful memory buffers.*

7. **How do you prevent duplicate spans when Kafka replays after a worker crash?**
   *Direction: Kafka gives at-least-once delivery, so replays write duplicates. Do not slow the 99.9% write path with synchronous dedup lookups; deduplicate on `(trace_id, span_id)` at the storage layer - the design uses ClickHouse `ReplacingMergeTree` with query-time deduplication.*

8. **Walk through what breaks, minute by minute, when an ingestion worker crashes mid-window.**
   *Direction: The worker's in-memory tail-sampling buffers are lost, so traces in flight during the crash window are dropped or fragmented. Kafka rebalances the consumer group and a peer takes over the partition, resuming from the last committed offset - which replays spans the dead worker already saw, handled by storage-layer dedup. The accepted trade-off is the brief loss window, documented in the availability contract.*

9. **How would you size the worker memory needed for tail-based sampling?**
   *Direction: Buffer size = spans/sec per worker x window seconds x span size. With the design's 1M spans/sec, 600B spans, and 30s window, the fleet buffers 30B spans (~18 GB) in aggregate; divide by worker count from the Kafka partition count. The estimate drives both the worker instance size and the maximum safe window.*

10. **The query side must find traces by arbitrary tags like `user_id`. How does the schema support that without scanning everything?**
    *Direction: The columnar `spans` table sorts by `(trace_id, start_time)` for direct trace lookup and indexes `service_name` as a low-cardinality column plus the `tags` map for key-value predicates. Columnar compression keeps tag scans cheap enough for the 0.1% read share of the workload.*

## Staff Level

11. **A regulator requires per-tenant data isolation for telemetry. What changes?**
    *Direction: Tenancy becomes a first-class partition dimension: tag spans with tenant ID at the SDK, enforce tenant-scoped credentials at the ingestion gateway, and either partition storage by tenant or enforce tenant filters in the query API. Sampling policy may also become per-tenant, since tenants have different compliance and volume profiles.*

12. **When would you move tail sampling out of worker memory into an external store like Redis?**
    *Direction: When worker memory or rebalance churn becomes the binding constraint - very long windows or very high per-partition throughput. The design's trade-off table explicitly chose worker memory over Redis for lower latency and no network hop; revisiting it means accepting a network round-trip per span batch and a new stateful component to operate, in exchange for surviving worker crashes without losing sampling state.*

13. **How do you keep the tracing system observable itself - who traces the tracer?**
    *Direction: The pipeline emits metrics at every hop: sidecar batch sizes and drop counts, Kafka consumer lag per partition, worker buffer occupancy and window expiry rates, ClickHouse insert latency and dedup rates. Alert on lag growth and buffer saturation, because those are the early signals of the two documented failure modes - storage degradation and worker crashes.*

14. **Product wants 30 days of hot retention instead of 14. Walk the impact.**
    *Direction: Storage roughly doubles - from the design's ~145 TB (after 5x columnar compression) toward ~300 TB - and compaction/merge pressure on ClickHouse grows. Cheaper levers before hardware: tighten the tail-sampling keep rate, downsample older traces, or tier traces older than 14 days to cold object storage with a slower query path. Present it as a cost-versus-debuggability decision, not a silent capacity change.*

## Design Contract

- Every answer above stays inside the architecture in [DESIGN.md](./DESIGN.md): W3C propagation, sidecar, Kafka partitioned by `trace_id`, tail-sampling workers, ClickHouse with `ReplacingMergeTree`.

## Failure Trace

- Questions 8 and 13 exercise the two documented failure traces (worker crash, storage degradation) and ask for the detection and recovery story, not just the happy path.

## Beginner vs Staff

### Beginner
- Answers sampling questions with "just keep 1% of everything" and cannot say what breaks when a worker dies.
### Staff
- Distinguishes head from tail sampling by *what data each can preserve*, quantifies the worker-memory cost of tail sampling, and treats worker crashes and Kafka replays as designed-for events with documented loss windows and storage-layer dedup.
