# Streaming Token Aggregator

Bounded, thread-safe ring buffer between an LLM producer and HTTP/SSE consumers: drop-oldest backpressure, deadline-based waits, cancellation, and Server-Sent Events formatting.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: batched consumer draining (one lock acquisition pops up to `batch_size` chunks instead of one acquisition per chunk; ceil(N/B) acquisitions to drain N chunks, counted in `metrics()["read_batches"]`); v2 order, backpressure, timeout, cancellation and replay semantics unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md), [CODE-WALKTHROUGH.md](CODE-WALKTHROUGH.md).
