# Common Pitfalls

The top mistakes candidates make when designing a Distributed Partitioned Commit Log Broker—why each breaks down at 5M events/sec, and what to design instead.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## 1. Pushing Messages Instead of Letting Consumers Pull

- **Pitfall**: Designing the broker to push events directly to consumers as they arrive.
- **Why it hurts**: Slow or struggling consumers get overwhelmed, forcing the broker to track per-consumer delivery rates, retry timers, and complex backpressure state across 5–10 consumer groups at 25M reads/sec.
- **Better**: Use a **pull-based** `FetchRequest` model where consumers poll batches at their own pace with `max_wait_time` long-polling so slow consumers simply accumulate lag without slowing down the broker or other groups.

## 2. Using a General-Purpose SQL or Random-Access Database for the Log

- **Pitfall**: Storing messages in relational tables or B-tree indexes with per-row inserts and deletes.
- **Why it hurts**: Random disk I/O, index maintenance, and row-level deletion/vacuum overhead collapse well below 5M writes/sec and turn segment expiration into an expensive write-amplification storm.
- **Better**: Write to **append-only segmented log files** on disk, pair each segment with a small memory-mapped sparse offset index, and drop expired data by unlinking whole closed segment files in `O(1)`.

## 3. Ignoring Network Bandwidth, Batching, and Zero-Copy

- **Pitfall**: Treating each 1 KB message as an individual RPC and copying bytes through user-space buffers on every read.
- **Why it hurts**: At 5M msg/sec ingress (5 GB/s) and 25M msg/sec egress (25 GB/s), per-message framing, syscall overhead, and kernel-to-user-space copies saturate broker CPUs and NICs long before disks fill up.
- **Better**: Batch and compress records on the producer (`linger.ms`, `batch.size`, LZ4/Zstd) and stream reads directly from the OS **page cache** to the network socket with zero-copy (`sendfile`).

## 4. Overcomplicating Broker-Side Per-Message Consumer State

- **Pitfall**: Making the broker record an acknowledgment bit for every individual message and every consumer instance.
- **Why it hurts**: Tracking 25M acks/sec across multiple consumer groups requires massive mutable metadata and defeats the simplicity and sequential speed of an immutable log.
- **Better**: Track a single integer **committed offset** per `(consumer_group, topic, partition)` stored in a compacted internal offsets topic, managed by the Group Coordinator.

## 5. Claiming Global Ordering Across a Partitioned Topic

- **Pitfall**: Promising strict global FIFO ordering across all 5M events/sec in a multi-partition topic.
- **Why it hurts**: Total global ordering requires a single writer and a single log, which caps throughput at one machine and breaks horizontal scalability.
- **Better**: Guarantee strict ordering **within each partition** only, and route related events to the same partition via a deterministic partition key (`hash(entity_id) % num_partitions`).

## 6. Misconfiguring `acks`, `min.insync.replicas`, and Unclean Leader Election

- **Pitfall**: Claiming "zero data loss" while using `acks=1` or enabling unclean leader election, or setting `min.insync.replicas == RF` (for example, 3 of 3).
- **Why it hurts**: With `acks=1`, a leader crash before followers replicate loses acknowledged writes; with `min.insync.replicas == RF`, any single broker restart halts all writes; with unclean leader election enabled, an out-of-sync follower can become leader and truncate committed records.
- **Better**: For durable topics, use `RF=3`, `acks=all` (`required_acks=-1`), `min.insync.replicas=2`, and keep unclean leader election disabled so the partition survives 1 broker loss with zero committed data loss.

## 7. Over-Claiming End-to-End Exactly-Once Semantics

- **Pitfall**: Stating that enabling idempotent producers or broker transactions automatically guarantees end-to-end exactly-once across external databases and APIs.
- **Why it hurts**: Broker transactions only coordinate atomically across internal topics and consumer offset commits; if a consumer writes to an external SQL database and crashes before committing its offset, the replayed record will execute the side effect twice.
- **Better**: Explain that broker EOS covers produce-process-produce inside the cluster, and pair it with **idempotent consumers** (deduplicating by `(topic, partition, offset)` or business key in the sink) for external side effects.

## 8. Skipping Broker Sizing and Replication Bandwidth Arithmetic

- **Pitfall**: Sizing the cluster only from raw daily volume (432 TB/day) and forgetting replication factor, disk headroom, and internal leader-to-follower replication traffic.
- **Why it hurts**: At RF=3, 7-day retention grows from ~3 PB raw to ~9 PB physical (~12–13 PB provisioned at 70% utilization), and followers add another 2× ingress (10 GB/s) of inter-broker network traffic on top of 5 GB/s producer ingress and 25 GB/s consumer egress.
- **Better**: Show the full storage and network budget—ingress, inter-broker replication, consumer fan-out egress, RF multiplier, and disk headroom—to derive a realistic broker count.

## 9. Ignoring Hot Partitions and Key Skew

- **Pitfall**: Assuming hashing a partition key always distributes 5M msg/sec evenly across partitions and brokers.
- **Why it hurts**: Skewed keys (for example, a null key, a celebrity account, or one giant enterprise tenant) overload a single partition leader's CPU and NIC while other brokers sit idle, causing p99 latency spikes and ISR drops.
- **Better**: Choose high-cardinality partition keys, salt extreme hot keys when partial ordering is acceptable, isolate heavy tenants to dedicated topics, and enforce per-client broker quotas.

## 10. Treating Rebalances and Catch-Up Reads as Free

- **Pitfall**: Ignoring stop-the-world consumer group rebalances and assuming a consumer replaying 3 days of history will not affect real-time consumers.
- **Why it hurts**: Eager rebalances pause the whole consumer group during deploys or transient GC pauses, and large historical reads thrash the OS page cache, evicting hot tail segments needed by real-time consumers.
- **Better**: Use **cooperative sticky rebalancing** with static membership to minimize pause scope, and isolate historical backfills via fetch quotas, follower fetching, or tiered storage.

## 11. Forgetting Tombstones and Log Compaction Edge Cases

- **Pitfall**: Confusing time-based retention with log compaction, or forgetting how deletes propagate in a compacted topic.
- **Why it hurts**: Without a tombstone record (`key -> null`) retained for a grace period (`delete.retention.ms`), a downstream consumer that was offline during the delete will never learn that the key was removed and will keep stale state forever.
- **Better**: Distinguish retention (append-only event history) from compaction (latest state per key), and explicitly include tombstones with a deletion retention window.

---

## Quick checklist

- [ ] Did I state the ingress rate (5M msg/sec), read fan-out (5× = 25M msg/sec), and 7-day storage (~3 PB raw, ~9 PB at RF=3) with arithmetic?
- [ ] Did I justify append-only segmented logs, OS page cache, sparse offset indexes, and zero-copy `sendfile`?
- [ ] Did I explain that ordering is strictly per partition and how partition keys prevent (or risk) hot partitions?
- [ ] Did I specify `RF=3`, `acks=all` (`required_acks=-1`), `min.insync.replicas=2`, High Watermark (HW), and unclean leader election trade-offs?
- [ ] Did I explain pull-based consumer groups, offset commits, and cooperative sticky rebalancing?
- [ ] Did I distinguish at-most-once, at-least-once, and exactly-once—including where broker EOS stops at external sinks?
- [ ] Did I cover retention vs log compaction and how tombstones make deletes visible to offline consumers?
- [ ] Did I address backpressure, client quotas, and isolating historical catch-up reads from tail latency?
- [ ] Did I explain the Metadata Controller's role (KRaft Raft quorum vs legacy ZooKeeper) during broker failures?
- [ ] Did I keep producer batching, compression, and network NIC limits central to broker sizing?

---

*See [RUBRIC](./RUBRIC.md) for how these mistakes impact interview scoring and [STRONG-ANSWER](./STRONG-ANSWER.md) for how to handle each one cleanly.*
