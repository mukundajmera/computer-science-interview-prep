# Distributed Tracing System - High Level Design

## Requirements and Constraints

The full requirements are in [PROBLEM.md](./PROBLEM.md). The design targets that drive the architecture below:

| Requirement | Design target |
|---|---|
| Ingestion | `5M` spans/s peak (`100,000` requests/s x `50` spans), see [CAPACITY.md](./CAPACITY.md) |
| Instrumented-app overhead | Batched, asynchronous export, so a slow collector never blocks request threads |
| Availability | Favoured over completeness: losing some non-error traces is acceptable, losing the ingest path is not |
| Sampling | Tail-based, keeping about `1%` of traces, with error and slow traces always kept |
| Retention | `7` days of retained traces (the sizing basis in CAPACITY.md); PROBLEM.md allows `7-14` |
| Query | Find trace IDs by service, operation, tags and time range, then load full traces by ID |

Out of scope: log search, continuous profiling, and full APM dashboards beyond RED metrics derived from spans.

---

## Back-of-Envelope Estimation

[CAPACITY.md](./CAPACITY.md) holds the base arithmetic. The numbers that shape this design are repeated here, followed by the fleet sizing it implies. Per-node throughputs are scenario assumptions.

| Quantity | Value | From |
|---|---|---|
| Span rate | `5,000,000` /s | `100,000 x 50` |
| Ingest bandwidth | `2.5 GB/s` (`20 Gbps`) | `5M x 500 B` |
| Retained after tail sampling | `50,000` spans/s, `25 MB/s` | `1%` of `5M` |
| Stored data | about `2.16 TB/day`, `15.12 TB` for `7` days | `25 MB/s x 86,400` |
| Tail-sampling buffer | `75 GB` | `2.5 GB/s x 30 s` |

### Fleet Sizing (Assumptions)
- **Collectors:** Assume a node handles `250 MB/s` (about `2 Gbps`). `2.5 GB/s` needs `10` nodes at full load, so plan `20` to run at about `50%` and absorb a burst or a lost zone. Each then takes `125 MB/s`.
- **Kafka:** With replication factor `3`, the cluster writes `2.5 GB/s x 3 = 7.5 GB/s`. At an assumed `150 MB/s` of sustained write per broker, that is `50` brokers.
- **Stream processors:** CAPACITY.md spreads the `75 GB` buffer over `10` nodes, which is `7.5 GB` of buffer and `250 MB/s` of input per node. Partitioning by `trace_id` keeps each trace on one node.
- **Trace rate:** `100,000` traces/s arrive and about `1,000` traces/s are kept (`1,000 x 50 = 50,000` spans/s), so the trace store sees a small, steady write load compared with ingest.

### Decision Notes
- **What forces the design:** Ingest bandwidth and the tail-sampling buffer, not storage. The `75 GB` buffer is held for every trace to decide on about `1%`, which is why partitioning by `trace_id` and a bounded window matter more than disk size.

---

## High-Level Architecture

A distributed tracing system typically follows a pipeline architecture designed to ingest, process, store, and serve telemetry data with high throughput and low latency. See [CAPACITY.md](./CAPACITY.md) for the 5M spans/sec sizing and 75 GB tail-sampling buffer math, and [COMPARISON.md](./COMPARISON.md) for how this pack differs from [Distributed Tracing](../distributed-tracing/DESIGN.md).

### Core Components

#### 1. Tracing Agents / SDKs
- Embedded within application code (e.g., OpenTelemetry SDK).
- Generates spans, injects/extracts context across process boundaries (W3C TraceContext).
- Performs local buffering, batching, and often **Head-Based Sampling** before sending data over the network via gRPC or UDP.

#### 2. Collector / Ingestion Layer
- Horizontally scalable stateless services.
- Receives batches of spans from various agents.
- Performs basic validation, formatting, and enriches data if necessary.
- Acts as a buffer to handle traffic spikes. 
- For **Tail-Based Sampling**, collectors route spans with the same Trace ID to specific downstream aggregators using consistent hashing.

#### 3. Message Queue (Buffer)
- e.g., Apache Kafka.
- Decouples ingestion from processing and storage.
- Absorbs massive traffic spikes and prevents downstream systems (like databases) from being overwhelmed.

#### 4. Stream Processors / Aggregators
- Reads from the message queue.
- If using Tail-Based Sampling, buffers all spans for a trace in memory for a short window (e.g., 10-30 seconds).
- Evaluates the complete trace against sampling rules (e.g., keep if `error=true` or `duration > 2s`).
- Forwards selected traces to storage and discards the rest.
- Aggregates metrics (e.g., RED metrics - Rate, Errors, Duration) and writes them to a Time Series Database (TSDB).

#### 5. Storage Layer
Tracing requires specific storage patterns:
- **Trace Storage (Blob/Object Storage or NoSQL):** e.g., Cassandra, ScyllaDB, or S3-compatible storage for older traces. Optimized for high-throughput writes and point lookups by Trace ID.
- **Search Index (Inverted Index):** e.g., Elasticsearch, OpenSearch, or ClickHouse. Used to index tags, service names, and operations to quickly find Trace IDs that match user queries.

#### 6. Query Service & UI
- Provides an API for the frontend UI.
- Queries the Search Index to find Trace IDs.
- Retrieves the full span payloads from Trace Storage using the Trace IDs.
- Reconstructs the trace tree (DAG) and visualizes the timeline, relationships, and bottlenecks.

## System Architecture Diagram

```mermaid
flowchart LR
    subgraph Services [Instrumented Microservices]
        S1[Service A + OTel SDK]
        S2[Service B + OTel SDK]
        S3[Service C + OTel SDK]
    end

    S1 -->|OTLP gRPC / HTTP| LB[L7 Load Balancer]
    S2 -->|OTLP gRPC / HTTP| LB
    S3 -->|OTLP gRPC / HTTP| LB

    LB --> COL[Stateless Collector Fleet<br/>Consistent Hash by trace_id]
    COL -->|Partitioned by trace_id| KAFKA[(Apache Kafka)]
    KAFKA --> PROC[Stream Processors<br/>30s Tail-Sampling Buffer]

    PROC -->|Retained Spans 1%| CASS[(Cassandra / ScyllaDB<br/>Raw Trace Store)]
    PROC -->|Searchable Metadata| ES[(Elasticsearch / OpenSearch<br/>Tag & Service Index)]
    PROC -->|100% Pre-Sampling RED| TSDB[(Metrics TSDB)]

    UI[Tracing UI] --> QAPI[Query Service API]
    QAPI -->|1. Find Trace IDs| ES
    QAPI -->|2. Fetch Full Spans| CASS
    CFG[Sampling Control Plane] -.->|Dynamic Rules| S1
    CFG -.->|Tail Policies| PROC
```

## API / System Interface

### Protocol & Auth Model
- **Ingestion:** OTLP over **gRPC** (`opentelemetry.proto.collector.trace.v1.TraceService/Export`) for low-overhead batched uploads, with **OTLP/HTTP** (`POST /v1/traces`) as a fallback. Authenticated via service-to-service mTLS or scoped bearer tokens with `X-Tenant-Id` isolation.
- **Query & Sampling Control Plane:** HTTPS REST/JSON behind an API Gateway with RBAC and per-caller rate limits.

### 1. Span Ingestion API (`POST /v1/traces`)
Accepts batched spans from application SDKs or regional agents and routes them to Kafka partitioned by `traceId`.

```http
POST /v1/traces
Authorization: Bearer <service-token>
Content-Type: application/json

{
  "resourceSpans": [
    {
      "resource": {
        "attributes": [
          { "key": "service.name", "value": { "stringValue": "checkout-service" } }
        ]
      },
      "scopeSpans": [
        {
          "spans": [
            {
              "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
              "spanId": "00f067aa0ba902b7",
              "parentSpanId": "a2fb4a1d1a96d312",
              "name": "ProcessPayment",
              "startTimeUnixNano": "1678886400000000000",
              "endTimeUnixNano": "1678886400150000000",
              "attributes": [
                { "key": "http.status_code", "value": { "intValue": 500 } },
                { "key": "error", "value": { "boolValue": true } }
              ]
            }
          ]
        }
      ]
    }
  ]
}
```
**Response (`200 OK`):**
```json
{
  "partialSuccess": {
    "rejectedSpans": "0"
  }
}
```

### 2. Trace Query APIs (`GET /api/v1/traces/{traceId}` & Search)

#### Fetch Trace by ID (Cassandra / ScyllaDB Lookup)
```http
GET /api/v1/traces/4bf92f3577b34da6a3ce929d0e0e4736
Authorization: Bearer <user-token>
```
**Response (`200 OK`):**
```json
{
  "trace_id": "4bf92f3577b34da6a3ce929d0e0e4736",
  "span_count": 18,
  "duration_ms": 412,
  "spans": [
    {
      "span_id": "00f067aa0ba902b7",
      "parent_span_id": "a2fb4a1d1a96d312",
      "service_name": "checkout-service",
      "operation_name": "ProcessPayment",
      "start_time_unix_nano": 1678886400000000000,
      "duration_nano": 150000000,
      "tags": { "http.status_code": "500", "error": "true" }
    }
  ]
}
```

#### Search Traces by Service, Tags, and Time Window (Elasticsearch -> Cassandra)
```http
GET /api/v1/traces?service=checkout-service&operation=ProcessPayment&tag=error:true&min_duration_ms=100&start=2026-11-28T10:00:00Z&end=2026-11-28T10:15:00Z&limit=20&cursor=eyJ0cyI6MTY3ODg4NjQwMH0=
Authorization: Bearer <user-token>
```
**Response (`200 OK`):**
```json
{
  "traces": [
    {
      "trace_id": "4bf92f3577b34da6a3ce929d0e0e4736",
      "root_service": "api-gateway",
      "root_operation": "POST /checkout",
      "start_time": "2026-11-28T10:12:04.120Z",
      "duration_ms": 412,
      "error_count": 1,
      "span_count": 18
    }
  ],
  "next_cursor": "eyJ0cyI6MTY3ODg4NjMwMH0="
}
```

### 3. Sampling Configuration API (`GET / PUT /api/v1/sampling/config`)
Lets operators update head-based and tail-based sampling rules dynamically without redeploying services.

```http
GET /api/v1/sampling/config?service=checkout-service
PUT /api/v1/sampling/config
Authorization: Bearer <admin-token>
Content-Type: application/json

{
  "version": 12,
  "head_sampling": {
    "default_rate": 1.0,
    "per_service_overrides": {
      "healthcheck-service": 0.001
    }
  },
  "tail_sampling": {
    "buffer_window_sec": 30,
    "keep_on_error": true,
    "latency_threshold_ms": 2000,
    "baseline_probabilistic_rate": 0.01
  }
}
```
**Response (`200 OK`):** Returns the persisted sampling policy with incremented `version` and `etag` for optimistic concurrency.

### Error Model
- `400 Bad Request`: Malformed `traceId` (must be 32 hex chars), invalid time range (`start >= end`), or sampling rate outside `[0, 1]`.
- `401 / 403`: Invalid token or insufficient RBAC scope for cross-tenant queries or sampling updates.
- `404 Not Found`: Trace ID was dropped by tail sampling or expired past the 7-day retention TTL.
- `413 Payload Too Large`: Span batch exceeds collector payload cap (e.g., 4 MB); SDK splits and retries.
- `429 Too Many Requests`: Tenant exceeded ingestion or query quota; includes `Retry-After`.
- `503 Service Unavailable`: Kafka or query index under backpressure; SDK drops spans once its local ring buffer fills rather than blocking application threads.

## Data Model

### Span Record
```json
{
  "trace_id": "1234abcd",
  "span_id": "5678efgh",
  "parent_span_id": "9012ijkl", // null for root span
  "service_name": "checkout-service",
  "operation_name": "ProcessPayment",
  "start_time_unix_nano": 1678886400000000000,
  "duration_nano": 150000000,
  "tags": {
    "http.status_code": "500",
    "error": "true"
  },
  "events": [ // Logs attached to the span
    { "time": 1678886400050000000, "name": "Payment Gateway Timeout" }
  ]
}
```

## Deep Dives

### Deep Dive A: Tail Sampling Needs Trace Affinity
- **Bottleneck:** A keep or drop decision needs every span of a trace in one place, but spans arrive from many services and collectors.
- **Chosen pattern:** Collectors and Kafka partition by `trace_id`, so one stream processor sees the whole trace and holds it for the `30 s` window before applying rules such as `error = true` or `duration > 2 s`.
- **Late spans:** A span can arrive after the window closes. The processor keeps the decision for a trace ID for a short period (assume `60 s`) and applies it to late spans instead of opening a new buffer.
- **Trade-off accepted:** The window is a latency and memory bill. A longer window catches slower traces and costs `2.5 GB` of buffer for each extra second. A shorter window drops the tail of long traces.

### Deep Dive B: Metrics Before Sampling
- **Bottleneck:** Sampling to `1%` would make rate and error figures wrong if they were computed from stored traces.
- **Chosen pattern:** Compute RED metrics (rate, errors, duration) from `100%` of spans before the sampling decision and write them to the metrics store, as the architecture diagram shows.
- **Trade-off accepted:** The processors do two jobs. Metrics aggregation must stay cheap, such as counters per service and operation, or it competes with the sampling buffer for memory.

### Deep Dive C: Two-Step Query
- **Bottleneck:** The trace store is built for lookups by `trace_id`, but users search by service, tag and time.
- **Chosen pattern:** The query service asks the search index for matching trace IDs, then fetches full traces from the trace store by ID.
- **Sizing:** The index sees about `1,000` new traces/s. Indexing only service, operation and a short allow-list of tags (assumption: about `3` per span) keeps the index to roughly `150,000` entries/s rather than every attribute.
- **Trade-off accepted:** Tags outside the allow-list cannot be searched. They are still visible once the trace is open.

---

## Cross-Links
- [Problem Statement](./PROBLEM.md) | [Approach](./APPROACH.md) | [Capacity Estimation](./CAPACITY.md)
- [Comparison](./COMPARISON.md) | [Common Pitfalls](./PITFALLS.md) | [Strong Answer](./STRONG-ANSWER.md)
- Sibling pack: [Distributed Tracing](../distributed-tracing/DESIGN.md)