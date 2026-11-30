# Design Approach for Job Scheduler

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): PostgreSQL durable schedule store -> Redis Sorted Set trigger index -> Kafka dispatch -> leased workers, with etcd/ZooKeeper shard leadership, jittered backoff, and a DLQ.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 6 min | Job types (one-time/cron/DAG), correctness target, tenant model |
| Capacity estimation | 6 min | Jobs/min, retries, queue depth, worker concurrency |
| API + state model | 10 min | Submit/pause/resume/cancel and run-state transitions |
| Architecture | 13 min | Scheduler, dispatcher, worker pools, lease/recovery path |
| Deep dives | 7 min | Duplicate prevention, fairness, dead-letter policy |
| Wrap-up | 3 min | Evolution to multi-region orchestration |

## Suggested execution order
1. Lock execution semantics and retry boundaries.
2. Define job/run entities and transition guards.
3. Design dispatch + worker ownership using leases.
4. Add fairness and backpressure controls.
5. Close with recovery and observability plan.

## Framing: Say the Semantics First

Open with the sentence the whole design hangs on: "The scheduler guarantees at-least-once dispatch with idempotent run keys - exactly-once side effects are the handler's responsibility." Every subsequent decision (leases, fencing tokens, idempotency keys, DLQ) is a consequence of that contract. Candidates who skip it design a system that promises what distributed systems cannot deliver.

Set the scenario targets the DESIGN assumes: 100M scheduled jobs/day, ~1,157/sec average, 10K/sec peak with an ~8.6x burst factor driven by due-time concentration (cron `0 * * * *`), and a sub-second trigger-delay SLA.

## Estimation: Attempts, Not Just Jobs

- 5% of jobs retrying once means ~105M dispatch attempts/day - retries consume capacity without producing new successes. Size dispatch for attempts.
- Payloads (~1 KB + metadata) make bandwidth trivial (~1.82 MB/s average, ~15 MB/s peak); the constraint is trigger latency and coordination correctness, not throughput.
- The burst is temporal, not random: common cron boundaries concentrate demand, so peak factor comes from the schedule distribution.

## API + State Model: Transitions Before Boxes

Define the run lifecycle - scheduled, dispatched, leased, succeeded, failed(retryable), dead-lettered - and which transitions are guarded by what. Pause/resume/cancel/rerun are state-machine operations on durable rows, not signals to workers. Rerun history must be preserved, so runs are immutable records keyed by idempotent run keys.

## Architecture: The Two-Store Trigger Design

1. **PostgreSQL is the store of record** for job definitions and run state (`SKIP LOCKED` for claiming due work).
2. **Redis Sorted Sets are the trigger index**: a master moves jobs from Postgres into Redis minutes before their trigger time; background threads atomically pop due jobs (Lua) and push them into the Kafka dispatch queue. Redis loss is recoverable by reloading from Postgres - memory footprint is tens of bytes per job.
3. **Workers own runs via bounded leases with fencing tokens** (30s in the worked trace); expiry makes the run redispatchable, and the fencing token prevents the stale worker from committing.
4. **Failures follow jittered exponential backoff to a cap, then the DLQ** - separate table, separate inspection API, operator resume path.

## Deep Dives to Prepare

- **Why Redis Sorted Sets over timing wheels:** at 10K ops/sec, operational simplicity and atomic Lua pops win; the DESIGN names >1M ops/sec as the timing-wheel revisit trigger.
- **Fairness:** Kafka dispatch sharded by tenant with partition-level rate limits; noisy-neighbor containment at common boundaries.
- **Recovery stories:** Redis node loss (reload from Postgres), worker loss (lease expiry + fencing), scheduler loss (etcd/ZooKeeper shard leadership).

## Wrap-Up

Restate the contract (at-least-once + idempotency), the two-store split (durability vs trigger speed), and the first 10x move (timing wheels past 1M ops/sec; history to S3/Iceberg after 7 days).

## Beginner vs Staff

### Beginner
- Draws a cron daemon and a worker pool.
### Staff
- Draws the ownership protocol first - who may execute a run, for how long, and what proves it - then hangs the stores and queues off that protocol.
