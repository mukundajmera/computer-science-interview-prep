# Distributed Cache — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 100K peak QPS at 90/10 read/write, ~1.28 TB live keys, 78 nodes at R=3, <10ms P99.)

## Mid level

1. **Why consistent hashing instead of modulo sharding?**
   - **Expected direction:** `hash(key) mod N` remaps nearly every key when N changes - a node addition triggers a full-cluster reshuffle and a miss storm. Consistent hashing with token ranges moves only the ranges adjacent to the changed node; the rest of the cluster keeps serving warm data.
   - **Probe:** "Why virtual nodes on top?" (Physical nodes hash unevenly onto the ring; vnodes smooth the distribution and let capacity-weighted nodes take proportionally more ranges.)

2. **TTL vs eviction: what is the difference and why do you need both?**
   - **Expected direction:** TTL is correctness (data that must not be served stale - average 24h here); eviction is capacity (memory is finite - ~50 GB usable per node). TTLs alone do not bound memory, and LRU/LFU alone can serve expired data. They compose: TTL expires semantically dead keys, eviction drops cold keys when the budget runs out.

3. **What happens to clients when a node dies?**
   - **Expected direction:** FR4 - seamless continuation: the client/proxy's ring metadata marks the node dead, reads fall to the surviving replicas (R=3), and a replacement node warms from replica data or misses to the backing store. The danger is not the node loss itself but the miss storm against the database while the replacement warms.

## Senior level

1. **How do you handle hot read keys?**
   - **Expected direction:** Apply adaptive replication (extra copies of the hot key across more nodes), local in-process cache in the client/proxy tier, and read throttling for abusive callers. One key served from one node is a single-machine problem no amount of cluster size fixes.

2. **How do you handle hot write keys?**
   - **Expected direction:** Use write coalescing, partitioned counters, or key bucketing where semantics allow. A counter becomes `key:0..N` shards summed at read time; a queue becomes per-shard keys consumed round-robin. Where semantics forbid splitting (a single lock key), the honest answer is that the cache is the wrong tool for that datum.

3. **How do you rebalance safely?**
   - **Expected direction:** Move token ranges gradually with backpressure and miss-rate guardrails. Bulk-migrating ranges recreates the miss storm you built consistent hashing to avoid; watch the backing-store QPS during every rebalance and pause when it climbs.

4. **What if the membership service is unavailable?**
   - **Expected direction:** Freeze ring updates, continue with last-good metadata, and shorten router TTL. Serving from a slightly stale ring beats partitioning the cluster's view of itself; membership changes are rare, so a freeze is nearly free.

## Staff level

1. **How do you reduce tail latency in multi-tenant workloads?**
   - **Expected direction:** Isolate noisy tenants with quotas and separate shard pools for critical tenants. P99 is set by the worst neighbor: one tenant's scan-heavy pattern pollutes LRU chains and connection pools for everyone sharing the node.

2. **What changes for multi-region deployment?**
   - **Expected direction:** Use read-local caches with asynchronous replication and region-aware invalidation policies. Cross-region synchronous writes would forfeit the <10ms P99; invalidation becomes the design problem - a write in region A must reach region B's cache before its TTL would otherwise expire, or region B serves stale data within the documented eventual-consistency contract.

3. **The backing database is down. What does the cache do?**
   - **Expected direction:** This is where the cache stops being a cache. Reads for warm keys continue (availability is the point); misses have nowhere to go - shed them fast with circuit breakers rather than queueing, and never let retrying clients pile load onto a recovering database (jittered backoff, request coalescing for duplicate in-flight fills).
   - **Probe:** "Should the cache hold writes for later replay?" (Only if the data model tolerates lost writes; for most cache workloads, rejecting writes loudly during a DB outage beats a replay log with unclear durability semantics.)

4. **Where is strong consistency actually required, and what does it cost here?**
   - **Expected direction:** Almost nowhere in a cache - that is the premise. The exceptions (locks, dedupe markers, rate-limit counters) should be called out as non-cache workloads or moved to a store that offers compare-and-set. Bolting linearizability onto every key would tax 90K reads/sec to pay for a guarantee 99% of callers never asked for.

## Variants and extensions

- **Write-through vs write-behind:** write-through keeps the cache coherent at write-latency cost; write-behind batches DB writes but risks loss on crash - the choice is per workload, not per cluster.
- **Session store variant:** sessions need stickiness or replication with tighter freshness than a pure cache; TTL becomes the session timeout and eviction must never drop a live session early.
- **CDN-adjacent edge caching:** pushes the same primitives to thousands of tiny locations; invalidation latency, not capacity, becomes the dominant constraint.

## Interviewer probes to prepare

- "A celebrity key gets 30% of all reads. Walk the failure when its node hits CPU saturation." (Single-node ceiling; adaptive replication spreads the key, client-side caching absorbs repeat reads, and the router sheds abusive callers.)
- "You add 10 nodes. Exactly which keys move?" (Only the token ranges adjacent to each new node's positions - with vnodes, a small fraction spread across the ring; everything else stays warm.)
- "Why is this cluster memory-bound, and prove it." (~1.28 TB / ~50 GB usable = 26 data nodes x R=3 = 78; 960 Mbps offered load vs 78 x 10 Gbps NICs is 800x headroom.)

## Beginner vs Staff

### Beginner
- Answers with eviction-policy trivia.
### Staff
- Answers from the miss-storm model: every mechanism (replicas, gradual rebalance, hot-key spreading, circuit breakers) exists to protect the database behind the cache.
