# Approach: Distributed Tracing

Designing a distributed tracing system requires solving for three distinct phases: **Collection & Propagation**, **Ingestion & Processing**, and **Storage & Querying**. Each phase is owned by one hard constraint from the requirements, and the architecture falls out once those are named.

## Phase 0: Frame the Constraints First

Before drawing anything, pin the four numbers that drive every later choice:

- **Throughput:** 1,000,000 spans/sec at ~600 bytes each - ~600 MB/s, ~51.84 TB/day of ingest.
- **Retention:** 14 days hot, which with ~5x columnar compression lands near 145 TB.
- **Overhead:** under 2ms tail-latency impact on instrumented applications.
- **Workload shape:** 99.9% writes, 0.1% reads - optimize the write path first.

## Collection & Propagation

The edge gateway or first service generates a unique `Trace ID`. As the request moves through the system, each operation (database call, downstream HTTP request) is recorded as a `Span` with its own `Span ID`. To link them, we pass the `Trace ID` and the current `Span ID` (as the `Parent ID`) to the next service.

The architecture adopts the **W3C Trace Context standard**: the header `traceparent: 00-{trace-id}-{parent-id}-{trace-flags}` carries context across HTTP, gRPC, and message-queue boundaries. A standard here is not a nicety - it is what keeps third-party services and heterogeneous stacks joinable into one DAG.

To respect the 2ms overhead budget, services never call a remote collector synchronously. They emit spans to a **local sidecar daemon** over localhost (UDP or gRPC); the sidecar buffers, batches, and compresses. Application threads never wait on telemetry.

## Ingestion & Processing

The sidecar forwards to an ingestion gateway, which writes into **Kafka partitioned by `trace_id`**. Kafka plays two roles at once:

1. **Durable shock absorber.** Ingestion must not fail when storage degrades. When ClickHouse slows or dies, workers pause consumption, Kafka holds the backlog, and recovery is a drain operation - not a data-loss postmortem.
2. **Stateful routing key.** Partitioning by `trace_id` guarantees that every span of one trace reaches one worker - the precondition for tail-based sampling.

**Ingestion workers** consume the partitions and apply **tail-based sampling**: buffer all spans of a trace in memory for a short window (e.g., 30s), and when the window closes, keep the whole trace if it contains an error span or exceeds the p99 latency threshold (> 1s); otherwise drop it. This preserves exactly the traces head-based sampling loses, at the cost of full-volume transmission and worker memory.

## Storage & Querying

Spans are highly structured immutable events - ideal for a **columnar database** (ClickHouse in the design). Columnar storage gives the compression (~5x) that makes 14-day retention affordable and the vectorized aggregation that trace search and DAG assembly need.

The schema sorts by `(trace_id, start_time)` for direct trace lookup and indexes `service_name` plus the `tags` map for the 0.1% read workload: find traces by service, duration, or arbitrary key-value tags like `http.status_code` or `user_id`.

Because Kafka delivers at-least-once, worker restarts replay spans. Rather than slowing the write path with synchronous lookups, duplicates are absorbed by `(trace_id, span_id)` deduplication at the storage layer (`ReplacingMergeTree` / query-time dedup).

## Failure Design (Deliberate, Not Defensive)

Two failure traces are part of the approach, not afterthoughts:

- **Storage degradation:** workers pause, Kafka absorbs, backlog drains on recovery. Zero span loss after Kafka acknowledgement - this is the availability contract.
- **Worker crash:** consumer-group rebalance moves the partition; the dead worker's in-memory sampling buffer is lost, producing a brief window of dropped or fragmented traces. Accepted, bounded, and documented.

## Order of Operations in the Interview

1. Constraints and query patterns (2 min).
2. Propagation standard and span model (3 min).
3. The pipeline: sidecar, gateway, Kafka, workers, ClickHouse (5 min).
4. Sampling deep dive - head vs tail economics (5 min).
5. Failure traces and capacity math (5 min).

## Beginner vs Staff

### Beginner
- Draws boxes first and discovers the constraints when asked.
### Staff
- Derives the boxes from the constraints, and can say which requirement each component exists to serve.

## Design Contract

- Full architecture and the mermaid diagram live in [DESIGN.md](./DESIGN.md) and [architecture.mmd](./diagrams/architecture.mmd).
- The in-memory simulators under `java/` and `python/` implement the tail sampler and DAG assembler described here; see [CODE-WALKTHROUGH.md](./CODE-WALKTHROUGH.md) for how the code maps to these phases.

## What This Approach Optimizes For

- Never losing acknowledged telemetry, even during storage outages.
- Preserving the traces that matter (errors, p99 latency) instead of a random sample.
- Keeping instrumentation invisible to the host application's latency budget.
