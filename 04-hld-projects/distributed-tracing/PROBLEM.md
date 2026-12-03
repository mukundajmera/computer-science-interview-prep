# Distributed Tracing

## Problem Statement

Modern microservice architectures are highly distributed. A single user request might touch dozens or hundreds of downstream services before returning a response. When errors occur or latency spikes, it is incredibly difficult to determine *which* service in the chain caused the problem. 

We need to design a **Distributed Tracing System** (similar to Dapper, Zipkin, Jaeger, or Honeycomb) that can record the path of a request across all service boundaries, assemble these paths into a coherent DAG (Directed Acyclic Graph) of operations, and allow developers to query and visualize the resulting traces.

### Users and Scope
- Instrumented services emit spans to a local sidecar daemon over localhost; the sidecar buffers, batches and compresses so application threads never wait on telemetry.
- Readers are developers and SREs running rare but complex searches; the workload is about 99.9% writes and 0.1% reads, so the write path is optimized first.

### Constraints
- The under-2ms tail-latency budget rules out any synchronous call from the application to a remote collector.
- Ingestion must not fail when storage degrades: a durable queue holds the backlog and recovery is a drain operation, not data loss.
- The queue delivers at-least-once, so duplicates are absorbed by `(trace_id, span_id)` deduplication at the storage layer instead of slowing the write path.

### Example scenarios
1. **Storage outage**: the columnar store slows or dies; workers pause consumption, Kafka holds the backlog, and zero acknowledged spans are lost.
2. **One slow trace**: the tail sampler buffers a trace for a 30-second window and keeps it whole because one span exceeded the latency threshold, exactly the trace head-based sampling would likely have dropped.
3. **Sizing check**: 1M spans/sec at 600 bytes is about 600 MB/s and 51.84 TB/day raw; at ~5x columnar compression, 14 days of hot retention lands near 145 TB.

## Core Requirements

1. **Context Propagation:** Provide a standard mechanism to pass trace identifiers across service boundaries (HTTP headers, gRPC metadata, message queues).
2. **Ingestion & Buffering:** Receive telemetry data (Spans) from thousands of concurrent nodes without blocking the critical path of the application.
3. **Sampling:** Support strategies to reduce the volume of stored data, including head-based (random % at the edge) and tail-based (buffering entire traces and retaining them based on error/latency rules).
4. **DAG Assembly:** Reconstruct traces by linking parent and child spans and calculating critical paths and cumulative latency.
5. **Storage & Querying:** Store vast amounts of structured event data and support queries on trace ID, service name, duration, and arbitrary key-value tags.

## Capacity & Traffic Scenario

- **Traffic:** 1,000,000 spans/sec.
- **Span Size:** 600 bytes on average.
- **Retention:** 14 days hot storage.
- **Overhead:** < 2ms tail-latency overhead for instrumented apps.

## Non-Functional Requirements

- **Low Overhead:** Instrumentation must have near-zero performance impact on the host application (e.g., < 2ms tail-latency).
- **High Throughput:** The collector pipeline must handle 1,000,000 spans per second.
- **High Availability:** Ingestion cannot fail, even if the storage layer is degraded.
- **Durability (Post-Ingestion):** Once acknowledged by the buffer, spans should not be lost.
