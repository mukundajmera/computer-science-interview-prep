# Flink: Deep Dive and Architecture

**Deep dive**: See [Stream Processing](../stream-processing/THEORY.md) for canonical theory.

## What is it?

Apache Flink is a distributed stream processing engine for low-latency stateful computations over continuous event streams. Unlike batch systems that treat streams as a sequence of files, Flink treats everything as a stream: a bounded stream is simply the special case called batch. The same runtime therefore covers real-time pipelines and backfills with one programming model.

## 1. Programming Model: Streams, Windows, and State

A Flink job is a directed graph of **operators** (source, map/filter/keyBy/window/aggregate, sink) running in parallel subtasks across the cluster. The two ideas that define the model:

- **State:** operators remember data across events - a running count, a user's session, a join buffer. Flink manages this state explicitly, snapshots it for fault tolerance, and can store it embedded (in-JVM or RocksDB) so state can far exceed memory.
- **Time:** events can be processed by **processing time** (when they arrive) or **event time** (when they happened). Event time is what makes out-of-order and replayed data correct: windows close on **watermarks**, which are the engine's estimate that no event earlier than time T is still coming. A late event arrives after its watermark; you choose to drop it, side-output it, or extend allowed lateness.

`keyBy` partitions the stream so all events for one key flow to the same subtask, which is what makes per-key state local and fast - and also what makes a skewed key a hot subtask.

## 2. Processing Path: Sources to Sinks

Data flows continuously through the operator graph without intermediate storage between operators: records stream directly from one subtask to the next over the network, pipelined rather than staged. That pipelining is why Flink latency is measured in milliseconds rather than minutes. State lives inside the operators; sinks commit results outward (Kafka, a database, files) and are where end-to-end delivery semantics are decided.

**Backpressure** propagates naturally: if a slow operator cannot keep up, its input buffers fill, the upstream operator slows, and the lag becomes visible as growing buffer usage rather than silent data loss. Sustained backpressure means the pipeline is under-provisioned or an operator is skewed.

## 3. Fault Tolerance: Checkpoints and Exactly-Once

Flink snapshots all operator state and source positions (for example Kafka offsets) periodically and consistently via **checkpointing** (an implementation of the Chandy-Lamport idea using barrier records injected into the streams). On failure the job restarts from the last completed checkpoint: sources rewind to the recorded positions, state is restored, and processing continues.

- **At-least-once within the engine** is the floor; duplicates after recovery are possible at sinks unless handled.
- **Exactly-once end-to-end** requires the sink to participate: two-phase-commit sinks (or idempotent/transactional writes) commit output only when the checkpoint that covers it completes. The guarantee is "state and outputs reflect each input record exactly once", not that no record is ever processed twice internally.

Checkpoints are incremental for large state, and **savepoints** are the manually triggered, job-upgrade-friendly version of the same mechanism.

## 4. Failure Behavior

- **Worker loss:** the job restarts failed subtasks from the latest checkpoint; sources rewind, so recovery replays a bounded window of input. Non-idempotent side effects outside checkpointed sinks can duplicate.
- **State growth:** state that grows without bound (sessions that never close, joins without expirations) outgrows the state backend and slows checkpoints; set state TTLs deliberately.
- **Watermark stalls:** one idle or slow source partition can hold back the job-wide watermark, delaying every window; configure idle-source handling.
- **Skewed keys:** a hot key overloads one subtask while others idle; pre-aggregate or salt the key.

## 5. When to Choose Flink

Choose Flink for stateful, low-latency processing over unbounded data: real-time aggregations and metrics, sessionization, fraud and anomaly detection, event-driven applications, CDC-driven pipelines, and streaming joins - especially when event-time correctness matters. Choose a batch engine when the data is bounded and latency is measured in hours, and a simple consumer loop when there is no state or windowing to manage.

## 6. Trade-offs

1. **Event-time correctness vs. operational complexity.** Watermarks, allowed lateness, and state TTLs make out-of-order data correct, but they are concepts the team must actually operate; processing-time pipelines are simpler and wrong in the presence of late data.
2. **Low latency vs. resource cost.** A continuously running job holds resources around the clock; if the real requirement is hourly freshness, a scheduled batch job is far cheaper.
3. **Managed state vs. checkpoint discipline.** Large embedded state makes sophisticated pipelines possible, but checkpoint size and recovery time grow with it, and a job you cannot snapshot quickly is a job you cannot restart safely.

## 7. Sizing Example (Labeled Estimates)

Suppose a clickstream of 100,000 events/second at ~500 bytes each (estimate): ~50 MB/s of ingest, ~4.3 TB/day raw (estimate: 100,000 x 500 B x 86,400 s). A job keeping a 30-minute session window over ~10 million active users with ~1 KB of state each (estimate) carries ~10 GB of managed state (estimate) - well within a small cluster with an embedded RocksDB backend, and checkpoints of that size complete in seconds to a durable store. The shape that matters: state size = concurrent keys x per-key state x retention window, and checkpoint interval trades recovery time against snapshot overhead.

## 8. Failure Modes to Handle

1. **Backpressure from a slow sink or skewed key:** visible as saturated buffers; fix parallelism, keys, or the sink.
2. **Checkpoint timeouts:** state too large or storage too slow; recovery objectives silently slip.
3. **Unbounded state growth:** missing TTLs turn a healthy job into a slow-failing one.
4. **Late-event floods:** a source outage followed by replay makes watermarks jump and windows fire en masse.
5. **Zombie side effects:** non-transactional sinks duplicate output after recovery; use exactly-once sinks or idempotent writes.

## Code and Tests
This directory (`flink/`) is the canonical location for implementation examples and tests.

## 📊 Diagrams

- [Stateful stream with checkpoints](./diagrams/stateful-stream-with-checkpoints.mmd) - shows a source feeding a keyed window operator with local state and a sink, with checkpoint barriers flowing through the stream so state and source offsets are snapshotted together.
