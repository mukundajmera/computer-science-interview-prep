# Follow-Ups

## 1. Optional Staff Follow-up: Distributed Counters vs Local Striped Counters
**Question:** The system we built is a single-node thread-safe counter. How does this compare to a true distributed system counter (e.g., Redis)?
**Answer:** A local striped counter (like `LongAdder`) handles multi-core concurrency using shared memory. A true distributed counter must handle network partitions and node failures. In a distributed system, we would need a consensus algorithm or use CRDTs (Conflict-free Replicated Data Types) like a PN-Counter to aggregate values across separate network nodes asynchronously. The term "sharding" here applies to memory addresses, not network hosts.

## 2. Optional Staff Follow-up: Enforcing Strict Quotas
**Question:** You mentioned the `get()` method is not an atomic snapshot. How would you design a system to enforce strict API quota limits?
**Answer:** Because `get()` aggregates sequentially, you cannot use it to strictly deny exactly the N+1th request without race conditions. To enforce a strict quota, you must serialize the limit check and the increment (e.g., using a single global lock or a single atomic `compareAndSet` loop), which sacrifices the throughput gained by striping. Alternatively, a token bucket algorithm can be used for rate limiting.

## 3. How would you prevent False Sharing?
**Answer:** Pad the `Cell` class so that each instance is at least 64 bytes. In Java, this can be done using the `@Contended` annotation or manually adding dummy `long` fields.
- *Expected direction:* name the cache-line size (typically 64 bytes), explain that two hot cells on one line invalidate each other across cores, and show padding or `@Contended` as the fix.

## 4. What if we want a `decrement` operation?
**Answer:** The exact same logic applies. `decrement(x)` is simply `increment(-x)`. Since addition and subtraction commute, the striped approach handles it perfectly.
- *Expected direction:* note that the documented negative-update policy still applies, and that striped sums stay exact after quiescence with mixed signs.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: decrement support, memory layout, and why striping helps.
- **Senior** probes contracts: what non-atomic `get()` means for features built on it, and how to recover strictness when needed.
- **Staff** probes boundaries: the step from shared memory to network distribution, and which guarantees survive it.

## Probes Worth Volunteering
- Cell count versus core count: why the array caps near the number of CPUs and what oversizing costs.
- Probe rehashing: how a thread that keeps losing CAS races moves to a new cell instead of spinning forever.
- Snapshot isolation: what a truly atomic `get()` would cost (a global quiesce) and when that cost is worth paying.

## Beginner vs Staff
A beginner reaches for one lock and stops. A Staff candidate builds the tiers on demand, states the non-atomic-read contract before being asked, and keeps the word "distributed" honest: this design shards cache lines, not machines.

## How to Run the Discussion
- Pick the distributed question last; it reframes everything as a different problem.
- Trace quota enforcement concretely: show the interleaved-read failure before offering the serialized fix.
- Keep cache-line talk numeric: 64 bytes is the fact that makes false sharing real.

## Signals Interviewers Listen For
- "Exact after quiescence, approximate during updates" stated as the contract.
- A named mechanism (CRDT, PN-Counter) for the networked case, not just "use Redis".
- Resize safety described as re-check-under-lock.
- Padding justified by cache-line size, not magic numbers.

## Variant Questions
- How would a `sumAndReset()` work safely, and what does it cost concurrent writers?
- When would a simple `AtomicLong` beat the striped design in practice?
- How does the design change if reads vastly outnumber writes?
Depth on one question beats a tour of all four.
The quota question is the one that separates candidates most reliably.
Keep each answer anchored to the v1-v3 code that exists.
Rehearse the false-sharing answer with the 64-byte number in it.
