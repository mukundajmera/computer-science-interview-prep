# Live Comments - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies ingestion, fanout, replay, reconnect state, invalid mutations, and idempotency scope |
| Service boundaries | 25% | Separates `CommentIngressService`, `CommentFanoutService`, `CommentReplayStore`, and `LiveSessionRegistry` |
| Delivery correctness | 25% | Preserves deterministic comment ordering, replay snapshots, and safe reconnect behavior |
| Latency and storage tradeoffs | 20% | Explains O(1)/O(log n) writes, indexed lookup, bounded replay windows, and fanout cost |
| Extensibility and communication | 15% | Walks v1 to v3 from in-memory comments to repository boundaries, thread safety, and replay-safe mutations |

### What each level looks like

**Requirements clarity.** Weak: assumes a database and sockets. Solid: asks about replay and reconnect. Strong: also asks what a rejected or retried comment should do.

**Service boundaries.** Weak: one class owns everything. Solid: separate fanout and session tracking. Strong: ingress calls injected fanout, registry, replay and moderation interfaces, so fakes can replace transport.

**Delivery correctness.** Weak: no order guarantee. Solid: a sequence number. Strong: a cursor, a gap marker on overflow, and a clear statement of what happens when fanout and storing disagree.

**Latency and storage trade-offs.** Weak: unbounded history. Solid: a ring buffer. Strong: sizes the ring from rate times outage length and notes the memory cost per stream.

**Extensibility and communication.** Weak: cannot describe v3. Strong: explains idempotency keys, region-aware stores and why a rejected comment should not burn its key.

### Worked scoring example

A candidate who builds a clean ring buffer with a gap marker but never mentions duplicates might score 3 out of 5 on delivery correctness (illustrative). Adding the idempotency key and its ordering with moderation moves it to 5.

## Performance bands
- `1/5`: appends comments to a list and pushes them without replay or session state.
- `3/5`: supports ingest, fanout, and recent reads but has weak reconnect or duplicate handling.
- `5/5`: clean live-session design with deterministic replay, bounded reads, idempotent ingest, and explicit fanout tradeoffs.

- `4/5`: everything in `3/5`, plus a bounded replay ring with a cursor and a gap marker, and moderation before fanout.
- Ask a candidate who claims Redis or Cassandra behavior to show it in the code. `DESIGN.md` describes that infrastructure, while the Python and Java code in this unit keeps comments in an in-memory ring buffer.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
