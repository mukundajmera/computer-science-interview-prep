# Distributed Workflow Orchestrator - Strong Answer

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Control/data plane split | 0-7 min | Orchestrator services vs user workers; long-poll contract |
| State storage | 7-15 min | Event sourcing, replay, determinism contract |
| Dispatch | 15-23 min | History Service + Matching Service; atomic event + task transaction |
| Failure modes | 23-32 min | Leases, heartbeats, task tokens, orchestrator crash mid-transition |
| Scale + history bounds | 32-40 min | Partitioning, 50k event cap, Continue-As-New, retention |
| Extensions + wrap | 40-45 min | Signals/queries, multi-region failover, numbers recap |

## 1. Structure the Approach

A strong candidate will immediately clarify that the system consists of a "Control Plane" (the orchestrator) and a "Data Plane" (the user's worker processes).

> **Say:** "To build a distributed workflow orchestrator, I want to strictly separate the orchestration state machine from the actual code execution. The orchestrator will be a set of highly available services managing state in a database, while the user's workflow and activity code will run on external worker nodes that long-poll the orchestrator for tasks."

## 2. Define the State Storage Strategy

The core technical decision is how to durably pause and resume code.

> **Say:** "Instead of trying to checkpoint the entire memory heap of the worker process, which is fragile, I'll use Event Sourcing. Every time the workflow schedules an activity or starts a timer, the orchestrator appends that event to a history table. When a worker picks up a task after a crash, it receives this history, replays it through the deterministic workflow code to rebuild the state, and then continues."

## 3. Detail the Dispatch Mechanism

Explain how tasks move from the orchestrator to the workers.

> **Say:** "For dispatching, I'll use a Matching Service backed by a `task_queues` database table. Workers will long-poll this service. When a workflow generates a command like `ScheduleActivity`, the History Service will transactionally write the `ActivityScheduled` event to the history table AND write a task row into the `task_queues` table. This prevents split-brain where an event is recorded but the task is never dispatched."

## 4. Address Failure Modes and Edge Cases

Demonstrate operational awareness by handling worker crashes.

> **Say:** "To handle worker failures, I will implement task leases. When the Matching Service hands a task to a worker, it records a timeout. For long-running activities, the worker must send periodic heartbeats to renew the lease. If the lease expires—meaning the worker crashed or disconnected—the Matching Service simply re-enqueues the task for another worker to pick up."

## 5. Address Scale and Storage

Connect the design back to the provided constraints (e.g., 6.48 TB/day).

> **Say:** "Because we are generating terabytes of event history daily, we need a horizontally scalable database like CockroachDB or Cassandra, partitioned by `namespace_id` and `workflow_id`. Additionally, event histories cannot grow infinitely because the replay cost becomes too high. I'll enforce a maximum history limit and provide a `Continue-As-New` primitive, allowing a workflow to yield its current state and start fresh with an empty history."

## 6. The One Transaction That Matters

> **Say:** "If I had to reduce the whole design to one guarantee, it is this: the history event and the next task dispatch commit in ONE atomic transaction. Every recovery story - worker crash, orchestrator crash, retry storm - reduces to 'the transition either happened completely or not at all.'"

## Numbers to Have on Call

- ~6.48 TB/day of event history at scale; partition by `(namespace_id, workflow_id)`.
- Max history length ~50k events before replay cost forces `Continue-As-New`.
- `task_queues` keyed `(namespace_id, queue_name, scheduled_time, task_id)`; leases + heartbeats guard dispatch.
- Store: strongly consistent distributed SQL (CockroachDB/Spanner) or Cassandra with LWT - per-execution serialization is the requirement, not global ordering.
- Workers long-poll `poll-workflow-task` / `poll-activity-task`; activities heartbeat to renew leases.

## What a Weak Answer Sounds Like

"Workers poll a queue, retry on failure, and we store state in Redis." No history, no determinism, no fencing - every crash becomes an ops incident and every retry risks a duplicate side effect. The sections above exist to make each of those failures impossible by construction.

## Beginner vs Staff

### Beginner
- Recites Temporal features.
### Staff
- Derives them: replay needs determinism, dispatch needs the atomic event+task transaction, leases need fencing tokens, and unbounded histories need Continue-As-New - each mechanism answers a named failure.
- Draws the control-plane/data-plane line unprompted and keeps user code strictly outside the orchestrator's trust boundary.

