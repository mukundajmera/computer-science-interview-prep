# Interview Questions: Long-Running Tasks

## Basic

### 1. Why move heavy work out of request/response?
**A:** To keep user-facing latency low and avoid request timeout failures.

### 2. What is the minimal async job architecture?
**A:** API enqueue + durable queue + worker pool + job status store.

### 3. Why return a job ID?
**A:** It gives clients a stable handle to poll or subscribe for completion state.

### 4. What does at-least-once processing imply?
**A:** Duplicate execution can happen, so handlers must be idempotent.

## Intermediate

### 5. How do you handle repeated failures?
**A:** Exponential backoff retries with cap, then route to DLQ for investigation.

### 6. How do you prevent duplicate submissions?
**A:** Idempotency keys on submit + lookup of existing job before enqueue.

### 7. What is backpressure in this context?
**A:** Controlled admission when queue depth/lag exceeds thresholds; reject/defer low-priority work.

### 8. Why split workloads into separate queues?
**A:** To avoid long jobs blocking short jobs and to tune resources by job class.

## Advanced

### 9. How do you avoid DB-write/queue-publish inconsistency?
**A:** Use transactional outbox + CDC or equivalent durable publication pattern.

### 10. What metrics define system health?
**A:** Queue depth, oldest message age, success/failure rate, retries, DLQ inflow, processing latency.

### 11. When should you adopt orchestration?
**A:** When workflows have branching, compensations, or strict step-level observability/retry control.

### 12. How does the transactional outbox close the dual-write race?
**A:** The API writes the job row and an outbox row in one database transaction, so "job exists" and "job will be published" commit or fail together. A relay then reads the outbox and publishes to the queue, retrying until the broker acknowledges. A crash after commit but before publish is safe because the relay replays the pending row; that makes delivery at-least-once, which is exactly why the worker side must be idempotent. Without the outbox, the order "write DB, then publish" loses jobs on the crash in between, and "publish, then write" creates phantom jobs.

### 13. What does backpressure look like with real numbers?
**A:** Suppose the queue holds a 50,000-job backlog, workers drain 100 jobs per second, and producers add 150. The backlog then grows 50 jobs per second. Lag is backlog divided by drain rate: 50,000 / 100 = 500 seconds now, and it grows at net-growth over drain, 50 / 100 = 0.5 seconds per second. Reaching 20 minutes of lag means a 120,000-job backlog, which takes (120,000 - 50,000) / 50 = 1,400 seconds, about 23 more minutes. The correct response is admission control before the queue, not a bigger queue: defer or reject low-priority classes and keep the accept path inside its latency target.

### 14. Strong trade-off statement?
**A:** "I accept eventual completion for heavy tasks to protect API latency, and compensate with durable job state, retries, and explicit failure paths."
