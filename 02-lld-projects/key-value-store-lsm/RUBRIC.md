# Grading Rubric

| Level | Goal | Acceptance Criteria |
|---|---|---|
| **L4 (Beginner)** | Intuitive Minimum Example | Successfully implements `v1-basic`. MemTable holds data, WAL ensures durability. Crash recovery reconstructs state accurately. Code is thread-safe (Java) or functionally correct (Python). |
| **L5 (Senior)** | Trade-offs & Multi-tier | Implements `v2-extended` or `v3-optimized` functionality. Clearly explains threshold-based flushing vs. memory pressure. Understands the cost of synchronous compaction and linear SSTable scanning. Successfully implements Tombstone mechanics. |
| **L6/L7 (Staff)** | Failure Trace & Assumptions | Identifies concrete edge cases: data loss on early WAL deletion, tombstone resurrection, concurrency race conditions during flush/compact. Defends architectural choices based on explicit I/O capacity, memory limits, and target workload profiles (read-heavy vs. write-heavy) without assuming deployed scale. |

## Core Evaluation Focus
- **Correctness over Buzzwords:** Evaluate the actual logic for WAL synchronization, SSTable merge ordering, and Tombstone application, rather than just the mention of "LSM Tree."
- **Defensible Trade-offs:** Can the candidate explain *why* they chose a ConcurrentSkipListMap over a standard HashMap for the MemTable in this specific use case?

## Weak vs Strong Signals
- **Write path:** weak answers put data in the MemTable first and mention the WAL as an afterthought; strong answers sequence WAL-then-MemTable and tie it to the recovery story.
- **Deletes:** weak answers remove the key from the MemTable only; strong answers write a durable tombstone and describe when it may be dropped.
- **Compaction:** weak answers merge files without an ordering rule; strong answers state newest-wins explicitly and protect the file swap against crashes.
- **Reads:** weak answers scan tables in arbitrary order; strong answers scan newest-to-oldest and explain why the first hit is authoritative.

## Red Flags
- Deleting or truncating the WAL before the flush completes.
- Dropping tombstones during a partial merge.
- Treating Bloom filter positives as authoritative.
- Claiming production durability semantics from a simulated crash-point harness.

## Scoring Notes
Weight the write path and recovery heaviest at L4, multi-tier mechanics at L5, and failure-trace quality at L6/L7.

Partial credit is appropriate when v1 and v2 are airtight but compaction is only sketched; correctness of what exists outranks breadth of what is described.

## Beginner vs Staff
A beginner delivers a working MemTable plus WAL and a clean restart. A Staff candidate narrates the failure traces unprompted, keeps tombstones alive through intermediate merges, and frames every claim inside the simulated durability contract rather than borrowed production war stories.

## Mid-Interview Probes
- "Crash the process between WAL append and MemTable insert: what does recovery do, and which writes are acknowledged?" Strong answers define acknowledged as WAL-durable.
- "Delete a key, compact only the two newest tables, then read: what goes wrong?" Strong answers walk tombstone resurrection unprompted.
- "Reads are getting slower as data grows even though writes are fast: why, and what do you add first?" Strong answers tie read cost to live SSTable count and reach for compaction, then Bloom filters.

## Anchoring the Score
Anchor on evidence in the code: a candidate who implements tombstones but cannot say when they may be dropped has the L5 mechanics without the L5 judgment.

Anchor the L6/L7 band on volunteered failure traces, not on prompted ones; the difference between answering and anticipating is the level boundary.

## Dimension Weights for This Project
| Dimension | Weight | What strong looks like |
| --- | --- | --- |
| Durability ordering | 30% | WAL before MemTable; WAL dropped only after flush; torn-tail recovery. |
| Multi-tier mechanics | 30% | Newest-first reads; threshold flush; sorted flush output. |
| Deletes and compaction | 25% | Tombstones durable and merge-safe; newest-wins merge; safe file swap. |
| Verification mindset | 15% | Uses crash-point hooks and fixtures to prove, not assert, recovery. |

Weight durability highest: every other tier of the design exists to serve the write-ahead guarantee, and a candidate who gets the ordering right usually gets the rest right.
Rubric band thresholds are rubric artifacts: they steer scoring conversations and are not factual claims about the code.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
