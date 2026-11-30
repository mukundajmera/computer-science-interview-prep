# Job Scheduler — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table.

| System | Similarity | Key difference |
|---|---|---|
| Realtime Metrics Platform | stream + aggregation pattern | metrics-first schema and alert semantics |
| Notification Service | async delivery and retries | channel delivery vs data analytics focus |
| Workflow Orchestration | multi-step reliability concerns | orchestration depth vs data processing depth |

The sharpest contrast is with workflow orchestration: a scheduler fires jobs by time or simple dependency; an orchestrator manages long-running multi-step state machines with human approvals. The DESIGN keeps orchestration as an extension deliberately - the baseline answer is trigger correctness, not workflow depth.

## Trigger Mechanism (the DESIGN's core trade-off)

| Option | Ops simplicity | Fit at 10K ops/sec | Fit at 1M ops/sec | Verdict |
|:-------|:---------------|:-------------------|:-------------------|:--------|
| Poll PostgreSQL for due jobs | Simplest | Poor - polling locks up the query planner and degrades trigger latency as the table grows | Fails | Rejected |
| Redis Sorted Sets, partitioned (chosen) | Simple, battle-tested | Comfortable - atomic Lua pops, tens of bytes per job | Needs many shards | Chosen: balances durability (Postgres reload) and trigger speed |
| Hierarchical Timing Wheels | Complex in-memory structure | Overkill | Best | Deferred: the DESIGN's named revisit trigger is >1M jobs/sec |

## Dispatch Ownership

| Option | Duplicate risk | Recovery story | Verdict |
|:-------|:---------------|:---------------|:--------|
| Fire-and-forget dispatch | High - worker crash loses or duplicates runs | None | Rejected |
| Lease + fencing token (chosen) | Bounded - stale workers cannot commit after lease expiry | Lease expiry makes runs redispatchable | Chosen: correct failure is the product |
| Exactly-once claim | N/A - not honestly available | N/A | Rejected as a claim; at-least-once + idempotency is the contract |

## Retry Policy

| Option | Behavior under outage | Behavior on permanent failure | Verdict |
|:-------|:---------------------|:------------------------------|:--------|
| Immediate retry | Thundering herd on recovery | Hot loop against a dead dependency | Rejected |
| Fixed-interval retry | Synchronized retry waves | Constant background load | Rejected |
| Exponential backoff + jitter, capped, then DLQ (chosen) | Spread, decaying retries | Bounded, then operator-visible | Chosen per Deep Dive C |

## Where Jobs Wait to Trigger

| Option | Durability | Trigger latency | Verdict |
|:-------|:-----------|:----------------|:--------|
| All jobs in Redis | Lost on Redis failure without reload logic | Fast | Rejected alone |
| All jobs in PostgreSQL | Durable | Polling latency/contention | Rejected alone |
| Postgres durable + Redis near-trigger index (chosen) | Durable; Redis reloads from Postgres | Sub-second via sorted-set pops | Chosen: the hierarchical split |

## Migration and reuse
- Reuse queue + idempotency + DLQ patterns.
- Reuse alerting/monitoring controls for operations.
- Isolate control-plane and data-plane concerns early.

## Beginner vs Staff

### Beginner
- Compares technologies by familiarity.
### Staff
- Compares by the invariant each option protects: trigger latency, exactly-once honesty, recovery without loss, tenant fairness.
