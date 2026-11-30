# Architecture Comparisons: Distributed Tracing

The options below are the ones `DESIGN.md` already names - each table shows the chosen option, the alternative, and the deciding constraint from the requirements (1M spans/sec, 14-day hot retention, < 2ms app overhead).

## Storage Engine: Columnar vs Document

| Feature | Elasticsearch (Document) | ClickHouse (Columnar) |
|---|---|---|
| **Write Throughput** | Medium/High | Extremely High |
| **Compression** | Moderate | Excellent (~5x in the design's estimate) |
| **Query Speed (Aggregations)** | Fast (inverted index) | Extremely fast (vectorized execution) |
| **Schema Flexibility** | High (dynamic mapping) | Moderate (Map types / schema migrations) |
| **Fit for 99.9% writes** | Struggles at 1M spans/sec | Designed for it |
| **Best For** | Full-text search on logs | Structured telemetry (traces, metrics) |

*Decision: columnar. Structured immutable span events, 51.84 TB/day ingest, and aggregation-heavy trace queries all favor vectorized columnar execution and compression - the 14-day hot window lands at ~145 TB instead of ~726 TB raw.*

## Sampling Strategy: Head vs Tail

| Strategy | Head-Based Sampling | Tail-Based Sampling |
|:---:|---|---|
| **Decision Point** | At the edge/gateway | Post-collection (ingestion workers) |
| **Network Overhead** | Low (drops data early) | High (transmits 100% to workers) |
| **Value of Kept Data** | Random (misses rare errors) | High (keeps every error / p99 trace) |
| **Memory Cost** | None | 30s of full-volume spans per worker |
| **Complexity** | Low (flag on `traceparent`) | High (stateful buffering + routing) |

*Decision: both, layered. Head sampling stays available as a cheap volume knob at the edge; tail sampling in the workers guarantees anomalous traces survive. The design accepts the worker-memory cost and the crash-window loss that comes with in-memory buffering.*

## Ingestion Buffering: Kafka vs Direct-to-Storage

| Property | Kafka Buffer | Direct to ClickHouse |
|---|---|:---:|
| **Ingestion availability during storage outage** | Unaffected (buffer absorbs) | Fails or drops spans |
| **Spike absorption (15x bursts)** | Elastic backlog | Backpressure onto apps |
| **Replay / recovery** | Re-consume partitions | None - lost writes are gone |
| **Duplicate risk** | At-least-once (needs dedup) | Lower, but irrelevant when down |
| **Operational cost** | Extra cluster to run | Simplest path |

*Decision: Kafka. The availability contract says ingestion cannot fail even when storage is degraded; the duplicate cost is handled by `(trace_id, span_id)` dedup via `ReplacingMergeTree` rather than synchronous write-path checks.*

## Tail-Sampling State: Worker Memory vs External Store

| Property | Worker Memory | Redis (external) |
|:---|:---:|---:|
| **Latency per batch** | No network hop | Extra round-trip per span batch |
| **Crash durability** | Buffer lost (crash window) | State survives worker crashes |
| **Scaling model** | Kafka partition count bounds it | Independently scaled state tier |
| **Operational surface** | None extra | New stateful component to run |

*Decision: worker memory. Partitioning Kafka by `trace_id` already makes the worker the single owner of a trace's state, so local buffers are the lowest-latency home for it; the documented crash window is the accepted price.*

## Collection Transport: Local Sidecar vs Direct Collector

| Property | Local Sidecar (UDP/gRPC) | Direct HTTP to Collector |
|---|---|:---|
| **App critical-path impact** | ~Zero (localhost, async) | Network call per span batch |
| **Meets < 2ms overhead** | Yes | No under load |
| **Batching/compression** | Centralized in sidecar | Each app reimplements it |
| **Deployment cost** | Agent per host/pod | None |

*Decision: sidecar. The 2ms tail-latency overhead constraint rules out synchronous collector calls from application threads.*

## Beginner vs Staff

### Beginner
- Picks tools by familiarity ("Elasticsearch because Jaeger used it") without matching them to the write-heavy, high-cardinality workload.
### Staff
- Argues each row from the requirements: availability contract drives Kafka, the 2ms overhead drives the sidecar, the compression math drives ClickHouse, and the error-preservation requirement drives tail sampling with its memory cost stated.
