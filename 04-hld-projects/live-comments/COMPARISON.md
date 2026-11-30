# Live Comments System - System Comparison

| Concern | This System | Closest Existing System | Key Difference |
|---|---|---|---|
| Core shape | Domain-specific workflow | Generic service patterns | Domain invariants drive consistency choices |
| Read strategy | Cache + derived model | Cache-first HLD baseline | Stronger domain-specific filtering/ranking |
| Write strategy | Idempotent mutation + events | Standard CRUD + async | Higher correctness pressure on critical path |

## Decision Comparisons (from DESIGN)

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md); chosen options reproduce its trade-off table.

### Comment Ordering

| Option | Latency | Hot-spot behavior | Verdict |
|:-------|:--------|:------------------|:--------|
| Global total order | Higher - a single sequencer serializes the world | One hot sequencer per system | Rejected |
| Per stream-shard ordering (chosen) | Lower; cursors are `<partition>:<seq>` per shard | A marquee stream spreads across N shards | Chosen: revisit only if the product requires exact total order |

### Live Delivery Mechanism

| Option | Live latency | Cost | Verdict |
|:-------|:-------------|:-----|:--------|
| Polling only | Seconds-class; wastes requests | Cheap servers, expensive clients | Rejected as primary |
| WebSocket push + replay-gap repair (chosen) | p99 < 250ms regional fanout | Connection registry and edge tier to run | Chosen: revisit if socket costs exceed budget |

### Hot-Stream Fanout Policy

| Option | Client/edge load on a 20K comments/sec stream | Completeness | Verdict |
|:-------|:----------------------------------------------|:-------------|:--------|
| Always fan out every comment | Exceeds socket and client rendering limits | Complete but unusable | Rejected for marquee streams |
| Adaptive: all-comments or ranked sample (chosen) | Bounded by per-edge byte/comment caps; `replay_gap` markers keep cursors honest | Full log still durable for replay and creator tools | Chosen behind a per-stream feature flag |

### Storage Layout

| Option | Survives process/cache loss | Cost | Verdict |
|:-------|:----------------------------|:-----|:--------|
| Redis-only chat buffer | No - cache loss loses accepted comments | Lowest | Rejected alone |
| Durable append log (Scylla/Cassandra) + hot Redis replay buffer (chosen) | Yes; replay buffer is rebuildable from the log | Two stores to operate | Chosen: durability before fanout is the invariant |

### Moderation Timing

| Option | Fanout latency | Abuse blast radius | Verdict |
|:-------|:---------------|:-------------------|:--------|
| Fully manual review before send | Minutes | Minimal | Rejected: kills the live product |
| Fast synchronous precheck + async hold/redact (chosen) | Stays within write p95 < 100ms | Held comments excluded from fanout; `moderation_redact` removes rendered ones | Chosen: revisit if regulation requires stricter review |

## Reuse guidance

- Reuse message-queue and cache patterns from existing HLD concepts.
- Keep domain-specific invariants documented separately from infra choices.

## Beginner vs Staff

### Beginner
- Compares technologies by popularity.
### Staff
- Compares by which invariant each option protects - durability before fanout, bounded client load, per-shard ordering - and names the revisit trigger for each.
