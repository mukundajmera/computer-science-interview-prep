# In-Memory Multi-Policy Cache - Follow-Up Questions

## Follow-up questions

1. **Lock Contention:** Your design requires a write lock for every `get` operation to update access metadata (e.g., LRU queue). How would you optimize this under high read throughput?
   *Expected Answer:* Introduce an asynchronous metadata queue (e.g., Disruptor or ConcurrentLinkedQueue). `get` calls would acquire a read lock, return the value, and drop an access event into the queue. A background thread processes the queue to update the LRU pointers in batches.
   - *Expected direction:* the trade to name is recency accuracy: batched updates mean the LRU order lags by a queue-drain interval, which is fine because eviction only needs approximate recency.

2. **Distributed Cache Scaling:** If this cache were to be extended across multiple nodes, how would you handle consistency and eviction?
   *Expected Answer:* Discuss Consistent Hashing to distribute keys. For eviction policies globally, each node manages its own local policy. To sync TTL, nodes should send invalidation messages via a publish-subscribe broker (like Redis Pub/Sub or Kafka).
   - *Expected direction:* eviction stays local because capacity is local; only invalidation crosses the network, and it tolerates the pub/sub lag.

3. **Memory Leaks:** How do you ensure the `FreqNode` objects in the LFU strategy do not leak memory if elements frequently jump to unique high frequencies?
   *Expected Answer:* The design actively checks if a `FreqNode` becomes empty (`head.next == tail`) during item migration and immediately removes it from the `freqMap` and the frequency linked list.
   - *Expected direction:* the cleanup happens on the migration path itself, so no background sweep is needed and the structure is always tight.

4. **How would you choose between LRU, LFU, and FIFO for a real workload?**
   *Expected Answer:* Profile the access pattern first. LRU fits recency-skewed workloads (recent items get re-read). LFU fits frequency-skewed workloads (a hot subset read constantly, even if not recently). FIFO fits write-once-read-once streams where age is the only signal. When in doubt, LRU is the safer default because recency correlates with reuse more often than raw frequency.
   - *Expected direction:* policy choice is a workload statement, not a preference; the multi-policy design exists precisely because no policy wins everywhere.

5. **How do you handle a cache stampede when a hot key expires?**
   *Expected Answer:* Use request coalescing: the first thread to miss loads the value while others wait on its future, instead of every thread hitting the backing store. Probabilistic early expiry (the variant below) spreads expirations so many hot keys do not lapse simultaneously.
   - *Expected direction:* name both the per-key fix (coalescing) and the population fix (jittered expiry); one protects a key, the other protects the moment.

6. **How do you test eviction correctness under concurrency?**
   *Expected Answer:* Pin deterministic scenarios: fill to capacity, record access order through the public API, then assert the evicted key matches the active policy's contract. For concurrency, run parallel `get`/`put` workloads and assert the size bound and the absence of lost entries, rather than asserting a specific eviction victim (which is legitimately timing-dependent).
   - *Expected direction:* distinguish the assertions that must hold under any interleaving (bounds, consistency) from those that are timing-dependent (exact victim), and test only the first under concurrency.

## Variants and extensions
- **Weight-based Eviction:** Instead of a fixed count capacity, limit the cache by total payload byte size.
- **Probabilistic Expiry:** To prevent Cache Stampedes, introduce a probabilistic early-expiration mechanism.
- **Persistent Backing:** Implement a Write-Through or Write-Back mechanism to persist the cache to disk on eviction.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: weight-based capacity, TTL behavior, write-through persistence.
- **Senior** probes concurrency: the async metadata queue, safe policy swapping under load, TTL sweep correctness.
- **Staff** probes policy as a decision: which policy for which workload, stampede economics, and what stays local when the cache goes distributed.

## Probes Worth Volunteering
- The O(1) LFU structure: a hash map to nodes inside frequency buckets, each bucket a doubly linked list, with empty buckets reaped on migration.
- Policy swapping is a data migration, not a flag flip: temporal metadata must be mapped into the new policy's ordering before re-insertion.

## Questions to Ask Back
- "Is the workload recency-skewed or frequency-skewed?" The answer picks the default policy.
- "Is swap-at-runtime a real requirement or a demo feature?" If real, the state-transfer path needs the same rigor as the hot path.
- "What is the eviction contract during a policy swap: pause the world or migrate live?" Live migration is the interesting answer and the harder one.

## Extension Interactions Worth Naming
- Weight-based eviction plus policy swap: weights must survive the migration too, or the new policy starts with corrupted capacity accounting.
- Probabilistic expiry plus TTL sweeps: early expiry reduces the sweep's burst, but the sweep remains the correctness backstop for entries no one touches.
- Distributed invalidation plus local policies: invalidations must be idempotent, because a node may already have evicted the key under its own policy.

## Beginner vs Staff
A beginner answers each question with a feature. A Staff candidate answers each with a trade: recency accuracy for read throughput, global consistency for local autonomy, exactness for stampede resistance.
