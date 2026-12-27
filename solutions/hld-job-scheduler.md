# Job Scheduler — HLD

## The problem in one minute
A distributed job scheduler lets services defer one-time tasks, run recurring cron schedules, and trigger simple dependency-based jobs reliably at scale. At 30M to 100M scheduled runs per day—with 3x to 8.6x burst spikes at top-of-hour boundaries like `0 * * * *` and roughly 1B run-history rows over 30 days—a single database polling loop breaks down. The scheduler must guarantee durable persistence, bounded trigger delay, and duplicate-safe dispatch without pretending it can make arbitrary customer handlers exactly-once.

## Requirements to confirm
- **Functional:** Create, pause, resume, cancel, and query run history for one-time, recurring (cron), and dependency-triggered jobs; support retries with bounded jittered backoff and dead-letter queues (DLQ).
- **Non-functional:** 99.99% API and dispatch availability; p99 trigger accuracy delay under 1 second; peak dispatch throughput up to 10,000 jobs/sec; 100% durability for accepted jobs; at-least-once dispatch with idempotent run keys.

## Core design
Clients manage schedules via REST endpoints (`POST /api/v1/jobs`, `pause`, `resume`, `cancel`, and `GET /api/v1/jobs/{job_id}/runs`), which persist `job_definition` records indexed by `next_fire_at` and `tenant_id`. Sharded scheduler nodes or distributed delay queues claim due runs when `next_fire_at` arrives, creating `job_run` entries with unique idempotent run keys and pushing tasks onto a dispatch queue.

Worker pools consume from the dispatch queue and invoke customer handlers (via webhooks or queues), passing the run key so downstream handlers can deduplicate retries. Every state transition (`PENDING`, `QUEUED`, `RUNNING`, `COMPLETED`, `RETRYING`, `FAILED`, `CANCELLED`) is recorded in an append-only `job_run_event` log for recovery and audit, while `job_run` maintains a materialized latest state for fast history queries. Transient failures schedule retries with jittered backoff; exhausted jobs move to `dead_letter` for operator inspection.

## Key trade-offs
- **At-least-once dispatch + idempotent run keys vs. distributed exactly-once:** Guaranteeing exactly-once side effects across arbitrary external handlers is impractical; at-least-once delivery with unique run keys is simpler and reliable.
- **Append-only `job_run_event` + materialized `job_run` vs. in-place row updates:** Dual-writing or projecting from an event log supports clean recovery and auditing across 1B monthly rows while keeping reads fast.
- **Sharded due-time queues/timing wheels vs. a single DB poller:** Partitioned due-time scanning scales horizontally to meet the < 1s p99 trigger SLA during cron bursts.

## Failure modes and follow-ups
- **Zombie workers after lost acknowledgements:** Workers hold time-bounded leases with heartbeats and fencing tokens; if a lease expires, another worker claims the run and stale completions are rejected by fencing/run-key checks.
- **Top-of-hour burst and noisy-neighbor tenants:** Use weighted per-tenant dispatch queues and rate limits so one tenant's cron storm does not starve others.
- **Timezone and DST transitions:** Store schedules with explicit IANA timezones and define a clear policy for skipped or repeated local hours during daylight-saving changes.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/job-scheduler/STRONG-ANSWER.md).
