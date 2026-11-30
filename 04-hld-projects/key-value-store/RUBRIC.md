# Interview Rubric: Key-Value Store

A structured scoring rubric for evaluating Distributed Key-Value Store system design interviews across 7 weighted dimensions (scored 1 to 5), paired with concrete red flags, green flags, and hiring calibration bands.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Scoring Matrix

| Dimension | Weight | 1 (Poor) | 3 (Acceptable) | 5 (Strong) |
|-----------|--------|----------|----------------|------------|
| **1. Requirements & Capacity Sizing** | 15% | Skips clarifying questions and sizing math; ignores value size bounds, consistency needs, or disk headroom. | Clarifies `get`/`put`/`delete`, availability vs consistency, and derives rough QPS (`100K` avg) and raw/replicated storage (`10 TB` / `30 TB`). | Locks scope (`<= 1 MB` values, tunable consistency, non-goals), derives peak QPS (`300K`), per-node load (`24K` reads/s, `6K` writes/s), `60 TB` NVMe with LSM/fill headroom (`30` nodes across `3` AZs), and ties numbers directly to design choices. |
| **2. Data Partitioning (Consistent Hashing & Vnodes)** | 15% | Uses `hash(key) % N` modulo sharding or a single database node; cannot explain rebalancing when nodes join or leave. | Identifies consistent hashing on a ring and mentions virtual nodes to smooth skew and reduce key movement during scaling. | Details `128-bit` ring with `256` vnodes/node (`7,680` tokens), AZ-aware preference list spanning `3` distinct physical hosts/AZs, parallel recovery across surviving peers, and throttled SSTable streaming on rebalance; contrasts with range sharding. |
| **3. Replication & Quorum Arithmetic (`N/R/W`)** | 15% | Cannot define `N`, `R`, `W` or claims `R = 1, W = 1` gives strong consistency; ignores latency vs availability trade-offs. | Explains `N = 3` replication and `R + W > N` overlap (e.g., `R = 2, W = 2` gives `4 > 3`) plus per-request consistency tuning (`ONE`, `QUORUM`, `ALL`). | Shows full quorum overlap math, contrasts strict vs sloppy quorum (explaining why sloppy quorum breaks strict overlap), notes partial-write edge cases requiring synchronous read repair, and extends to multi-DC (`LOCAL_QUORUM` vs `EACH_QUORUM`). |
| **4. Conflict Resolution & Causality** | 15% | Ignores concurrent writes under partitions or assumes wall-clock timestamps are globally synchronized. | Explains vector clocks for tracking causality and contrasts them with Last-Write-Wins (LWW) clock-skew data loss. | Traces causal dominance vs concurrent siblings on `GET` (`context` token + client/application merge), specifies vector clock pruning (`10`-entry cap by timestamp) to prevent unbounded metadata growth, and compares vector clocks, LWW, and CRDTs. |
| **5. Failure Handling & Anti-Entropy** | 15% | Has no recovery story beyond "restart the node" or assumes hinted handoff handles permanent disk loss. | Describes hinted handoff for transient outages, read repair on `GET`, and gossip heartbeats for membership. | Cleanly separates all four mechanisms: gossip with phi-accrual detector (`UP -> SUSPECT -> DOWN`), bounded hinted handoff (`3 h` / `10 GB`), read repair for hot keys, and per-vnode Merkle-tree anti-entropy (`24 h` cadence) for cold keys and permanent failures. |
| **6. Local Storage Engine (LSM-Tree & Tombstones)** | 15% | Treats node storage as an abstract hash map in RAM or cannot explain how writes survive crashes or how deletes work. | Describes LSM write path (WAL + MemTable + SSTables) and mentions Bloom filters and compaction at a high level. | Walks through WAL durability, `64 MB` MemTable flush, immutable SSTables (`4–16 KB` blocks, sparse index, Bloom filters), LSM vs B-Tree trade-offs, versioned tombstones with `gc_grace_seconds = 7 days` to prevent resurrection, and compaction-storm mitigation. |
| **7. Operations, Trade-offs & Communication** | 10% | Names technologies without justification; ignores hot keys, compaction storms, or multi-DC latency; disorganized delivery. | Articulates 2–3 core trade-offs (AP vs CP, LSM vs B-Tree, LWW vs vector clocks) and suggests basic caching for hot keys. | Proactively addresses hot keys (coordinator cache, `R = 1`, key salting, rate limiting), operational hazards (rebalancing I/O caps, compaction storms), explicit revisit triggers, and `v1 -> v2 -> v3` evolution with clear, time-boxed pacing. |

---

## Red Flags (Strong No-Hire / Down-Level Signals)

- **Modulo sharding (`hash(key) % N`)** proposed for a dynamically scaling cluster without recognizing full-cluster data movement on node changes.
- **Claiming `R + W > N` guarantees linearizability** even with sloppy quorum enabled, or failing to check the `R + W > N` inequality correctly.
- **Assuming wall clocks are synchronized** across distributed nodes and ignoring silent lost updates under LWW.
- **Relying solely on hinted handoff** with no anti-entropy mechanism (Merkle trees) for permanent failures or cold keys.
- **Immediate physical deletion** on `DELETE` without tombstones or `gc_grace_seconds`, allowing offline replicas to resurrect deleted data.
- **Ignoring read amplification** on LSM-trees (no Bloom filters, sparse index, or block cache) while promising `p99 <= 15 ms`.
- **Single-point-of-failure coordinator or health monitor** contradicting the leaderless, `99.99%`-availability goal.

---

## Green Flags (Strong Hire / Senior-to-Staff Signals)

- **Derives hardware from first principles:** Explicitly computes `30 TB` replicated -> `60 TB` provisioned NVMe (`1.3x` LSM overhead `/ 0.70` fill) -> `30` nodes (`10`/AZ) and verifies per-node read/write/NIC budgets.
- **Separates transient vs permanent failures:** Maps `3-hour` bounded hinted handoff to transient blips, read repair to hot keys, and per-vnode Merkle trees (`24 h` cadence) to cold keys and permanent disk loss.
- **Catches subtle correctness edge cases:** Explains vector clock pruning (`10` entries), tombstone resurrection (`gc_grace_seconds = 7 days` + quarantining long-offline nodes), and why sloppy quorum violates strict `R + W > N` overlap.
- **Thinks like an operator:** Proactively brings up compaction storms (leveled compaction + I/O throttling + WAL isolation), throttled vnode rebalancing, phi-accrual gossip tuning, and hot-key salting/caching.
- **Articulates clear revisit triggers:** Knows exactly when this leaderless Dynamo design loses and when to switch to Raft/Paxos (linearizable CAS/transactions), B-Tree (read-heavy large working sets), or fixed range sharding (range scans).

---

## Quick Calibration Guide

Compute the weighted score (`sum(dimension_score x weight)`, max `5.0`):

| Weighted Score | Level Signal | Recommendation |
|----------------|--------------|----------------|
| **4.3 – 5.0** | Staff / Strong Senior | 🟢 **Strong Hire** — Deep mastery from distributed ring down to NVMe LSM internals and operations |
| **3.4 – 4.2** | Senior / Strong Mid | 🟡 **Hire** — Solid end-to-end architecture and quorum math with minor gaps in operational depth |
| **2.5 – 3.3** | Mid / Borderline | 🟠 **Lean No Hire** — Covers basic consistent hashing and replication but misses causality, tombstones, or LSM read/write mechanics |
| **1.0 – 2.4** | Below Bar | 🔴 **No Hire** — Fundamental gaps in partitioning, quorum consistency, or failure recovery |

---

*Pair this rubric with [STRONG-ANSWER.md](./STRONG-ANSWER.md) for a calibrated worked example and [PITFALLS.md](./PITFALLS.md) to diagnose common failure modes.*
