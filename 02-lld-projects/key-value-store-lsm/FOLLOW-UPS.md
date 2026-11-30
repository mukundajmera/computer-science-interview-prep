# Optional Staff Follow-Ups

*Note: The following features are unimplemented extensions and are not present in the baseline v1-v3 codebase. They serve as advanced discussion points for Staff-level interviews.*

## Mid-Level Probes
1. **Read Optimization (Bloom Filters)**
   - *Concept:* Implement a Bloom Filter for each SSTable to quickly probabilistically determine if a key is absent, bypassing expensive disk I/O.
   - *Discussion:* Trade-off between memory usage for the filter and the CPU/IO savings. Handling false positives safely.
   - *Expected direction:* a definite negative skips the file; a positive is only a hint and must fall back to an exact lookup, which is precisely the contract the v3 code names.

## Senior Probes
2. **Background Compaction**
   - *Concept:* Move synchronous compaction (v3) to a background thread pool.
   - *Discussion:* How to synchronize the atomic swap of the SSTable pointers once the background merge completes, ensuring readers are never blocked and see a consistent view.
   - *Expected direction:* build the merged file under a temp name, then swap the table list atomically; readers keep the old view until the swap.

3. **Crash-Safe File Swapping**
   - *Concept:* Write flushes/compactions to a `.sst.tmp` file first.
   - *Discussion:* On success, atomically rename to `.sst`. On crash, delete orphaned `.tmp` files during recovery before replaying the WAL.
   - *Expected direction:* rename is treated as atomic on common filesystems, so readers never observe a half-written table.

## Staff Probes
4. **Sparse Indexing & Block Cache**
   - *Concept:* Instead of scanning an entire `.sst` file sequentially, maintain a sparse index mapping keys to byte offsets, and cache frequently accessed blocks in memory.
   - *Discussion:* Defending memory bounds and cache invalidation strategies (LRU vs. LFU) under high throughput.
   - *Expected direction:* the sparse index turns a full scan into one seek, and the cache is sized as an explicit memory budget rather than an afterthought.

## Beginner vs Staff
A beginner implements the write path and calls it done. A Staff candidate explains why every one of these extensions exists: each removes a specific cost the baseline design knowingly accepts, and each has its own crash story.

## Cross-Cutting Probes
- Which single change removes the most read cost: Bloom filters, sparse index, or block cache? Expect a defense keyed to whether misses or hits dominate.
- The baseline uses one store-wide lock in Java: which of these extensions forces finer locking first, and what breaks if you skip it?
- If compaction falls behind writes, what does the read path look like a day later, and which extension masks that best?
- Recovery replays the WAL and deletes `.tmp` orphans: in what order must those two steps run, and why?

## How to Run the Discussion
Pick one follow-up and go deep rather than naming all four. Interviewers score the failure analysis inside a single extension higher than a tour of every buzzword.

Tie each answer back to the baseline contract: at-least-once writes via WAL, newest-first reads, tombstones that outlive intermediate merges. An extension that quietly breaks one of those is a wrong answer even when the mechanism is right.

## Variant Questions
- Leveled vs size-tiered compaction: which write amplification profile does each produce, and which fits an SSD-backed store?
- What changes if values are large blobs instead of short strings: do they still flow through the same WAL and SSTable format?
- How would range scans work on top of the sorted MemTable and SSTables, and which extension makes them cheap?
- Where does a TTL on keys live: at write time, read time, or compaction time, and what stale data survives each choice?

## Signals Interviewers Listen For
- Every optimization named with the cost it removes, not as a feature list.
- False positives called out explicitly as the reason Bloom positives need exact lookup.
- Tombstones treated as data with a lifecycle, not as a boolean flag.
