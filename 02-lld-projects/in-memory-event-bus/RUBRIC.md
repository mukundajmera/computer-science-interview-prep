# In-Memory Event Bus - Interview Scoring Rubric

## Acceptance Cases
| Level | Description | Requirement |
| --- | --- | --- |
| L4 (Minimum) | Intuitive minimum example | Correct core mechanics (Topic, Partition, Consumer Group). Implementation compiles and handles basic pub-sub functionality. Code demonstrates a basic understanding of concurrency using locks. |
| L5 (Trade-offs) | Trade-offs | Handles thread-safety robustly (`ReadWriteLock` / `ConcurrentHashMap`). Properly explains why specific concurrent data structures are chosen. Differentiates point-to-point and pub-sub. |
| L6/L7 (Advanced) | Optional failure trace with assumptions | Correctly simulates a failure trace involving retries and DLQ without deadlock. Clearly distinguishes the in-memory simulation from a distributed, deployed system (e.g., acknowledging lack of disk persistence or distributed consensus). |

## Scoring Dimensions
| Dimension | Weight | Strong signal |
| --- | --- | --- |
| Concurrency & Thread-safety | 30% | Correct use of locks/concurrent data structures, no race conditions or deadlocks. |
| Core Mechanics | 30% | Clear topic/partition/offset model reflecting actual event bus designs. |
| Retries & DLQ | 20% | Correctly implements retry and DLQ logic with safe state transitions. |
| Testing/Verification | 20% | Demonstrates understanding of how to verify concurrent access and retry states. |

## Weak vs Strong per Dimension
- **Concurrency**: a weak answer locks the whole `EventBus` on every call and cannot say why; a strong answer locks at partition granularity and can name which structures must be atomic (offset commits) and which can be concurrent (topic routing).
- **Core mechanics**: a weak answer treats a topic as a single list; a strong answer explains why partitions exist (parallel consumption with per-partition order) and how the partition key maps events to them deterministically.
- **Retries & DLQ**: a weak answer retries forever or drops on first failure; a strong answer bounds retries, routes to a DLQ, and can trace one poison message through the whole flow.
- **Testing**: a weak answer says "add unit tests"; a strong answer proposes concurrent publishers/pollers with deterministic fixtures and a failure injection for the retry path.

## Red Flags
- Claims exactly-once delivery from retries alone.
- Offsets that can move backwards under concurrent commits.
- Retry logic that takes a partition lock and a subscriber lock in inconsistent order (deadlock setup).
- Presenting the in-memory bus as production-ready without naming what a real broker adds.

## Beginner vs Staff
A beginner makes v1 pub-sub work safely. A Staff candidate states the at-least-once-plus-idempotency contract up front, designs the retry/DLQ state transitions to be race-free, and cleanly separates what this in-memory exercise proves from what Kafka-style deployment would require.

## Mid-Interview Probes
- Two publishers write to the same partition at once: what exactly is serialized, and what offset does each see returned?
- A consumer polls, processes, and crashes before `commitOffset`: what happens on the next poll, and why is that acceptable?
- One handler always throws: trace the event from the first failure to the DLQ, and say what other events in the group see meanwhile.
- A subscriber unsubscribes while its queue still holds events: which deliveries were promised, and how does shutdown avoid losing them?

## What Separates Levels
L4 candidates reach for one global lock and accept the throughput cost without noticing it. L5 candidates push locking down to the partition and justify the concurrent collections by name.

L6/L7 candidates volunteer the failure traces themselves, keep lock ordering consistent across the retry path, and frame the whole design inside its in-memory boundary instead of borrowing distributed-systems claims the code cannot back.

## Anchoring a Score in the Room
Score what the code does, not the vocabulary around it. A candidate who says "backpressure" but leaves the queue unbounded has not implemented the requirement.

Weight the dimensions against the version reached: an L4 answer is judged mainly on core mechanics, while retries, DLQ, and verification only separate candidates once v3 behavior exists.

## Common Partial Credit
Partial credit fits a candidate who implements v2 cleanly but only sketches v3: the concurrency and mechanics dimensions can still score strong while retries and DLQ stay aspirational.

Reserve failing marks for correctness breaks: lost events, rewound offsets, or deadlocked retry paths are mechanics failures, not polish gaps.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
