# In-Memory Multi-Policy Cache - Common Pitfalls

## 1. O(N) or O(log N) LFU Complexity
- **Signal:** Candidate uses a standard `PriorityQueue` or `TreeMap` sorted by frequency for the LFU strategy.
- **Root Cause:** Lack of familiarity with the optimal O(1) LFU data structure (hashmap of frequency linked lists).
- **Mitigation:** Guide the candidate to consider how to group items with identical frequencies, and how a doubly linked list can handle O(1) inserts/deletes if the nodes are tracked in a hash map.
- **Validation:** a frequency increment is a constant number of pointer moves plus two map operations; nothing is ever re-sorted.

## 2. Incomplete State Transfer During Policy Swapping
- **Signal:** When switching from LRU to FIFO, the candidate dumps all entries into the new strategy without sorting.
- **Root Cause:** Failing to realize that iteration order over a `HashMap` is pseudo-random. Re-inserting elements randomly breaks the temporal ordering expected by the new policy.
- **Mitigation:** Suggest considering the state metadata (`lastAccessedAt`, `createdAt`) and how it maps to the new target policy prior to re-insertion.
- **Validation:** swap LRU to FIFO after a known access sequence; the first eviction under FIFO is the oldest-created entry, not a random one.

## 3. ConcurrentModificationException during TTL Sweeps
- **Signal:** Background thread iterates over `cache.values()` and directly calls `cache.remove()` without acquiring a lock or using an iterator properly.
- **Root Cause:** Basic Java/Python iteration vs. modification concurrency violation.
- **Mitigation:** Recommend accumulating expired keys in a separate list during iteration, then removing them sequentially, or using thread-safe data structures correctly under a write lock.
- **Validation:** run the sweep during active traffic for a sustained period; no exception, no skipped expiries.

## 4. Pointer Manipulation Bugs in Doubly Linked Lists
- **Signal:** Cache entries get lost, or `evict()` throws `NullPointerException`.
- **Root Cause:** Forgetting to update `prev.next` or `next.prev` when inserting or deleting nodes.
- **Mitigation:** Create robust, separate helper methods for `addNode(node)` and `removeNode(node)` and use Sentinel Head/Tail nodes to avoid null checks.
- **Validation:** the list invariant (head reachable to tail, tail reachable back to head, sizes equal) is assertable after every operation in tests.

## 5. Write-Locking the Read Path Forever
- **Signal:** Every `get` takes the write lock to update LRU metadata, collapsing read throughput to single-threaded.
- **Root Cause:** Treating metadata freshness as exact rather than approximate.
- **Mitigation:** The async metadata queue from the follow-ups: reads take the read lock and enqueue an access event; a background thread applies batched updates under the write lock.
- **Validation:** read-heavy concurrent throughput scales with cores; eviction order remains approximately recency-ordered.

## 6. Leaking Empty Frequency Buckets in LFU
- **Signal:** Memory grows with the number of distinct frequencies ever seen, even though the cache is full of low-frequency items.
- **Root Cause:** Migrating an item up a frequency without reaping the `FreqNode` it left behind.
- **Mitigation:** During migration, check `head.next == tail` on the old bucket and remove it from the `freqMap` and the frequency list immediately.
- **Validation:** churn items to unique high frequencies, then evict them; the bucket structure returns to its minimum size.

## Pattern Across the Six
The bugs cluster in two places: pointer-level mechanics (lists, buckets, migration) and time (TTL sweeps, swap ordering, metadata freshness). Both are invisible on the happy path; every one of them has a validation that makes it visible.

## Interview Recovery Moves
- Caught with a heap for LFU: do not defend it; sketch the bucket structure (map to nodes, nodes in doubly linked frequency lists) and state the O(1) claim per operation.
- Caught on swap randomization: name the fix, map `lastAccessedAt`/`createdAt` into the target policy's ordering before re-inserting.
- Caught on sweep crashes: two-phase it, collect expired keys under a read pass, remove under a write pass.

## Prevention Checklist While Designing
1. Write the O(1) claim for every strategy operation; any operation without one hides a sort.
2. Draw the swap path as a data migration with an ordering rule before implementing it.
3. Give the TTL sweep a two-phase protocol (collect, then remove) on day one.
4. Add a list-invariant assertion to tests before writing the first pointer operation.

## Beginner vs Staff
A beginner's cache works until it is full, swapped, swept, or read concurrently. A Staff candidate's tests live exactly at those four edges, because those are the only places a cache can actually break.
