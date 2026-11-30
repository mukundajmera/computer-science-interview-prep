# Token Streaming Server

Async Server-Sent Events pipeline between an LLM provider and HTTP clients: heartbeat pings, bounded buffering with pause/resume backpressure, budget aborts, cancellation propagation, and chunking policy.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: batched consumer draining with SSE event coalescing (one wakeup drains up to `drain_batch_size` queued tokens and emits one `data:` event per batch instead of one wakeup and one event per token; wakeups and SSE writes counted in `BatchedStreamMetrics`); v2 heartbeat, backpressure, abort and cancellation semantics unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
