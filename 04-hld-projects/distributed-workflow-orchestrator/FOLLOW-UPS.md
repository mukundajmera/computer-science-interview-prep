# Distributed Workflow Orchestrator - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: terabytes of event history per day - ~6.48 TB/day - partitioned by namespace and workflow.)

## Mid level

1. **Why event sourcing instead of checkpointing worker memory?**
   - **Expected direction:** Serializing a live process heap is fragile (language-specific, version-fragile, huge). Appending every decision (`ActivityTaskScheduled`, `TimerStarted`, ...) to an immutable history lets ANY worker rebuild the exact workflow state by replaying the history through the deterministic workflow code. Durability comes from the log, not from the process.
   - **Probe:** "What must the workflow code guarantee for replay to work?" (Determinism: same history, same decisions. Randomness, clocks, and network calls must go through orchestrator-recorded APIs.)

2. **If a workflow calls `sleep(30 days)`, does the worker block a thread for 30 days?**
   - **Expected direction:** No. The worker intercepts the `sleep` call, sends a `StartTimer` command to the orchestrator, and then *suspends the workflow execution* (the thread exits). The orchestrator persists the timer. 30 days later, the orchestrator fires the timer and dispatches a new workflow task. A worker (possibly a different one) picks it up, replays the history to rebuild the state, sees the timer has fired, and continues execution.

3. **How are durable timers implemented?**
   - **Expected direction:** Timers are written to a database table, partitioned by expiration time. A background component (the "Timer queue processor") continuously polls or scans this table for expired timestamps. When a timer expires, it translates that row into a `TimerFired` event and pushes it to the corresponding workflow task queue to wake up the workflow.

## Senior level

1. **How do you prevent a "split-brain" where two workers are executing the same activity?**
   - **Expected direction:** The orchestrator acts as the single source of truth. When an activity task is dispatched, the orchestrator records a lease timeout in the database. Even if worker A hangs and worker B picks up a retried task, the orchestrator will only accept a `CompleteActivity` API call that includes the currently valid `task_token`. If worker A eventually wakes up and tries to complete the task, the orchestrator rejects it. Note the boundary: this prevents the ORCHESTRATOR from double-recording; a side effect in the outside world (e.g., charging a card) still needs its own idempotency key.

2. **What happens if a workflow history grows to millions of events?**
   - **Expected direction:** Event histories cannot grow infinitely because the cost to transfer and replay them becomes prohibitive. We enforce a maximum event limit (e.g., 50k). To handle genuinely infinite workflows (like a cron job), the system must support a `Continue-As-New` primitive. The workflow yields its current logical state and the system spawns a fresh execution (with a new `run_id` and an empty history) starting from that state.

3. **Walk me through the exact database transactions when an activity worker completes a task.**
   - **Expected direction:** One atomic transaction: validate the `task_token` against the live lease, append `ActivityTaskCompleted` to the history, delete the task row from `task_queues`, and - driven by what the workflow decides next - insert the next task row. Event and dispatch must commit together: an event without a task strands the workflow; a task without an event breaks replay.

4. **What if the orchestrator crashes right after receiving a completion payload from a worker, but before enqueuing the next task?**
   - **Expected direction:** The atomic transaction above is exactly the answer: either the whole transition committed (event + next task) or none of it did. On recovery, the worker's completion is either already reflected in history (and the workflow proceeds) or the worker retries completion with the same token and the transition executes once. No partial state exists to reconcile.

## Staff level

1. **Multi-Region Failover: how do you handle a total region failure?**
   - **Expected direction:** Requires async replication of the database and mechanisms to failover workflow executions to a secondary region, resolving split-brain using a global transaction coordinator. The hard part is not data replication but ownership: exactly one region may act as the History Service authority for a given namespace at a time, and failover is a lease/fencing problem before it is a data problem.

2. **Signal and Query: how can an external system interact with a running workflow?**
   - **Expected direction:** Introduce `Signal` APIs to inject asynchronous events into a workflow's history, and `Query` APIs to synchronously ask a worker for the workflow's current in-memory state. Signals are just more history events (so replay stays deterministic); queries must be read-only and must never mutate state, or replay diverges.

3. **The History Service is the consistency bottleneck. How do you scale it?**
   - **Expected direction:** Shard by `(namespace_id, workflow_id)` so each execution's state machine is serialized on one partition; strong consistency is needed PER EXECUTION, not globally. Matching scales separately by task queue. The remaining hot spot is a single hot workflow - bounded by per-execution throughput, which is why Continue-As-New and batching child workflows matter.

4. **At ~6.48 TB/day of history, what is the retention story?**
   - **Expected direction:** Partition by `(namespace_id, workflow_id)` in a horizontally scalable store (CockroachDB or Cassandra-class); closed-execution history is immutable, so it tiers to cheaper storage on age. History size per execution is capped (50k events); the aggregate volume is a storage-cost problem, not a correctness problem.

## Variants and extensions

-   **Multi-Region Failover:** How do you handle a total AWS region failure? (Requires async replication of the database and mechanisms to failover workflow executions to a secondary region, resolving split-brain using a global transaction coordinator).
-   **Signal and Query:** How can an external system interact with a running workflow? (Introduce `Signal` APIs to inject asynchronous events into a workflow's history, and `Query` APIs to synchronously ask a worker for the workflow's current in-memory state).

## Interviewer probes to prepare

-   "Walk me through the exact database transactions required when an activity worker successfully completes a task."
-   "What if the orchestrator crashes right after receiving a completion payload from a worker, but before enqueuing the next task?"

## The Determinism Contract

Every answer above leans on one rule: replay must be deterministic. Workflow code may not call clocks, randomness, or the network directly - each must be an orchestrator-recorded API whose result is written into history. A candidate who volunteers this contract (and what breaks without it: replay divergence, phantom side effects) is demonstrating the mental model, not memorizing components.

## Beginner vs Staff

### Beginner
- Describes a cron system with retries.
### Staff
- Describes a replicated deterministic state machine whose workers are replaceable, and can transact event + dispatch atomically from memory.
