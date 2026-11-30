# Follow-up Questions

Graduated interview follow-up questions for the Distributed Partitioned Commit Log Broker—organized by Mid, Senior, and Staff levels—with concise, decision-oriented model answers.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [COMPARISON](./COMPARISON.md)

---

## Mid-level questions

### 1. How do you handle consumer group rebalancing?

A dedicated **Group Coordinator** broker manages each consumer group's membership and triggers a rebalance whenever a consumer joins, leaves, or misses its session heartbeat timeout. Under the older eager protocol, all consumers revoke all partitions before receiving new assignments, causing a brief stop-the-world pause across the entire group. Modern brokers use an incremental **cooperative sticky** rebalance protocol that only revokes the specific partitions that need to move, letting unaffected consumers keep processing uninterrupted. Static group membership (giving each consumer a persistent instance ID) further avoids unnecessary rebalances during rolling restarts.

### 2. What happens if a broker's disk fills up?

Each topic enforces **retention policies**—time-based (such as 7 days in our design) or size-based per partition—so the broker deletes closed log segments once they cross the threshold, never mutating the active segment. If an unexpected ingress spike fills a disk faster than retention can expire old segments, the broker must stop accepting writes for partitions on that disk rather than corrupting files, while alerting operators immediately. To prevent outages, teams reserve disk headroom (typically capping target utilization around 70%), isolate high-volume topics with per-tenant quotas, and enforce emergency retention truncation or partition reassignment to underutilized brokers.

### 3. Why is sequential disk I/O fast enough for 5M messages/sec, and how do offsets map to disk positions?

Modern spinning disks and NVMe SSDs sustain high sequential throughput because the drive avoids random seek overhead and the OS kernel aggressively batches dirty writes and prefetches sequential reads in the **page cache**. Because each partition is an append-only sequence of fixed-size log segments (for example, 1 GB each), writes always append to the tail of the active segment in `O(1)` time. To serve a `FetchRequest` at an arbitrary logical offset without scanning gigabytes, each segment pairs with a **sparse offset index** (mapping every few kilobytes of log data from offset to physical byte position). The broker binary-searches the memory-mapped sparse index to find the nearest entry at or below the requested offset and then performs a tiny sequential scan to locate the exact batch.

### 4. What happens if a consumer group has more consumers than partitions, and how does partitioning affect ordering?

A partition can be assigned to at most one consumer within a given consumer group at any time to preserve strict sequential ordering of records in that partition. If a topic has 12 partitions and a consumer group has 16 consumers, 12 consumers read one partition each while 4 consumers sit idle as hot standbys ready to take over if a peer crashes. Ordering is guaranteed strictly within a single partition, never across partitions of the same topic. Therefore, producers that need per-entity ordering (such as all clicks for one user or all state changes for one order) must hash that entity's key (`hash(key) % num_partitions`) so related events always land in the same partition.

---

## Senior-level questions

### 5. How is Exactly-Once Semantics (EOS) achieved, and where does it stop?

End-to-end exactly-once inside the broker combines **idempotent producers** with **atomic multi-partition transactions**. For idempotency, each producer receives a unique Producer ID (PID) and attaches a monotonically increasing sequence number per partition; the leader rejects duplicates if a retry arrives after a network timeout. For read-process-write pipelines across topics, a Transaction Coordinator uses a two-phase commit protocol with transaction markers in the log so that consuming, processing, writing output records, and committing consumer offsets succeed or abort atomically, while `read_committed` consumers skip uncommitted batches. Crucially, broker EOS stops at the cluster boundary: once a consumer writes to an external database, calls a payment API, or sends an email, true end-to-end exactly-once requires an idempotent sink (such as upserting with the `(topic, partition, offset)` key or using the transactional outbox pattern).

### 6. How do you optimize tail reads versus historical (catch-up) reads?

Real-time consumers reading near the log tail almost always hit the **OS page cache** because recently appended batches are still resident in RAM, allowing the broker to stream bytes straight from page cache to the NIC via `sendfile` zero-copy with sub-10 ms latency. When a new consumer group backfills 7 days of history or a lagging consumer falls hours behind, its reads miss the page cache and hit physical disk, which can pollute the page cache and evict hot tail segments. To protect tail latency, clusters isolate catch-up reads using per-client fetch bandwidth quotas, separate disk volumes or dedicated read-replica followers (follower fetching), or tiered storage that serves cold segments from object storage without touching local broker page cache.

### 7. Walk through what happens when a partition leader crashes under `acks=all` and `min.insync.replicas=2` (with RF=3).

While the leader is healthy and all 3 replicas are caught up, the ISR is `{B1, B2, B3}` and every acknowledged write has been replicated to all ISR members up to the High Watermark (HW). When leader `B1` crashes, the Metadata Controller detects the missed heartbeat, shrinks the ISR to `{B2, B3}`, elects `B2` as the new leader with an incremented leader epoch, and broadcasts the new metadata to brokers and clients. Producers retry any in-flight batches against `B2` (idempotent sequence numbers prevent duplicates if `B1` replicated the batch before dying), and writes continue because the ISR size of 2 still satisfies `min.insync.replicas=2`. If a second broker `B3` also fails before `B1` recovers, the ISR drops to 1, so `B2` rejects `acks=all` writes with a not-enough-replicas error rather than accepting un-replicated data, preserving durability over write availability.

### 8. When should you choose log compaction over time-based retention, and how do deletes work?

Time-based or size-based retention deletes entire old segments and fits immutable event streams like click logs, metrics, or audit trails where full history matters for a fixed window. **Log compaction** retains at least the latest value for every distinct record key while discarding older superseded values in closed segments, making it ideal for changelog topics, user profile snapshots, or rebuilding stateful stream-processor tables. Because segments are immutable, deleting a key requires appending a **tombstone** record (the key with a `null` payload). Compaction preserves tombstones for a configurable grace window (`delete.retention.ms`) so slow or offline consumers still observe the deletion before the cleaner removes the tombstone permanently.

---

## Staff-level questions

### 9. How do you prevent a single hot key or runaway tenant from degrading a multi-tenant 5M msg/sec cluster?

A hot partition key funnels disproportionate traffic to one partition leader, saturating that single broker's CPU, disk, or NIC even when the rest of the cluster is idle. At the application layer, teams salt hot keys (for example, `key#0..N`) when strict global ordering for that key can be relaxed into per-shard ordering plus downstream aggregation, or isolate elephant tenants onto dedicated topics and broker pools. At the broker layer, enforce **client quotas** (per-principal produce and fetch byte-rate throttling) so a noisy tenant receives delayed responses instead of starving other tenants' p99 latency. Combine quotas with automated partition-balance tooling that tracks actual byte rate and CPU load per partition rather than just partition count.

### 10. How do you protect the cluster against backpressure, slow consumers, and broker-level overload?

Because consumers **pull** at their own pace, a slow consumer does not directly apply backpressure to producers or other consumer groups; its lag simply grows while it reads older segments within the retention window. Backpressure becomes a cluster risk on the ingress side when producers outpace disk flush rates, replication bandwidth, or controller metadata throughput. Brokers defend themselves with bounded request queues, memory pool caps on queued batches, and dynamic throttle delays returned in `ProduceResponse` when a client exceeds its quota. Producers must pair this with bounded in-memory batch buffers, exponential backoff with jitter, and explicit load-shedding or spill-to-disk policies so upstream services fail gracefully instead of OOM-crashing.

### 11. How would you evolve this cluster to support 30-day or 1-year retention without exploding broker count and rebalance times?

At 432 TB/day raw (1.3 PB/day at RF=3), holding 30 days on local broker disks would require ~39 PB of local NVMe, which drives massive broker counts and makes partition rebalances take hours or days as terabytes copy across the network. The Staff-level evolution is **tiered storage**: keep only a short hot window (for example, 6–24 hours of recent segments) on local broker disks to serve tail reads from page cache, and asynchronously upload sealed segments to durable object storage (such as S3 or GCS). Broker local storage stays small and constant regardless of retention length, partition rebalancing only copies the tiny hot tail, and historical replays read directly from object storage with independent throughput scaling.

### 12. Why did modern commit-log brokers replace external coordination (ZooKeeper) with an embedded Raft metadata quorum (KRaft)?

In the ZooKeeper-backed architecture, cluster metadata lived in two places—ZooKeeper and the active Controller broker's in-memory cache—which caused split-brain bugs, slow controller failovers (reloading tens of thousands of partition states on election), and an extra distributed system to operate and upgrade. Embedding a **Raft-based metadata quorum** (KRaft) directly inside the broker cluster stores all topic, partition, ISR, and configuration changes in a single replicated metadata log. Standby controllers continuously tail this log in memory, cutting controller failover from tens of seconds to milliseconds and lifting practical cluster partition limits from the tens of thousands into the millions.

---

*See [STRONG-ANSWER](./STRONG-ANSWER.md) for the full time-boxed interview walkthrough and [Kafka Interview Q&A](../../03-hld-concepts/kafka/INTERVIEW-QA.md) for additional concept-level questions.*
