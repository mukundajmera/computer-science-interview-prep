# In-Memory Message Queue - Common Pitfalls

## Pitfalls
- **Shared Unpartitioned Queue Bottleneck**: Using a single global lock for the whole queue severely limits throughput.
  - *Mitigation*: Use per-partition locks.
  - *Validation*: producers appending to different partitions show no contention; only same-partition appends serialize.
- **Blocking All Consumers on a Single Slow Consumer**: If consumers share a single thread or pool without isolation.
  - *Mitigation*: Consumers should poll independently.
  - *Validation*: stall one consumer; the others keep draining their assigned partitions at full rate.
- **Circular Dependency Deadlocks**: If the subscriber DAG has cycles.
  - *Mitigation*: Validate the DAG for cycles using topological sort on creation.
  - *Validation*: registering A-before-B then B-before-A is rejected at registration, never discovered at dispatch.
- **Missing DLQ for Poison Pills**: A bad message causes infinite retries, halting the partition.
  - *Mitigation*: Implement a max-retry limit and a DLQ.
  - *Validation*: a message that always fails moves to the DLQ after the retry budget, and the partition's offset advances past it.

## 5. Committing Offsets Before Processing
- **Signal**: messages vanish when a consumer crashes after commit but before handling.
- **Root cause**: choosing at-most-once semantics by accident, usually because "commit early" reads as efficient.
- **Mitigation**: commit after successful processing (at-least-once), and make consumers idempotent because duplicates are now possible.
- **Validation**: kill a consumer between receive and commit; the replacement re-reads the message.

## 6. Letting Rebalance Straddle In-Flight Work
- **Signal**: after a consumer joins or leaves, some messages are processed twice or skipped.
- **Root cause**: partition reassignment while the previous owner still holds uncommitted in-flight messages.
- **Mitigation**: treat assignment changes as a barrier: drain or expire in-flight work (the v3 `Consumer.InFlight` tracking exists for this) before the new owner starts from the committed offset.
- **Validation**: trigger a rebalance mid-processing; every message lands in exactly one owner's completed set, with duplicates only where redelivery is expected.

## 7. Unbounded In-Flight and Retry State
- **Signal**: memory grows with traffic; a burst of failing messages balloons retry queues.
- **Root cause**: no caps on in-flight messages per consumer or on pending retries.
- **Mitigation**: cap in-flight per consumer, and let the retry budget plus DLQ be the guaranteed drain for failures.
- **Validation**: sustained failure traffic leaves memory flat; the DLQ grows, the broker does not.

## Pattern Across the Seven
Each pitfall picks the locally easy default (one lock, one pool, commit early, retry forever, trust the assignment) and pays for it globally. Queue design is the discipline of choosing who absorbs each failure: the producer, the broker, the consumer, or the DLQ.

## Interview Recovery Moves
- Caught on delivery semantics: state both, then choose: "commit after processing, at-least-once, because gaps are unrecoverable and duplicates are manageable."
- Caught on the poison pill: the trio is bounded retries, backoff, DLQ; any two without the third eventually stalls.
- Caught on cycles: the check belongs at registration time, and the error should name the cycle.

## Prevention Checklist While Designing
1. Pick the delivery semantics before any code: commit point, duplicate story, idempotency requirement.
2. Bound every queue: in-flight caps, retry budgets, DLQ destination.
3. Validate the DAG at write time; dispatch time is too late to learn about a cycle.

## Beginner vs Staff
A beginner builds a queue. A Staff candidate builds the failure budget: every message has a bounded number of outcomes, every outcome has an owner, and nothing is allowed to retry forever.
