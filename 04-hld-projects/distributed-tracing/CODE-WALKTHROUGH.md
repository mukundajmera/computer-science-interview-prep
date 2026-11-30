# Code Walkthrough: Distributed Tracing Simulator

This document outlines how the in-memory implementations (`v1-basic`, plus `v2-extended` and `v3-optimized` where present) reflect the architecture and failure traces described in `DESIGN.md`. Both Java and Python versions achieve full behavioral parity without using external frameworks, package managers, or non-standard libraries.

## Module Map: Code to Architecture

| Design Component (DESIGN.md) | Code Module | Responsibility |
|:---|:---|:---|
| Ingestion Worker (sampling) | `TailSampler` | Buffers spans per `trace_id`, keeps/drops whole traces at window close |
| Ingestion Worker (assembly) | `DAGAssembler` | Links spans into the parent-child DAG, isolates roots |
| Span model | `Span` / `models.py` | Immutable span record: IDs, timestamps, duration, error flag |
| Ingestion entry point | `Ingestion` | Accepts spans and routes them into the sampler |

## 1. Tail-Based Sampling

The `TailSampler` module acts as the "Ingestion Worker" from the design doc. Rather than sampling head-based (random 1% at the edge), it uses tail-based sampling by collecting incoming spans into memory buffers partitioned by `traceId` (a dictionary/map). It evaluates the entire trace when `evaluateWindow` is called.

If a trace contains an error (`span.isError()`) or exceeds the latency threshold (e.g., > 1 second duration), the entire trace is preserved and returned. Otherwise, it is dropped.

Key parity points between languages:

- The keep/drop decision is made on the **whole buffered trace**, never per span - mirroring the design rule that tail sampling is a whole-trace decision.
- The keep predicates are the two from the design: **any error span**, or **duration above threshold**.
- Buffers are keyed by trace ID alone, mirroring Kafka's `trace_id` partitioning.

## 2. Trace DAG Assembly

To reconstruct parent-child relationships before storage, the `DAGAssembler` module processes lists of spans. It iterates through them, connecting spans with a `parentSpanId` to their respective parent nodes. Spans without a `parentSpanId`, or those whose parent is missing from the list (fragmented traces), are pushed into the root list.

This models the query-side reality of the design: storage holds flat span rows, and the DAG is reassembled at read time - including the degraded case where a fragment arrives without its parent.

## 3. Failure Trace Implementation

The core design documentation includes an explicit failure trace:

**Ingestion Worker Crash:**
> A worker applying tail-based sampling crashes. Some in-memory span buffers (tail sampling state) may be lost, leading to dropped or fragmented traces during the short crash window.

This is implemented via the `.crash()` method in the `TailSampler` module. Invoking `.crash()` clears the local buffer map. The tests (`testIngestionWorkerCrash_LosesInMemorySpans` / `test_ingestion_worker_crash_loses_in_memory_spans`) demonstrate this by ingesting a slow trace and calling `.crash()`, verifying that the spans are effectively lost and an empty list is evaluated instead.

## 4. What the Tests Pin Down

The test suites encode the behavioral contract of the design:

- **Keep on error:** a trace with any error span survives the window.
- **Keep on latency:** a trace over the duration threshold survives even with zero errors.
- **Drop on health:** a fast, clean trace is dropped at window close - sampling actually reduces volume.
- **Crash loses buffer:** the documented crash-window loss is observable and bounded.
- **Assembly handles fragments:** parentless spans become roots instead of vanishing.

## 5. Parity and Constraints

- **Java 11+ SE and Python 3.8+ stdlib only.** No frameworks, no package managers - the simulators are teaching artifacts, not production collectors.
- **Behavioral parity:** every scenario above has a mirrored test in both languages with the same inputs and expected outputs.
- **Determinism:** no wall-clock, randomness, or network in the decision paths; time sources are injected so tests are reproducible.

## Reading Order

1. `Span` / `models.py` - the data shape every other module shares.
2. `TailSampler` - the sampling window and keep/drop predicates.
3. `DAGAssembler` - parent-child linking and fragment handling.
4. The crash tests - the failure trace made executable.

## Beginner vs Staff

### Beginner
- Reads the sampler as a filter and misses that buffering by trace ID is the actual design constraint.
### Staff
- Reads the code as the design's claims made executable: whole-trace decisions, partition-aligned buffers, and a crash window that the tests prove is bounded.
