# Pitfalls: Key-Value Store

The most common mistakes candidates make when designing a Dynamo-style distributed key-value store, why each breaks down at scale, and the stronger design pattern interviewers expect.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## 1. Ignoring Vector Clock Growth

- **Pitfall**: Keying vector clocks by client IDs or allowing `(node_id, counter)` maps to grow indefinitely over a key's lifetime.
- **Why it hurts**: With millions of clients or frequent node churn, the vector clock metadata balloons past the `36 B` metadata budget and can rival or exceed the `1 KB` average record size, bloating RAM, network traffic, and SSTables.
- **Better**: Key vector clocks by coordinator storage node IDs (bounded to the `30`-node cluster), cap each clock at `10` entries as in [DESIGN.md](./DESIGN.md), and prune the oldest entry by `updated_at_ms` when the cap is reached (accepting rare, harmless false siblings rather than unbounded growth).

## 2. Assuming Hinted Handoff Is Enough for Durability

- **Pitfall**: Relying solely on hinted handoff to keep replicas synchronized across all failure scenarios.
- **Why it hurts**: Hinted handoff only masks short, transient outages (bounded to `3 hours` or `10 GB` per fallback node). If a replica suffers permanent disk loss, stays offline past the hint window, or the fallback node itself crashes before replaying hints, cold keys silently drift out of sync forever because read repair never touches unread keys.
- **Better**: Pair hinted handoff (transient outages) with **Read Repair** (hot keys on `GET`) and periodic background **Anti-Entropy using per-vnode Merkle trees** (every `24 hours`) to detect and stream divergent cold keys with minimal bandwidth.

## 3. Silent Data Loss from Last-Write-Wins (LWW)

- **Pitfall**: Defaulting to Last-Write-Wins using physical wall-clock timestamps (`updated_at_ms`) without acknowledging clock skew or concurrent write loss.
- **Why it hurts**: NTP drift across `30` nodes means a write that happened later in real time can carry an earlier timestamp and be silently discarded, corrupting shopping carts, counters, or user preferences during network partitions.
- **Better**: Use **vector clocks** to distinguish causal dominance from true concurrency and return sibling versions for application merge (or CRDTs for structured data), reserving LWW explicitly for workloads where silent overwrite is acceptable.

## 4. Treating `R + W > N` as Linearizability Under Sloppy Quorum

- **Pitfall**: Stating that `N = 3, R = 2, W = 2` (`R + W = 4 > 3`) guarantees strong consistency even while enabling sloppy quorum and hinted handoff.
- **Why it hurts**: Under sloppy quorum, a write can succeed on `1` primary replica (`Node 1`) plus `1` fallback node (`Node 4` holding a hint for `Node 3`). A subsequent read hitting `{Node 2, Node 3}` does not overlap `{Node 1, Node 4}` and returns stale data; even under strict quorum, an incomplete write that fails `W = 2` after hitting `Node 1` can be exposed inconsistently unless reads synchronously repair.
- **Better**: Explain the exact quorum overlap condition (`R + W > N` under **strict quorum** only), disallow sloppy quorum for strict-consistency callers (returning `503 QUORUM_NOT_MET`), and pair strict quorum with synchronous read repair or escalate to Raft/Paxos if true linearizability is required.

## 5. Partitioning with Modulo Hashing or Single-Token Ring Placement

- **Pitfall**: Mapping keys with `hash(key) % num_nodes` or placing each of the `30` physical nodes at a single point on a consistent hash ring.
- **Why it hurts**: Modulo hashing remaps nearly all `10 billion` keys (`30 TB` replicated) whenever a single node joins or leaves. Single-token consistent hashing avoids mass movement but creates severe key-range skew (`2x–3x` load imbalance) and concentrates all recovery streaming onto one clockwise neighbor.
- **Better**: Use a `128-bit` consistent hash ring with `256` virtual nodes per physical node (`7,680` tokens across `30` nodes) to keep storage and QPS balanced and parallelize failure recovery across all `29` surviving peers.

## 6. Ignoring AZ-Aware Replica Placement

- **Pitfall**: Selecting the `N = 3` replicas by blindly picking the next `3` clockwise tokens on the hash ring.
- **Why it hurts**: Adjacent vnodes on the ring can belong to the same physical machine or to two machines inside the same Availability Zone, so a single rack or AZ outage destroys `2` or `3` replicas at once and breaks `QUORUM` (`W = 2, R = 2`).
- **Better**: Build an **AZ-aware preference list** that walks clockwise from `hash(key)` while skipping any vnode hosted on an already-selected physical node or AZ, ensuring the `N = 3` replicas always land on `3` distinct hosts in `3` distinct AZs.

## 7. Premature Tombstone Purging (Deleted-Key Resurrection)

- **Pitfall**: Physically deleting keys immediately on `DELETE` or compacting away tombstones as soon as an SSTable merges.
- **Why it hurts**: If `Node 3` is offline during a `DELETE` and `Node 1` and `Node 2` purge the tombstone before `Node 3` comes back, `Node 3` still holds the old live record and resurrects the deleted key across the cluster during anti-entropy repair.
- **Better**: Write a versioned tombstone (`is_tombstone = true`), retain it for `gc_grace_seconds = 7 days` (longer than the `24-hour` Merkle-tree repair cycle), and quarantine/rebuild any node offline longer than `7 days` instead of letting it rejoin with stale SSTables.

## 8. Neglecting Hot Keys Under Uniform Hash Partitioning

- **Pitfall**: Assuming consistent hashing with `256` vnodes eliminates hot spots.
- **Why it hurts**: Hashing spreads *keys* evenly, not *traffic* evenly. A single viral key still hashes to one token and hammers the same `N = 3` replicas, saturating their CPU and NIC while the other `27` nodes sit idle.
- **Better**: Add a layered hot-key defense: short-TTL in-memory caching on coordinators or clients for read-heavy hot keys, `R = 1` reads across all `3` replicas, key salting (`key#0..key#k`) for write-heavy keys, and per-tenant rate limiting (`429`).

## 9. Overlooking LSM Read Amplification and Compaction Storms

- **Pitfall**: Choosing an LSM-tree for fast writes without explaining how reads stay under `p99 <= 15 ms` or how background compaction is controlled.
- **Why it hurts**: Without per-SSTable Bloom filters and a sparse index, point reads scan multiple SSTables on disk, blowing past the latency budget. Without compaction throttling, simultaneous major compactions saturate NVMe IOPS, starve foreground reads, and delay gossip heartbeats into false `DOWN` flips.
- **Better**: Include per-SSTable **Bloom filters**, an in-RAM sparse index, `64 GB` per-node block cache, **leveled compaction** with I/O rate limits, and WAL I/O isolation.

## 10. Using Static Heartbeat Timeouts Instead of Phi-Accrual Gossip

- **Pitfall**: Relying on a central health-check server or a rigid fixed timeout (e.g., `2 s` missed heartbeat = dead node) to manage cluster membership.
- **Why it hurts**: A central health server reintroduces a single point of failure, while a rigid timeout triggers false-positive node evictions and massive rebalancing storms during brief GC pauses or network jitter.
- **Better**: Use peer-to-peer **gossip** (`1 s` heartbeat counter exchange) with a **phi-accrual failure detector** (`UP -> SUSPECT -> DOWN`) that adapts to observed network variance, routing around `SUSPECT` peers via bounded hinted handoff while reserving ring replacement for confirmed permanent failures.

## 11. Ignoring Multi-DC Cross-Region RTT on Quorum Calls

- **Pitfall**: Spreading `N = 3` replicas across three continents and running global `QUORUM` on every request while still claiming `p99 <= 15 ms`.
- **Why it hurts**: Assumed cross-region WAN RTT (`40–100 ms+`) makes a global quorum physically impossible within a `15 ms` latency SLA.
- **Better**: Keep `N = 3` across `3` AZs within a region for `p99 <= 15 ms`, or replicate `N = 6` (`3` per region) and default to `LOCAL_QUORUM` with asynchronous cross-region forwarding, offering `EACH_QUORUM` only for callers that explicitly accept WAN latency.

## 12. Skipping Disk Headroom and Write-Path Overhead in Sizing

- **Pitfall**: Sizing cluster storage strictly to raw data size (`10 TB`) or replicated size (`30 TB`) without LSM compaction and disk-fill headroom.
- **Why it hurts**: LSM compaction temporarily duplicates SSTables during merges, and running NVMe disks above `70%` capacity causes severe SSD write amplification, compaction stalls, and out-of-disk outages.
- **Better**: Multiply replicated size by compaction/Bloom overhead (`1.3x`) and divide by max disk utilization (`0.70`): `30 TB x 1.3 / 0.70 = 55.7 TB -> 60 TB` usable NVMe (`30` nodes x `2 TB`).

---

## Quick checklist

- [ ] Did I show the capacity arithmetic from `8.64B` daily ops and `10B` keys all the way to `30` nodes and `60 TB` NVMe?
- [ ] Did I use consistent hashing with virtual nodes (`256`/node) and an AZ-aware preference list across `3` distinct AZs?
- [ ] Did I state the `R + W > N` quorum overlap math and clarify that sloppy quorum breaks strict overlap?
- [ ] Did I contrast vector clocks + application merge against LWW clock-skew data loss and bound clock growth (`10` entries)?
- [ ] Did I separate transient failure handling (bounded hinted handoff) from hot-key sync (read repair) and permanent/cold-key sync (per-vnode Merkle trees)?
- [ ] Did I explain gossip membership with a phi-accrual failure detector (`UP -> SUSPECT -> DOWN`)?
- [ ] Did I walk through the LSM write path (WAL -> MemTable -> SSTable -> compaction), Bloom filters on the read path, and why LSM beats B-Tree for `6,000` replica writes/s/node?
- [ ] Did I explain versioned tombstones, `gc_grace_seconds = 7 days`, and why nodes offline longer than `7 days` must be rebuilt to prevent resurrection?
- [ ] Did I address hot keys (coordinator/client cache, `R = 1`, key salting, rate limiting) and operational risks (rebalancing throttling, compaction storms)?
- [ ] Did I explain multi-DC replication (`LOCAL_QUORUM` vs `EACH_QUORUM`) and its latency trade-off?
