# LLD Solution: Job Scheduler

**Time Target:** 45 minutes

## The problem in one minute
Design a deterministic, in-memory job scheduler in Java and Python that schedules one-time or recurring jobs, enforces DAG parent-child dependencies, applies retry policies on failure, and executes tasks safely across a bounded worker pool. The key challenges are deterministic testability, cycle-safe DAG execution, and exactly-once dispatch under concurrent pollers.

## Requirements to confirm
- **Functional:** Submit jobs with handler references and triggers, enforce DAG dependencies (`CREATED` -> `SCHEDULED` -> `RUNNING` -> `SUCCEEDED` / `FAILED` / `CANCELLED`), apply per-job `RetryPolicy` backoff, and support cancellation and graceful shutdown.
- **Non-functional:** Deterministic execution via an injected `Clock`, bounded concurrency in `v3-optimized`, explicit queue saturation backpressure, and exactly-once `SCHEDULED` to `RUNNING` transitions.
- **Constraints:** In-memory, standard-library-only implementation with no external message broker.

## Core design
- **`Job` and `JobStore`:** `Job` holds scheduling metadata, dependencies, `RetryPolicy`, and lifecycle state; `JobStore` persists status transitions.
- **`JobExecutor`:** Runs a bounded thread pool (`maxWorkers`) polling a `PriorityBlockingQueue<Job>` (Java) or synchronized priority queue (Python).
- **`Clock` and `RetryPolicy`:** An injected `Clock` decouples due-time checks from wall-clock time; `RetryPolicy` governs retry delays and permanent failure.

At submission time, a depth-first search checks for cycles and rejects invalid DAGs immediately. Jobs initialize in `CREATED`, transition to `SCHEDULED` only when all parent dependencies are `SUCCEEDED`, and enter the priority queue. Workers in `pollLoop` atomically pull from the queue, verify `status == SCHEDULED`, transition to `RUNNING`, persist via `jobStore.saveJob`, and execute.

## Key trade-offs
- **Bounded queue rejection vs. unbounded queueing:** Rejecting new submissions with `IllegalStateException` or `RuntimeError` when the executor queue hits capacity enforces explicit backpressure instead of risking out-of-memory failures.
- **Injected `Clock` vs. system wall clock:** Passing a `Clock` adds a constructor dependency but makes due-time sorting, retries, and DAG workflows 100% deterministic in tests.
- **Submission-time DFS vs. runtime cycle detection:** Checking cycles with DFS on submit catches topological errors upfront instead of leaving orphaned jobs stuck in `CREATED`.

## Failure modes and follow-ups
- **Permanent parent failure in a DAG:** When a parent exhausts its `RetryPolicy`, dependents remain trapped in `CREATED` to prevent partial execution; interviewers may ask about cascading cancellation or dead-letter queues.
- **Concurrent poller races:** Atomic pulls from the synchronized priority queue paired with the `SCHEDULED` -> `RUNNING` state guard guarantee two workers never run the same job twice.
- **Graceful shutdown:** Flipping `isRunning` to false and interrupting idle pollers stops new work while letting running tasks complete cleanly.

## Go deeper
[Job Scheduler - Strong Answer](../02-lld-projects/job-scheduler/STRONG-ANSWER.md)
