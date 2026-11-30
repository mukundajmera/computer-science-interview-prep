# Job Scheduler — Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the 35-point bands below. Calibrated to [DESIGN.md](./DESIGN.md).

| Dimension | Weight | Strong signal |
|---|---|---|
| Requirement framing | 10% | Separates one-off, cron, and dependency-driven jobs; defines exactly-once vs at-least-once goal |
| Capacity + sizing | 15% | Converts jobs/min, fan-out, retry rate into queue and worker sizing |
| API/workflow design | 10% | Clean submit/cancel/pause/resume semantics with idempotency keys |
| Data model | 15% | Clear run history model, lease metadata, and retry/backoff state |
| Execution architecture | 20% | Distinguishes scheduler, dispatcher, worker pools, and dead-letter handling |
| Failure + recovery depth | 20% | Covers worker crash, lease expiry, duplicate execution, and replay safety |
| Communication quality | 10% | Trade-offs are explicit with clear fallback/degraded modes |

## What Weak vs Strong Looks Like

1. **Requirement framing (10%)**
   - Weak: "run jobs on a schedule."
   - Strong: separates one-time, recurring (timezone/DST-aware), and dependency-triggered jobs; states the execution contract (at-least-once dispatch + idempotent run keys) before drawing anything.

2. **Capacity + sizing (15%)**
   - Weak: average-rate arithmetic only.
   - Strong: sizes for attempts (retries add ~5% in the DESIGN's scenario), for the due-time burst (~8.6x at common cron boundaries), and against the sub-second trigger-delay SLA rather than daily totals.

3. **API/workflow design (10%)**
   - Weak: submit and cancel; pause/resume/rerun unconsidered.
   - Strong: full lifecycle operations as state-machine transitions on durable rows; idempotency keys on every mutating call; rerun preserves history instead of overwriting it.

4. **Data model (15%)**
   - Weak: one jobs table with a status column.
   - Strong: job definitions, immutable run records, lease metadata with fencing tokens, retry/backoff state, and a separate DLQ table with its own access path.

5. **Execution architecture (20%)**
   - Weak: a cron loop and a worker pool.
   - Strong: the two-store split (Postgres durable schedule, Redis Sorted Set near-trigger index reloadable from Postgres), Kafka dispatch sharded by tenant, leased workers, shard leadership via etcd/ZooKeeper.

6. **Failure + recovery depth (20%)**
   - Weak: "retries and monitoring."
   - Strong: walks the named failures - worker stall (lease expiry + fencing blocks the stale commit), Redis loss (reload from Postgres), scheduler loss (leadership transfer), downstream outage (jittered backoff, then DLQ with operator resume).

7. **Communication quality (10%)**
   - Weak: tool recital.
   - Strong: states what is NOT guaranteed (exactly-once side effects) as clearly as what is, and prices each trade-off (Redis simplicity vs timing-wheel scale).

## Score bands (0-35)
- **30-35:** Strong hire; design handles correctness and operability.
- **22-29:** Hire; minor gaps in scaling or failure detail.
- **15-21:** Lean no-hire; architecture is plausible but brittle.
- **<15:** No-hire; core scheduling invariants are unclear.

## Common Red Flags

- Exactly-once execution promised as a scheduler guarantee.
- No lease or fencing - duplicate execution "handled by the database."
- PostgreSQL polled for due jobs as the trigger engine at 10K ops/sec.
- Retry policy with no cap, no jitter, and no dead-letter destination.

## Related content
- [Workflow Orchestration Concept](../../03-hld-concepts/workflow-orchestration/THEORY.md)
- [Message Queues](../../03-hld-concepts/message-queues/THEORY.md)
- [LLD Job Scheduler](../../02-lld-projects/job-scheduler/)

## Beginner vs Staff

### Beginner
- Scores 2 on framing and API, loses failure depth.
### Staff
- Scores 2 throughout and volunteers the burst math, tenant fairness, and the >1M ops/sec timing-wheel evolution without prompting.
