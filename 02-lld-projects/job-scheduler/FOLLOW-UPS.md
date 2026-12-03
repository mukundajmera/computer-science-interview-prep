# Job Scheduler - Follow-Ups

## Follow-up questions
1. How would you introduce DAG dependencies without rewriting the run-state model?
2. How should queue admission behave when worker capacity is saturated?
3. How would you enforce tenant-level fairness with bounded workers?
4. How would you add exactly-once side-effect boundaries when handlers call external systems?
5. How would you recover leases or checkpoints after a process crash?

### Strong-answer outlines

1. **Saturated queue.** Name the choice: block the producer, reject, or time out. The v1 `JobExecutor.submit` rejects with `IllegalStateException("Queue is full")` once the queue holds `capacity` items, and the v3 `BoundedTaskQueue.offer` waits up to a timeout and returns false. Trade-off: rejecting is simple for the caller to see, blocking hides overload.
2. **Retry when the queue is full.** In v1 a failed job is re-submitted, and if the queue is full the exception is swallowed (`JobExecutor.java`, comment "drop retry for basic version"). The job keeps the `RETRYING` status and is never run again. A strong answer says so and proposes a separate retry buffer or a move to a failed state.
3. **Duplicate execution after a crash.** The jobs are in memory, so a crash loses them. With a store, claim a job with a lease and make the handler idempotent. Trade-off: a short lease risks double runs, a long lease delays recovery.
4. **DAG retries.** A child is released only when every parent reaches `SUCCEEDED`. A parent that ends `FAILED` leaves the child in `CREATED`, so say how an operator cancels it.
5. **Health metrics.** Queue depth, running count, retry count and age of the oldest due job. A growing oldest-due age shows workers falling behind.

### Worked retry example (illustrative)

With `max_retries = 2`, an initial backoff of 100 ms and multiplier 2, a job that always fails runs three times: the first run, then retries after 100 ms and 200 ms. The third failure ends in `FAILED`.

## Variants and extensions
1. Priority + deadline scheduling mix.
2. Workflow-level retries vs task-level retries.
3. Per-tenant quota pools and admission control.
4. Pluggable persistence for run checkpoints and dead-letter records.

## Interviewer probes to prepare
- "What is your backpressure strategy when workers saturate?"
- "How do you prevent duplicate execution after crash recovery?"
- "What metrics prove scheduler health?"

- "Why does `cancelJob` refuse a running job?" Stopping a handler midway needs cooperation from the handler, so the v1 code only cancels work that has not started.
- "What happens to a cron job that fails for good?" In the v1 Java executor a recurring job is scheduled again after both `SUCCEEDED` and `FAILED`, so one bad run does not stop the series.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
