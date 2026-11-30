# Problem: High-Concurrency Striped Counter

Design and implement a highly concurrent striped counter (local state). The system needs to track the sum of items/events in a multi-threaded application. Note: This is not a network-distributed counter.

## Requirements
- Support an `increment()` method that adds 1 to the counter.
- Support an `increment(x)` method that adds `x` to the counter.
- Support a `get()` method that retrieves the aggregate sum.
- Ensure thread safety without suffering from severe lock contention under high concurrency.
- **v1-basic:** A simple globally locked counter (preserves exact AtomicLong/locked baseline).
- **v2-extended:** A counter striped across a fixed-size array of cells.
- **v3-optimized:** A highly concurrent counter that dynamically resizes its cell array based on contention and CPU count, using probe hashing to minimize lock collisions.

## Acceptance Criteria
- A completed fixed update set sums exactly after quiescence; concurrent striped sum is labeled non-atomic and never used for strict quota decisions.
- Overflow, negative-update policy, shard lifecycle and contention histories preserve the documented local—not network-distributed—counter contract.
- Version-specific APIs and deterministic fixture inputs/expected outputs are fixed before implementation; no production/security promise is inferred.

## Why This Problem Is Hard
The naive answer (one lock, one long) is correct and useless at scale; the fast answer (striping) breaks naive readers. The interview is the negotiation between those two facts.

Every mechanism in v3 exists to keep updates cheap while cores multiply: base CAS first, cells on contention, resize under a dedicated lock.

## Clarifications Worth Asking Up Front
- Local or networked? Local: "striped" means memory cells on one machine, not shards across hosts.
- Is `get()` allowed to be approximate under concurrency? It must be exact after quiescence and is explicitly non-atomic during updates.
- Are negative updates legal? The policy is documented per version; `decrement(x)` is `increment(-x)` where supported.

## End-to-End Scenario
Thirty-two threads hammer `increment()` on a v1 counter: throughput collapses as every CAS retry invalidates the same cache line.

On v3, the first contention failure allocates the cell array; threads hash to different cells and proceed in parallel.

When updates stop (quiescence), `get()` sums base plus all cells and returns exactly the number of applied increments.

## Explicitly Out of Scope
- Network distribution: no consensus, no CRDTs, no replication; named as a follow-up only.
- Strict quota enforcement: a non-atomic sum cannot deny the N+1th request, and the design says so.
- Durability: the counter lives in process memory and dies with it.

## How to Frame It in the Interview
Open by stating the contract: exact after quiescence, non-atomic mid-flight, local only. Then earn each optimization from v1 to v3 by naming the contention symptom it removes.

## Constraints Carried Through the Design
- Increment is O(1) amortized; `get()` is O(cells).
- Cell count caps near CPU count; memory stays bounded regardless of thread count.
- Every structural change (allocate, resize) is guarded by one dedicated lock.

## Version Scope
- **v1-basic:** one lock or one `AtomicLong`; correct, and the contention baseline.
- **v2-extended:** fixed stripe count; contention spread across a constant number of cells.
- **v3-optimized:** lazy cells, probe hashing, contention-driven resize capped at CPU count.
Name the contract in the first minute; every later choice defends it.
