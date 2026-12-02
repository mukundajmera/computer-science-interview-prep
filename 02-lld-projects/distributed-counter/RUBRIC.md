# Rubric

## 1. Concurrency Handling (40%)
- **L4 (Intuitive minimum example):** The candidate correctly implements the `v1-basic` locked baseline (e.g., using `AtomicLong` or `synchronized`/`Lock`), understanding why a simple non-atomic sum fails in a multi-threaded application.
- **L5 (Trade-offs):** The candidate identifies the lock contention bottleneck and implements Striping (array of cells). They can explain how sharding changes the baseline locking model.
- **L6/L7 (Failure trace & Assumptions):** The candidate correctly simulates contention detection, thread probe hashing, and safe dynamic array resizing. They can trace a failure where a concurrent `get()` sum is mistakenly treated as an atomic snapshot.

## 2. Dynamic Resizing & Memory Efficiency (20%)
- **L5:** Does the array size cap out at the number of available CPUs?
- **L6:** Do they lazily allocate cells instead of allocating them all upfront to avoid unnecessary memory overhead?

## 3. Correctness Invariants (20%)
- **L4:** Does `get()` accurately sum the values without throwing exceptions?
- **L6/L7:** Are variables `volatile` or protected by locks to ensure visibility? The candidate explains that the sum of `base` plus all active `Cell` values must exactly equal the total applied increments, provided no operations are lost due to a resizing race condition.

## 4. Code Quality & Modularity (20%)
- **L4:** Code is clean and small.
- **L5:** The thread probe hashing and resize lock logic are separated from the core increment flow.

## Weak vs Strong per Dimension
- **Concurrency handling:** weak answers add cells but keep a global lock on the write path; strong answers make the common update lock-free and reserve locking for structure changes.
- **Resizing:** weak answers resize eagerly or without re-checking under the lock; strong answers lazy-allocate, re-verify inside `cellsBusy`, and cap at CPU count.
- **Invariants:** weak answers call `get()` a snapshot; strong answers state the quiescence contract and refuse to build strict quotas on the sum.
- **Code quality:** weak answers bury probe logic inside `increment`; strong answers isolate hashing, resize, and cell access so each is testable alone.

## Red Flags
- Read-modify-write on a cell without CAS or a lock.
- Treating the concurrent sum as exact and building quota denial on it.
- Resize that overwrites an array another thread just installed.
- Claiming the design scales across machines; it is local memory only.

## Mid-Interview Probes
- Two threads resize at once: walk the lock acquisitions and say what each thread must re-check.
- A `get()` runs during heavy writes: what does it return, and what can you honestly promise about it?
- Why does striping stop helping when cells share a cache line, and what fixes it?

## Anchoring a Score
Score the resize path on the re-check-under-lock pattern; that single detail separates memorized `LongAdder` descriptions from understood ones.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner defends `synchronized` and stops. A Staff candidate earns each tier from a measured symptom, keeps reads honest about interleaving, and describes false sharing with the cache-line arithmetic rather than as folklore.

## What Separates Levels in Practice
The L4-to-L5 jump is recognizing contention as the enemy rather than correctness.

The L5-to-L6/L7 jump is owning the read contract: candidates who volunteer "the sum is exact only after quiescence" are the ones who understand why the design exists.

## Probe-to-Dimension Map
- The resize probe scores dimension 2.
- The interleaved-read probe scores dimensions 1 and 3 together.
- The cache-line probe scores dimension 1 at the L6/L7 band.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
