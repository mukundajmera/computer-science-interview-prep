# Common Pitfalls: Distributed Tracing

Concrete failure modes, each with the signal that exposes it and the fix. Anchored to the architecture in [DESIGN.md](./DESIGN.md): sidecar collection, Kafka buffer partitioned by `trace_id`, tail-sampling workers, ClickHouse storage.

## Collection and Propagation

- **Blocking the application on telemetry.** Assuming apps can POST every span to a central collector over HTTP.
  *Signal: application tail latency climbs past the 2ms overhead budget under load; thread pools saturate on collector slowness.*
  *Fix: spans go to a local sidecar over localhost (UDP or gRPC); the sidecar batches and compresses so the app thread never waits on the network.*

- **Broken parent-child links from non-standard propagation.** Inventing a custom header or dropping context at one hop (often a message queue boundary).
  *Signal: assembled DAGs show orphaned root spans that are clearly mid-request operations; traces split into disconnected fragments.*
  *Fix: propagate the W3C `traceparent` header end to end, including through async boundaries, so `parentSpanId` chains stay intact.*

- **Trusting wall-clock timestamps across machines.** Assembling the DAG from raw `start_time` values on skewed servers.
  *Signal: child spans appear to start before their parents; negative or absurd durations in the trace view.*
  *Fix: use causal bounds - clamp child spans inside the parent window - and surface skew instead of silently reordering.*

## Ingestion and Sampling

- **Relying solely on head-based sampling for error diagnostics.** A random 1% keep/drop at the edge via the `traceparent` header.
  *Signal: production incidents with no matching traces; the failing 1-in-10,000 request is never sampled.*
  *Fix: pair lightweight head sampling with stateful tail-based sampling in the ingestion workers, which buffer whole traces for ~30s and keep any trace with an error or > 1s duration.*

- **Misunderstanding tail-based sampling as row-by-row filtering.** Trying to keep/drop each span independently as it arrives.
  *Signal: stored "error traces" contain only the error span with no surrounding causality; traces are unusable for debugging.*
  *Fix: tail sampling is a whole-trace decision - buffer all spans of a `trace_id` for the window, evaluate, then keep or drop the trace as a unit.*

- **Partitioning Kafka randomly instead of by `trace_id`.**
  *Signal: workers each see a subset of a trace; tail-sampling windows expire with incomplete buffers and keep/drop decisions are made on fragments.*
  *Fix: partition by `trace_id` so every span of a trace routes to the same worker, making the local 30-second buffer complete.*

- **Writing spans directly from collectors to ClickHouse without a buffer.**
  *Signal: telemetry loss and backpressure whenever ClickHouse degrades or compacts; gaps in storage during incidents - exactly when traces are needed most.*
  *Fix: decouple with the durable Kafka buffer so workers pause and drain the backlog after recovery; 1M spans/sec (~600 MB/s) must never depend on storage health.*

## Storage and Operations

- **Elasticsearch defaulting.** Reaching for a document store because it is familiar from log search.
  *Signal: write throughput ceilings, poor compression, and slow aggregations at 1M spans/sec with high-cardinality tags.*
  *Fix: columnar storage (ClickHouse in the design) - vectorized aggregation, ~5x compression, and a write-heavy (99.9%) workload fit.*

- **Omitting deduplication for at-least-once Kafka replays.**
  *Signal: after a worker restart or storage timeout, trace views show doubled spans; duration sums are inflated.*
  *Fix: deduplicate on `(trace_id, span_id)` with ClickHouse `ReplacingMergeTree` or query-time dedup - never with synchronous lookups on the write path.*

- **Ignoring in-memory tail-sampling loss during worker crashes and rebalances.** Holding 30 seconds of full-volume spans in worker RAM with no loss plan.
  *Signal: consumer-group rebalance events correlate with fragmented traces and dropped windows in storage.*
  *Fix: bound per-worker memory, monitor rebalance rates, and document the brief crash-window loss in the availability contract - it is an accepted trade-off, not a surprise.*

## Beginner vs Staff

### Beginner
- Treats tracing as "collect logs and put them in a database"; discovers sampling, partitioning, and dedup only after production gaps appear.
### Staff
- Names the two stateful risks up front - tail-sampling buffers in worker RAM and at-least-once replay into storage - and designs partitioning, dedup, and the documented crash-window loss before writing the first line.
