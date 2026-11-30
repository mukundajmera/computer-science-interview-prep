# Strong Answer: Distributed Tracing

Two lengths: a 90-second summary for time-boxed interviews, and a 5-minute version that adds the failure and capacity story. Both stay inside [DESIGN.md](./DESIGN.md).

## 90-Second Version

**Say:** "To design this Distributed Tracing System, I've chosen a write-heavy telemetry pipeline architecture.

The core flow starts with Context Propagation using the W3C Trace Context standard. Applications generate Spans and send them asynchronously via UDP or local gRPC to a local Collector Sidecar to ensure zero blocking on the critical path - that is how we meet the under-2ms overhead constraint.

The sidecars batch and send the data to a central Kafka cluster. Kafka is critical here as a durable buffer; it absorbs traffic spikes and prevents data loss if our storage tier experiences downtime.

From Kafka, we use Ingestion Workers to consume the streams, partitioned by Trace ID. This allows us to implement Tail-based sampling - we buffer the spans in memory for 30 seconds and only write the full trace to storage if it contains an error or exceeds a p99 latency threshold.

Finally, the surviving spans are written to ClickHouse. A columnar database is ideal here for high-throughput writes, massive compression, and fast analytical queries required to assemble and visualize the Trace DAGs."

## 5-Minute Version

**Open with requirements:** "The four constraints that shape everything: 1 million spans per second ingestion, 14 days of hot storage, under 2 milliseconds of latency overhead for instrumented apps, and a 99.9% write workload. Query patterns are lookup by trace ID and filtered search by service, duration, and arbitrary tags."

**Propagation:** "Every request gets a trace ID at the edge; each operation is a span with its own ID and a parent span ID, propagated with the W3C `traceparent` header across HTTP, gRPC, and queue boundaries. The parent-child chain is what lets us assemble the trace as a DAG later."

**Collection:** "Apps never make network calls for telemetry. They emit spans to a local sidecar over localhost, which batches and compresses. That single decision is what keeps us inside the 2ms overhead budget."

**Buffering:** "The ingestion gateway writes to Kafka partitioned by trace ID. Two things fall out of that: durability - ingestion survives a full ClickHouse outage because Kafka holds the backlog - and stateful routing, which tail sampling needs."

**Sampling:** "Head sampling alone would drop exactly the rare errors we debug for. So the edge samples everything and workers do tail-based sampling: buffer a whole trace for 30 seconds, keep it if any span errors or the trace exceeds a second, drop it otherwise. The cost is worker memory and a brief loss window if a worker crashes mid-buffer - I accept that and document it."

**Storage and dedup:** "Spans land in a columnar store: 51.84 TB a day raw, about 145 TB after 5x compression for the 14-day window. Kafka is at-least-once, so replays after worker restarts create duplicates; we dedup on trace ID plus span ID at the storage layer with ReplacingMergeTree instead of slowing the write path."

**Close with trade-offs:** "The three decisions I'd defend: Kafka over direct writes because ingestion may never fail; worker-memory tail sampling over an external state store because the partition-per-trace routing makes local state free; and columnar over document storage because this workload is structured, write-heavy, and aggregation-bound."

## Likely Interruptions and Short Answers

- **"Why not sample at the edge and save the bandwidth?"** - "Head sampling is blind to the traces we debug for: a 1% random keep loses the rare error. I keep edge sampling available as a volume knob, but the error-preserving decision has to happen after the whole trace exists, which is the tail sampler."
- **"What happens when ClickHouse dies?"** - "Nothing, from the outside. Workers hit write timeouts and pause their Kafka consumption; the backlog accumulates in Kafka; on recovery the workers drain it. Spans acknowledged by Kafka are durable, so no telemetry is lost."
- **"What happens when a worker dies?"** - "The consumer group rebalances and a peer takes its partitions. The cost is the dead worker's in-memory sampling buffers - a short window of dropped or fragmented traces. Replayed spans are deduplicated on trace and span ID at the storage layer."
- **"Why ClickHouse and not Elasticsearch?"** - "The workload: structured immutable events, 1M writes a second, high-cardinality tags, aggregation-heavy reads. Columnar storage gives roughly 5x compression and vectorized aggregation; the document model optimizes for full-text search, which is not the query pattern here."
- **"How do you build the DAG when server clocks disagree?"** - "By causality, not wall time. A child span is clamped inside its parent's start-end window; large skew is surfaced as a data-quality signal instead of being silently corrected."

## Delivery Notes

- Lead with the constraint list; it pre-answers the interviewer's first three questions.
- Name the crash-window loss before being asked - volunteering a known weakness reads as honesty, not failure.
- Keep one number per sentence in the capacity section; chained arithmetic out loud loses the room.

## Beginner vs Staff

### Beginner
- Recites the component list in diagram order with no constraints attached.
### Staff
- Tells the same story as a chain of constraint-driven decisions, and lands the trade-off close with numbers still on the table.

## What the Interviewer Is Scoring

A mental checklist to hit before closing:

- Constraint recall: 1M spans/sec, 14-day retention, < 2ms overhead, write-heavy ratio - all four named.
- A standard for propagation (W3C Trace Context), not a custom scheme.
- A reason for every hop: sidecar for overhead, Kafka for durability and routing, workers for sampling, ClickHouse for the workload shape.
- Sampling stated as an economics problem: what each strategy costs and what each preserves.
- Failure handling with detection and recovery, plus the one accepted loss window stated openly.
- Capacity arithmetic that ties back to the technology choices.

## If Time Runs Short

Cut the 5-minute version to requirements, the pipeline in one sentence per hop, the sampling decision, and the trade-off close. Never cut the failure story - it is the highest-signal minute of the answer.
