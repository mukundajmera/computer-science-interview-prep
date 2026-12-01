# In-Memory Message Queue - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
| --- | --- | --- |
| Concurrency & Thread-safety | 30% | Correct use of locks/concurrent data structures, no race conditions. |
| Core Mechanics | 30% | Clear topic/partition/offset model. |
| DAG Execution | 20% | Correctly implements dependency ordering among subscribers. |
| Extensibility | 10% | Easy to plug in retry policies and routing. |
| Testing | 10% | Comprehensive tests covering multi-threading, DAG, retries. |

## Performance bands
- 1: Fails to implement basic queue.
- 2: Basic queue works but lacks partitions or thread safety.
- 3: Good queue with partitions, but DAG or retries have flaws.
- 4: Solid implementation of all features.
- 5: Exceptional code quality, clear abstractions, handles all edge cases gracefully.

## Cross-links
- [PROBLEM.md](./PROBLEM.md)
- [DESIGN.md](./DESIGN.md)

## Weak vs Strong by Dimension
- **Concurrency:** weak answers guard the whole broker with one lock; strong answers lock per partition and keep consumer polling independent, as the v3 code's per-group `Assignment` and per-consumer `InFlight` structure suggests.
- **Core mechanics:** weak answers treat the queue as a list with pop(); strong answers model topics, partitions, append-only logs, and per-group committed offsets.
- **DAG execution:** weak answers dispatch in registration order; strong answers topologically sort and reject cycles at registration.
- **Extensibility:** weak answers hardcode retry counts; strong answers make retry policy and DLQ routing pluggable.
- **Testing:** weak answers test the happy path; strong answers pin rebalance-during-processing, poison pills, and redelivery.

## Red Flags
- A single global lock around all queue operations.
- Offsets committed before processing with no acknowledgment of the loss window.
- Infinite retry with no DLQ.
- Cycle checks performed at dispatch time or not at all.
- A slow consumer that stalls the whole group.

## Mid-Interview Probes
- "A consumer crashes after receiving but before committing." Strong answer: at-least-once redelivery to the group's next owner; duplicates are expected and consumers are idempotent.
- "A message always throws." Strong answer: bounded retries with backoff, then the DLQ, and the partition offset advances.
- "A subscribes before B, B before A." Strong answer: rejected at registration with the cycle named.

## Anchoring a Score
Concurrency and core mechanics share 60% of the weight because they are the queue; a candidate with per-partition locking, clean offset semantics, and a real consumer-group model is at 4 even if the DAG is simple. The jump to 5 comes from failure handling: poison pills, rebalances, and redeliveries each have an explicit owner.

## Evidence to Ask For
- The commit point in the consumer flow and one sentence defending it.
- The cycle check: where it runs (registration) and what it reports.
- The poison-pill trace: receive, fail, back off, retry, DLQ, offset advances.

## Common Borderline Calls
- At-most-once chosen deliberately with the loss window named: a defensible choice argued well beats at-least-once chosen by default; score the reasoning, not the checkbox.
- Partitions present but group assignment static and hardcoded: mechanics pass, concurrency credit depends on whether assignment can change safely.

Rubric weights and bands are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner delivers messages. A Staff candidate delivers a contract: offsets never move backwards, failures have budgets, cycles are impossible by construction, and every message's fate is one of four named states.
