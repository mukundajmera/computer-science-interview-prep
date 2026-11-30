# Strong Answer: LSM-Tree Architecture

This guide outlines a coherent progression from a basic concept to a Staff-level defense, designed for a 45-minute technical interview. It links the concepts demonstrated in `v1-basic`, `v2-extended`, and `v3-optimized`.

## Target Pacing (45 mins)
- **0-10 min:** Requirements & Architecture Discussion. Define the WAL, MemTable, and SSTables as a simulated proof-of-concept. Avoid claiming production deployment readiness without caveats.
- **10-25 min:** Core Implementation (`v1-basic`). Write path (WAL append + MemTable put) and Read path (MemTable lookup).
- **25-35 min:** Flushing & Deletions (`v2-extended`). Transitioning from memory to disk. Implementing Tombstone markers to hide older data.
- **35-45 min:** Compaction & Failure Defense (`v3-optimized` and `PITFALLS.md`). Discussing merge logic, lost updates, and concurrency boundaries.

## Interview Dialogue Path

### 1. The Foundation (Beginner)
**Say:** "To guarantee durability while maintaining fast writes, I will implement a Log-Structured Merge-Tree (LSM-Tree) architecture. Writes will be appended to a Write-Ahead Log (WAL) and then inserted into an in-memory MemTable. This provides O(1) amortized or O(log N) writes without immediate disk seek penalties."

### 2. Transition to Disk (Senior)
**Say:** "Memory is bounded. Once the MemTable reaches a specific threshold, it must be flushed to an immutable SSTable on disk. For thread safety during this process, I use a `ConcurrentSkipListMap` (or appropriately locked dictionary), which maintains keys in sorted order—critical for sequential flushing."

### 3. Deletions and Compaction (Senior/Staff)
**Say:** "Deletions are handled by writing a unique `<TOMBSTONE>` marker. This ensures the delete is durable and overrides older values during read scans. To prevent infinite file growth, a compaction routine periodically merges SSTables, prioritizing newer tables over older ones, and strictly preserving tombstones unless we can guarantee no older data exists."

### 4. Failure Handling & Trade-offs (Staff)
**Say:** "System crashes are handled by replaying the append-only WAL. Crucially, the WAL is only deleted *after* an SSTable is successfully `fsync`'d to disk. In a simulated environment, synchronous flushes work, but in a production system subject to explicit I/O capacity limits, I would shift compaction to a background thread and introduce Bloom Filters to optimize the read path (see `FOLLOW-UPS.md`)."

## Facts to Have on Call
- Write cost is one sequential append plus a sorted-map insert; the expensive part (disk seeks) is deferred to flush and compaction.
- A sorted MemTable is what makes the flush a sequential write and the later merge a k-way merge instead of a re-sort.
- Bloom filters answer "definitely absent" or "maybe present"; only the first answer lets you skip I/O.
- Tombstones are records, not flags: they must survive until a merge covers every older copy of the key.

## Beginner vs Staff Framing
Beginners describe the components; Staff candidates describe the orderings: WAL before MemTable, flush before WAL deletion, newest table before older ones, merged file before old-file deletion. Every guarantee in this design is an ordering guarantee, and saying so out loud is what the top band rewards.

## Trade-Offs to Defend
| Choice | Cost accepted | What defends it |
| --- | --- | --- |
| Sequential log writes | Reads scan multiple tiers | Write-heavy workloads win; compaction bounds read cost. |
| Immutable SSTables | Old versions occupy disk until compaction | Immutability makes merging and caching trivial. |
| Synchronous flush/compact | Write stalls at threshold | Simplicity and deterministic fixtures; background threads are a named extension. |
| One store-wide lock | No write parallelism | Correctness first in an exercise; finer locking is the follow-up. |

## What Not to Claim
- Do not claim exactly-once or production-grade durability; the harness simulates crashes at named points, and acknowledged operations recover under that contract only.
- Do not claim deletes free space immediately; tombstones hold the space until a covering merge.
- Do not claim the Bloom filter speeds up hits; it only skips I/O for definite absences.

## Recovery Narrative Worth Memorizing
"On startup I replay the WAL into a fresh MemTable. Complete lines re-apply idempotently; a torn tail line is discarded because it was never acknowledged. Orphaned `.tmp` files from an interrupted flush or compaction are deleted before replay, so the read hierarchy only ever sees fully written tables."

That one paragraph demonstrates durability, idempotence, and file-swap safety together, and it usually converts the failure-handling segment from interrogation into confirmation.

## Closing Line
"If we had more time, the next step is background compaction with an atomic table-list swap, plus a sparse index per SSTable; each removes a cost I accepted deliberately here."
Keep the delivery honest: every claim maps to a version that exists in the tree.
