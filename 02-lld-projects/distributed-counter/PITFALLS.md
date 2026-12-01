# Pitfalls

## 1. Non-Atomic Snapshot (`get()` method)
A common mistake is treating the concurrent sum returned by `get()` as an atomic snapshot.
**Failure Trace:** Thread A calls `get()`. It reads cell 0 (value=10). Thread B increments cell 1 (value goes 0->1). Thread A reads cell 1 (value=1). The sum returned is 11. Thread A thinks 11 was a precise state at a single moment, but it's an interleaved state. This is not suitable for strict quota limits (e.g., denying an API request exactly at the 1000th call).
- **Signal in the room:** the candidate labels the concurrent sum as approximate before the interviewer does.

## 2. Lost Updates
If atomic operations (CAS) or locks are not correctly used when updating a `Cell` or the `base` value, concurrent threads might read the same old value, increment it, and overwrite each other.
- **Signal in the room:** every write path in the candidate's code is visibly atomic; there is no read-modify-write outside a lock or CAS loop.

## 3. False Sharing
If `Cell` objects are packed tightly in memory, they might reside on the same CPU cache line (typically 64 bytes). When different CPUs update different cells on the same cache line, the entire cache line is invalidated across CPUs, severely degrading performance.
- **Signal in the room:** the candidate explains why striping alone does not help when the cells share a line, and names padding or `@Contended`.

## 4. Array Resizing Race Conditions
**Failure Trace:** Thread A and Thread B both detect contention on an array of size 2. Thread A acquires `cellsBusy`, doubles the array to 4, copies cells, and releases the lock. Thread B then acquires `cellsBusy` but fails to check if the array was *already* resized. It allocates another array of size 4, overwriting Thread A's array. Any increments applied to Thread A's array are orphaned and lost.
- **Signal in the room:** the re-check-inside-the-lock pattern is stated as a rule, not discovered in review.

## 5. Endless Loops
In the `v3-optimized` loop, if the retry logic does not properly advance the thread probe or yield, a thread might get stuck endlessly spinning on a contended cell, burning CPU without making progress.
- **Signal in the room:** the candidate traces a losing thread's path and shows where it rehashes or triggers a resize.

## 6. Oversizing the Cell Array
Allocating the maximum cell count upfront wastes memory for the common low-contention case and puts far-apart cells on the same cache lines when few are used.
- **Signal in the room:** lazy allocation is justified by the workload, not by habit.

## Pattern Across the Six
Every pitfall trades the same two currencies: exclusivity (locks, padding, resize checks) buys correctness, and contention is what you pay. The design is the discipline of spending exactly enough exclusivity and no more.

## How to Use These in the Room
- Lead with pitfall 1; the non-atomic sum is the contract question in disguise.
- Follow with pitfall 4; the resize race is the subtlest bug in the v3 code and the best place to show lock discipline.
- Keep pitfall 3 numeric: 64-byte lines, two cells, one invalidation storm.

## Rehearsal Traces
- Two threads, one resize: interleave the `cellsBusy` acquisitions line by line.
- A `get()` during a resize: which array does it read, and why is the answer still safe?
- One thread losing every CAS: where does it go next, and what guarantees it eventually lands?

## Validation Ideas
- Fixed update set across many threads, summed after quiescence: must be exact.
- A `get()` mid-burst compared against the pre- and post-burst totals: must land between them.
- Forced resize under load: no lost increments across the structural change.
Six pitfalls, one theme: spend exactly enough exclusivity.
Each trace doubles as a deterministic test scenario.
Rehearse the resize race aloud; it is the deciding trace.
Point at where each fix lives in the v3 code.
A pitfall named unprompted is worth more than one answered well.
The false-sharing trace is the one interviewers reuse across problems.
