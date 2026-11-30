# Strong Answer

A time-boxed 45-minute model answer for the Distributed Partitioned Commit Log Broker in interview order—with explicit assumptions, broker sizing arithmetic, storage/replication invariants, and failure-mode walkthroughs.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

**Say:** "I will architect this as a distributed commit log rather than a traditional message queue. By making the log append-only and partitioning it across multiple brokers, we can sustain 5M events per second while relying on the OS page cache for low-latency delivery."

---

## Time Allocation (45 Minutes)

| Phase | Duration | Focus |
|---|---|---|
| 1. Clarify Requirements & Scope | 5 min | Pin down ingress, fan-out, ordering, retention, durability |
| 2. Capacity & Broker Sizing | 5 min | Ingress/egress bandwidth, 7-day storage with RF=3, broker count |
| 3. API & Data Model | 8 min | Binary TCP RPCs, segmented logs, sparse offset index |
| 4. Core Architecture | 10 min | Brokers, Metadata Controller (KRaft), Group Coordinator, read/write paths |
| 5. Deep Dives | 12 min | ISR + High Watermark, Page Cache + Zero-Copy, EOS & rebalances, compaction |
| 6. Failure Modes & Trade-offs | 5 min | Crash/partition/hot-key recovery, trade-off summary, wrap-up |

---

## 1. Clarify Requirements & Scope (5 min)

### Clarifying Questions
1. "Is 5M events/sec peak ingress with ~1 KB average payload, and how many consumer groups read each topic on average (say, 5× fan-out)?"
2. "Is strict ordering required globally per topic, or is per-partition (per-key) ordering sufficient?"
3. "What retention window do we need—7 days by default—and do any topics need key-based log compaction?"
4. "What durability contract do producers expect: zero data loss after ack, or configurable per producer?"
5. "Should we keep stream-processing SQL engines and schema registries out of scope and focus on the core broker?"

### Agreed Requirements
- **Functional:** Publish batched messages to topics (`ProduceRequest`), consume sequentially per partition (`FetchRequest`), independent consumer groups with offset checkpointing and replay, durable replicated storage.
- **Non-Functional:** 99.99% availability, `< 10 ms` p99 broker write latency, millisecond pub-to-sub tail latency, 5M events/sec peak ingress, 5× read fan-out (25M events/sec egress), configurable durability with no committed data loss under `acks=all`.
- **Out of Scope:** Stream-processing frameworks, SQL query layers, schema registry, UI admin portals.

---

## 2. Capacity Estimation & Broker Sizing (5 min)

All hardware capacities below are labeled scenario assumptions derived from [DESIGN](./DESIGN.md) targets:

### Traffic & Network Bandwidth
```text
Ingress rate:           5,000,000 msg/sec × 1 KB = 5 GB/sec (~40 Gbps)
Replication factor:     RF = 3 (1 leader + 2 followers)
Inter-broker repl:      2 followers × 5 GB/sec   = 10 GB/sec (~80 Gbps)
Consumer fan-out (5×):  25,000,000 msg/sec × 1 KB = 25 GB/sec (~200 Gbps)
Total cluster network:  5 + 10 + 25 = 40 GB/sec (~320 Gbps) uncompressed
With ~2× compression:   ~20 GB/sec (~160 Gbps) on the wire
```

### Storage (7-Day Retention)
```text
Daily raw volume:       5 GB/sec × 86,400 sec/day = 432 TB/day
7-day raw retention:    432 TB/day × 7 days       = 3,024 TB (~3 PB)
With RF = 3:            3,024 TB × 3              = 9,072 TB (~9.1 PB)
At 70% disk cap:        9.1 PB ÷ 0.70             ≈ 13 PB provisioned disk
```

### Broker Sizing Arithmetic (Assumptions)
```text
Assumed broker spec:    60 TB usable NVMe/SSD (e.g., 12 × 5 TB), 25 Gbps NIC (~2.5 GB/s usable)
By storage:             13,000 TB ÷ 60 TB/broker  ≈ 217 brokers
By network (compressed): 20 GB/s ÷ 2.5 GB/s/broker ≈ 8 brokers (uncompressed: 40 ÷ 2.5 = 16)
Bottleneck takeaway:    Storage (7-day retention at RF=3) drives broker count (~220–250 brokers with N+1 headroom);
                        at individual hot-partition level, a single broker's NIC and disk I/O are the bottleneck.
```

---

## 3. API & Data Model (8 min)

### Binary TCP Protocol
Avoid HTTP/JSON overhead; use a custom binary framing protocol over persistent TCP connections with batching and compression (LZ4 or Zstd).

- **`POST /ProduceRequest` (binary RPC):** `{ topic, partition, producer_id, sequence_num, required_acks (-1 | 1 | 0), batch_bytes }`.
  - *Invariant:* When `required_acks = -1` (`all`), the broker returns success only after the leader and all current In-Sync Replicas (at least `min.insync.replicas = 2`) have appended the batch.
- **`POST /FetchRequest` (binary RPC):** `{ replica_id (-1 for consumer), max_wait_time, min_bytes, topics: [{ topic, partitions: [{ partition, fetch_offset, max_bytes }] }] }`.
  - *Invariant:* Returns batches starting at `fetch_offset` up to the partition's **High Watermark (HW)**; uncommitted records are never exposed to consumers.
- **`CommitOffset` / `FetchOffset`:** Managed by the Group Coordinator and persisted to a compacted internal `__consumer_offsets` topic.

### On-Disk Storage Layout
Each partition is a directory of immutable, fixed-size **log segments** (e.g., 1 GB each) named by their base offset:
- `00000000000001000000.log` — raw append-only record batches.
- `00000000000001000000.index` — sparse memory-mapped index mapping `(relative_offset -> physical_byte_position)` every ~4 KB.
- `00000000000001000000.timeindex` — sparse timestamp-to-offset index for time-based lookups and retention expiry.

**Why sequential disk I/O is fast:** Appending to the active segment avoids random seeks, batches dirty pages in the OS page cache, and lets retention drop expired 1 GB segments via `unlink()` in `O(1)` without random deletes or compaction vacuuming.

---

## 4. Core Architecture (10 min)

```text
Producers (batch + compress + hash(key) % P)
    │  ProduceRequest (binary TCP)
    ▼
Partition Leader Broker ──(async/ISR fetch)──▶ Follower Brokers (RF=3)
    │  append to active segment (OS Page Cache)
    │  advance High Watermark when ISR catches up
    ▼
Consumer Groups (pull via FetchRequest + sendfile Zero-Copy)
    ▲
    │  group membership & offset commits
Group Coordinator Broker   │   Metadata Controller Quorum (KRaft / Raft)
```

- **Write path:** Producer batches records (`linger.ms` / `batch.size`), compresses the batch, routes to the partition leader using cached cluster metadata, and sends `ProduceRequest`. The leader appends sequentially to the active segment, waits for ISR followers to fetch and acknowledge (for `acks=all`), advances the High Watermark, and replies.
- **Read path:** Consumer sends `FetchRequest` with `fetch_offset` and `max_wait_time`. Leader binary-searches the memory-mapped sparse index, locates the physical offset, and streams bytes up to the High Watermark from the OS page cache straight to the socket via `sendfile` (**Zero-Copy**), bypassing user-space copies.
- **Control plane (KRaft):** A small Raft quorum of controller nodes maintains cluster metadata (topic configs, partition leaders, ISR lists, broker liveness) in a replicated metadata log, eliminating external ZooKeeper operational overhead and cutting controller failover to milliseconds.

---

## 5. Deep Dives (12 min)

### 5a. Replication with ISR & Leader Election
**Say:** "For high availability, we will replicate partitions using an In-Sync Replica (ISR) model. The leader handles all reads and writes for a partition, and followers fetch data to stay in sync. This provides strong durability without the latency penalty of full quorum consensus on every write."

- **ISR membership:** Followers continuously send `FetchRequest`s to the leader. If a follower falls behind past `replica.lag.time.max.ms` (e.g., 10–30 s), the leader notifies the controller to remove it from the ISR so one slow node does not stall `acks=all` latency.
- **Durability config:** Set `RF=3`, `acks=all`, `min.insync.replicas=2`, and `unclean.leader.election=false`. Every committed record exists on at least 2 brokers; losing 1 broker keeps writes available, and losing 2 brokers pauses writes rather than silently losing data.
- **Leader epoch:** Each leader election increments a monotonic epoch stored with offsets so returning old leaders truncate any divergent uncommitted tail instead of causing replica divergence.

### 5b. Producer Guarantees & Delivery Semantics
- **Idempotent producer:** Each producer gets a `Producer ID (PID)` and sends a per-partition monotonic sequence number. If a `ProduceResponse` times out and the producer retries, the leader sees the duplicate sequence number and acknowledges without appending twice.
- **Delivery semantics:**
  - *At-most-once:* Commit offset before processing (fast, risks loss on consumer crash).
  - *At-least-once (default):* Process, then commit offset (safe, consumer must tolerate duplicates).
  - *Exactly-once (EOS):* Combine idempotent producers with a Transaction Coordinator that atomically commits output records and consumer offsets across topics using transaction markers and `read_committed` isolation. **Where EOS stops:** External side effects (SQL writes, payment APIs) still require consumer-side idempotency (for example, upserting with `(topic, partition, offset)` as a deduplication key).

### 5c. Consumer Groups, Rebalances & Backpressure
**Say:** "Consumers will pull data using offsets rather than the broker pushing messages. This shifts the tracking burden to the consumer groups, preventing slow consumers from applying backpressure to the cluster and allowing replayability."

- Each partition is owned by at most one consumer per group (parallelism caps at `num_partitions`).
- Use **cooperative sticky rebalancing** plus static group membership so deploys or single-consumer failures only move affected partitions instead of pausing the entire group.
- Protect brokers from noisy tenants with per-client produce/fetch byte-rate quotas, and protect tail reads from historical backfills using fetch throttling or tiered object storage.

### 5d. Retention vs Log Compaction & Tombstones
- **Retention (event streams):** Delete closed segments older than 7 days or exceeding size caps.
- **Log compaction (state/changelog topics):** Background cleaner keeps the latest record per key in closed segments. Deletes append a **tombstone** (`key -> null`) that stays visible for `delete.retention.ms` so offline consumers observe the delete before the cleaner purges it.

---

## 6. Failure Modes & Trade-offs (5 min)

### Failure Modes
- **Partition leader crashes:** Controller detects missed heartbeat, removes dead broker from ISR, promotes an in-sync follower with a new leader epoch, and clients refresh metadata and retry idempotently.
- **Network partition:** Isolated old leader cannot get ISR fetches from peers; writes fail once ISR drops below `min.insync.replicas=2`, preventing split-brain commits.
- **Hot partition key:** Detect skew via per-partition ingress/NIC metrics; mitigate by salting hot keys (relaxing ordering to per-shard + downstream merge) or isolating heavy tenants onto dedicated topics/quotas.
- **Disk fills up:** Enforce 70% capacity alerts, automatic retention truncation, client produce quotas, and partition reassignment; move long retention (>7 days) to tiered object storage.

### Key Trade-offs
| Decision | Choice | Trade-off |
|---|---|---|
| Delivery model | Pull-based consumer groups | Consumers control pace and replay; adds slight poll loop complexity |
| Data replication | Dynamic ISR (`RF=3`, `min.insync.replicas=2`) | Higher throughput and lower tail latency than per-partition Raft; relies on controller for ISR transitions |
| Throughput vs latency | Producer batching (`linger.ms`) + compression | Cuts network/CPU load dramatically; adds a few ms of batching latency |
| Ordering scope | Per-partition only | Enables horizontal scaling to 5M msg/sec; gives up global cross-partition order |
| Storage tiering | Local NVMe for 7-day hot window (tiered S3 for longer) | Sub-10 ms page-cache reads; local disk count scales with retention until tiered storage is added |

### Closing Summary
> "To wrap up: we designed a partitioned, append-only commit log broker that sustains 5M msg/sec ingress and 25M msg/sec fan-out across ~220–250 storage-bound brokers. Sequential segmented logs, OS page cache, and `sendfile` zero-copy keep broker p99 latency under 10 ms; `RF=3` with ISR, High Watermark, and `min.insync.replicas=2` guarantees no committed data loss; and pull-based consumer groups with cooperative rebalancing decouple slow consumers from cluster health."

---

*See [RUBRIC](./RUBRIC.md) for scoring criteria and [PITFALLS](./PITFALLS.md) for common mistakes to avoid.*
