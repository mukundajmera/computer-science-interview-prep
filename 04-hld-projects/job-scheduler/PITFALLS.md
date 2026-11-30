# Job Scheduler — Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the architecture in [DESIGN.md](./DESIGN.md): PostgreSQL as the durable schedule store, Redis Sorted Sets as the high-speed trigger index (jobs loaded minutes before trigger), Kafka dispatch, worker leases with fencing tokens, jittered exponential backoff, and a DLQ.

1. Treating cron dispatch and dependency orchestration as the same scheduling model.
   *Signal: dependency-triggered jobs get bolted onto the cron path; a parent rerun silently fails to re-trigger children, or triggers them twice.*
   *Fix: separate the models explicitly - time-based triggers live in the delay queue; dependency triggers fire on parent completion events. The DESIGN scopes full workflow orchestration out for exactly this reason.*

2. No lease/heartbeat ownership, which causes duplicate execution during worker failures.
   *Signal: after a worker stalls (GC pause, network partition) the same run executes twice; side effects double-apply.*
   *Fix: bounded leases (the DESIGN's worked trace uses 30s) with fencing tokens; a worker whose lease expired cannot commit, and the run is redispatched safely.*

3. Unlimited retries without capped backoff or dead-letter routing.
   *Signal: a permanently failing job retries forever, consuming dispatch capacity; when an outage ends, every pending job retries in the same millisecond and knocks the downstream over again.*
   *Fix: exponential backoff with jitter up to a max attempt cap (e.g., 10 attempts over 2 days), then the DLQ table with an operator resume path.*

4. Storing mutable run state only in memory, preventing safe recovery after restart.
   *Signal: a scheduler node crash loses which jobs were dispatched but not finished; recovery guesses, and guesses duplicate or drop runs.*
   *Fix: PostgreSQL owns durable run state (claimed via `SKIP LOCKED`); Redis holds only `job_id` + trigger time as a reloadable trigger index. A Redis node loss is rebuilt from the database.*

5. Ignoring clock skew/timezone handling for user-defined schedules.
   *Signal: DST transitions fire a nightly job twice (or never); users in different timezones see schedules drift.*
   *Fix: store schedules with explicit timezone and DST policy; compute next trigger times in UTC; state the missed-run policy (skip, run once, catch up) as part of the job definition.*

6. Missing per-tenant quotas, allowing noisy tenants to starve queues.
   *Signal: one tenant's burst consumes all dispatch throughput at a common boundary (top of the hour), and other tenants miss the trigger-delay SLA.*
   *Fix: shard dispatch by tenant (the DESIGN shards Kafka by tenant ID) with partition-level rate limits and tenant fairness diagnostics.*

7. Polling PostgreSQL for due jobs as the trigger mechanism.
   *Signal: the trigger-delay SLA (sub-second in the DESIGN's scenario) degrades as the schedule table grows; the DB's query planner is locked up by constant polling.*
   *Fix: the hierarchical split - Postgres holds the durable long-term schedule; a master shifts jobs into Redis Sorted Sets minutes before trigger; Lua-scripted atomic pops feed dispatch. Redis is a trigger index, not the store of record.*

8. Claiming exactly-once execution.
   *Signal: the design promises handlers run "exactly once"; the first network-flap retry proves otherwise in production.*
   *Fix: say it the DESIGN's way - at-least-once dispatch with idempotent run keys; handlers must be idempotent. Exactly-once side effects are the handler's contract, not the scheduler's guarantee.*

9. Treating peak load as average load.
   *Signal: capacity is sized for ~1,157 jobs/sec average; the top-of-the-hour cron burst (~8.6x in the scenario) blows through the trigger SLA.*
   *Fix: size for the due-time distribution, not the daily average - the DESIGN's peak factor exists because cron syntax concentrates demand on common boundaries.*

10. No separation between active queue and failure forensics.
    *Signal: investigating failures means scanning the live queue tables; debugging interferes with dispatch performance.*
    *Fix: the DLQ is a separate table with its own inspection API; run history (30 days hot per the problem targets, then cold archive) is queryable without touching the dispatch path.*

## How to avoid them
- Define execution invariants first: who owns a run, when ownership expires, and when retry is allowed.
- Separate scheduler state from execution logs so replay and audit are possible.
- Use deterministic retry policies and idempotent job handlers.

## Beginner vs Staff

### Beginner
- Designs cron-as-a-service: a loop that wakes up and runs things.
### Staff
- Designs the ownership and recovery protocols - leases, fencing, backoff, DLQ - because dispatch is easy and correct failure is the product.
