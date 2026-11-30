# Scoring Rubric: Distributed Partitioned Commit Log Broker

A structured rubric for evaluating Distributed Partitioned Commit Log Broker system design interviews across 6 weighted dimensions, with concrete 1/3/5 descriptors plus red flags and green flags.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Scoring Table

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| **Requirements & Scope** | 10% | Treats the system as a vague pub/sub box; does not clarify ordering scope, retention, durability, or consumer fan-out. | Clarifies high-level throughput, persistence, and consumer groups; states basic availability and latency targets. | Explicitly pins down 5M msg/sec ingress, 5× read fan-out (25M msg/sec), 7-day retention, per-partition ordering, configurable durability (`acks`), and replayability; cleanly bounds out-of-scope items (e.g., stream SQL, schema registry). |
| **Capacity & Broker Sizing** | 15% | Skips estimation or guesses a few servers; ignores replication factor and egress bandwidth. | Derives daily raw storage (~432 TB/day) and 7-day storage (~3 PB raw) from 5M msg/sec × 1 KB; notes network/disk pressure. | Shows full arithmetic: 5 GB/s ingress, 10 GB/s inter-broker replication (RF=3), 25 GB/s consumer egress, ~9 PB replicated storage (~13 PB provisioned at 70% utilization), and derives realistic broker count from both disk capacity and NIC/disk throughput ceilings. |
| **API & Storage Internals** | 20% | Uses HTTP JSON per message and proposes a SQL/B-tree table with row deletes; says "save to disk" with no mechanics. | Defines binary/RPC produce and fetch APIs with topic, partition, and offset; explains append-only log files and basic retention. | Specifies batched binary TCP `ProduceRequest` (`required_acks`) and `FetchRequest` (`fetch_offset`, `max_wait_time`, High Watermark bound); details segmented append-only logs, sparse memory-mapped offset indexes, OS page cache, zero-copy `sendfile`, and retention vs compaction (with tombstones). |
| **Replication, Consensus & Failure Modes** | 25% | No replication plan or assumes leader crash is seamless; confuses metadata consensus with data replication. | Describes leader-follower replication and leader election on broker failure; mentions `acks=all` or replicas catching up. | Clearly separates data-plane ISR replication (leader epoch, High Watermark, `RF=3`, `min.insync.replicas=2`, unclean leader election trade-off) from control-plane Metadata Controller (KRaft Raft quorum); traces broker crash, network partition, and disk-full recovery without losing committed writes. |
| **Consumer Groups & Delivery Semantics** | 15% | Proposes broker-pushed delivery or per-message broker ack tracking; claims "exactly-once" without caveats. | Explains pull-based consumer groups, one-consumer-per-partition assignment, offset commits, and at-least-once delivery. | Details Group Coordinator, compacted offsets topic, cooperative sticky rebalancing vs eager pauses, idempotent producers (PID + sequence number), transactional EOS boundaries, and why external sinks still require consumer-side idempotency; addresses backpressure and catch-up read isolation. |
| **Trade-offs & Communication** | 15% | Jumps between components without structure; cannot defend design choices or discuss alternatives. | Presents a logical flow and explains at least two trade-offs (e.g., pull vs push, throughput vs latency via batching). | Drives the interview with clear time-boxing and diagrams; weighs log-centric vs message queue, coupled vs decoupled storage, ISR vs per-partition Raft, and batching (`linger.ms`) vs p99 latency; proactively surfaces hot keys and tiered storage as evolution paths. |

---

## Red Flags

- **Proposing a push model or SQL/B-tree backing store** for a 5M msg/sec commit log without recognizing random I/O and broker backpressure collapse.
- **Claiming strict global ordering** across a multi-partition topic, or failing to realize that partition count caps parallelism within a consumer group.
- **Confusing `acks=1` with zero data loss**, or enabling unclean leader election while simultaneously promising no committed data loss.
- **Claiming broker transactions alone give end-to-end exactly-once** into external databases or HTTP APIs.
- **Ignoring replication factor and read fan-out in sizing**, leading to a 10× underestimate of cluster disks and network bandwidth.
- **Treating consumer group rebalances or historical backfills as free**, with no awareness of stop-the-world pauses or OS page cache eviction.

---

## Green Flags

- **Anchors every architectural choice to numbers** (for example, showing 40 GB/s total cluster network bandwidth across ingress, replication, and fan-out to justify batching, compression, and zero-copy).
- **Explains the High Watermark invariant clearly**: consumers never read past the offset replicated to all ISR members, preventing dirty reads after leader failover.
- **Distinguishes control plane from data plane**: uses Raft (KRaft) for strongly consistent cluster metadata and dynamic ISR for high-throughput partition data.
- **Draws a crisp boundary for delivery semantics**: shows how PID + sequence numbers make retries safe, and why downstream sinks still need idempotency keys.
- **Proactively surfaces operational realities**: hot partition keys, per-tenant quotas, cooperative sticky rebalancing, tombstone retention in compacted topics, and tiered storage for long retention.

---

## Quick Calibration Guide

| Weighted Score (1.0 – 5.0) | Rating | Recommendation |
|---|---|---|
| **4.3 – 5.0** | Strong Hire | Deep command of storage internals, ISR/HW invariants, sizing math, and operational trade-offs |
| **3.4 – 4.2** | Hire | Solid end-to-end partitioned log design with minor gaps in edge cases or sizing |
| **2.5 – 3.3** | Lean No Hire | Understands high-level pub/sub concepts but weak on replication invariants, disk/network mechanics, or failure recovery |
| **1.0 – 2.4** | No Hire | Treats problem as a generic queue or CRUD database; misses core commit-log principles |

---

*Use this rubric alongside [STRONG-ANSWER](./STRONG-ANSWER.md) for calibration and [PITFALLS](./PITFALLS.md) to spot common failure modes.*
