# Comparison: Key-Value Store Technologies

How a Dynamo-style leaderless key-value store compares against real-world alternatives across replication architecture, storage engine internals, and conflict-resolution strategies — including when each option wins and when it loses.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Distributed Key-Value Store Architectures

The core architectural choice in a key-value store interview is whether to use a **leaderless quorum ring** (Dynamo-style), a **consensus-backed partitioned store** (Raft/Paxos per shard), or an **in-memory sharded primary-replica cluster**.

| Feature | Dynamo (Leaderless Quorum) | Apache Cassandra | Riak KV | Redis Cluster | Raft-Backed KV (etcd / TiKV-style) |
|---------|----------------------------|------------------|---------|---------------|------------------------------------|
| **Architecture** | Leaderless ring (consistent hashing + vnodes) | Leaderless ring (consistent hashing + vnodes) | Leaderless ring (consistent hashing + vnodes) | Hash-slot sharding (`16,384` slots), primary-replica per shard | Sharded Raft consensus groups (leader per shard) |
| **Consistency** | Tunable per request (`N/R/W`, strict or sloppy quorum) | Tunable per request (`ONE`, `LOCAL_QUORUM`, `QUORUM`, `ALL`) | Tunable per request (`N/R/W`) | Strong on single-key writes to primary; async replication to replicas (stale reads/failover window) | Linearizable (strong consistency via Raft log) |
| **Conflict Resolution** | Vector clocks + client/application merge | Last-Write-Wins (LWW) by client/coordinator timestamp; lightweight transactions via Paxos | Dotted Version Vectors (DVV) + CRDTs | Single primary serializes writes (last write wins after async failover) | Single Raft leader serializes all writes (no divergence) |
| **Storage Engine** | Pluggable (LSM or B-tree) | LSM-tree (commit log + MemTable + SSTables) | Pluggable (Bitcask / LevelDB LSM) | In-memory (optional RDB snapshot / AOF log) | LSM-tree (e.g., RocksDB) or B+ tree + Raft WAL |
| **Write Availability Under Partition** | Very high (writes succeed on any `W` nodes or via sloppy quorum) | Very high (writes succeed on any `W` nodes or via hinted handoff) | Very high (always-writable with sloppy quorum) | Minority partition loses primary; brief failover pause on primary crash | Minority partition cannot elect leader or commit writes |
| **Primary Failure Recovery** | Hinted handoff + read repair + Merkle-tree anti-entropy | Hinted handoff + read repair + Merkle-tree nodetool repair | Hinted handoff + read repair + Active Anti-Entropy (AAE) | Sentinel/Cluster failover promotes replica (possible data loss on async lag) | Raft leader election + log catch-up / snapshot transfer |
| **Best Fit** | High-availability, write-heavy KV (`100K+` QPS) with tunable consistency | High-throughput time-series, session, and wide-column KV workloads | Always-writable KV with CRDT/sibling semantics | Sub-millisecond caching, leaderboards, ephemeral hot datasets fitting in RAM | Coordination metadata, locks, config stores, financial ledgers needing strict linearizability |

### Recommendation for This Problem
Choose a **Dynamo-style leaderless quorum store backed by an LSM-tree engine** (consistent with [DESIGN.md](./DESIGN.md): `30` nodes, `256` vnodes/node, `N = 3`, default `R = 2, W = 2`, vector clocks, hinted handoff, and Merkle-tree anti-entropy). It directly satisfies `99.99%` availability, `p99 <= 15 ms` latency, `300,000` peak QPS, `10 TB` raw (`60 TB` provisioned NVMe) storage, and per-request tunable consistency without a leader-election bottleneck.

### When Each Alternative Loses
- **Dynamo-style leaderless quorum loses when:** You need strict linearizability (compare-and-swap, distributed locks, unique constraints), multi-key ACID transactions, or secondary-index joins. Sloppy quorum and concurrent writes push merge complexity onto clients, and multi-key atomicity is unsupported.
- **Apache Cassandra loses when:** Your workload cannot tolerate silent lost updates under LWW clock skew, or when heavy delete/update churn creates dense tombstone scans that degrade read latency.
- **Riak KV loses when:** You need range queries, complex relational modeling, or strict single-copy serializability without sibling-management logic in application code.
- **Redis Cluster loses when:** The dataset (`10 TB` raw / `30 TB` replicated) exceeds cost-effective RAM budgets, or when strict durability on every write is mandatory (async primary-to-replica replication can drop acknowledged writes during an ungraceful primary failover).
- **Raft-backed KV (etcd / TiKV-style) loses when:** You require always-writable availability across network partitions or multi-region active-active writes without paying assumed cross-region consensus RTT (`40–100 ms+`) on every mutation.

---

## 2. Local Storage Engine: LSM-Tree vs B-Tree

| Dimension | LSM-Tree (Chosen) | B-Tree / B+ Tree |
|-----------|-------------------|------------------|
| **Write path** | Sequential WAL append + in-memory MemTable insert + async SSTable flush | WAL append + in-place random `4–16 KB` page updates on disk |
| **Write amplification** | Low on foreground path; higher in background during compaction | Higher random I/O and page splits on foreground write path |
| **Read path** | MemTable -> Bloom filters -> multiple SSTable levels (higher read amplification) | Single root-to-leaf tree traversal (`O(log_B N)`, predictable disk seeks) |
| **Space amplification** | Overwritten versions and tombstones linger until compaction | Compact in-place updates, though partially filled pages cause internal fragmentation |
| **Deletes** | Appends versioned tombstones; reclaimed only after `gc_grace_seconds` (`7 days`) | In-place page removal (still needs logical tombstones if replicated leaderlessly) |
| **Operational risk** | Compaction storms can spike tail latency (`p99`) if I/O is unthrottled | Dirty-page flush spikes and lock contention on hot leaf pages |

### When Each Loses
- **LSM-Tree loses when:** The workload is overwhelmingly point-read heavy with low cache hit rates (large working set exceeding RAM) and strict read tail-latency budgets, where checking multiple SSTable levels hurts despite Bloom filters.
- **B-Tree loses when:** Sustaining high random write rates (`6,000` replica writes/s/node in our scenario) on NVMe/SSD causes write stalls, page splits, and flash wear.

---

## 3. Conflict Resolution Strategies

| Strategy | Mechanism | Strengths | When It Loses |
|----------|-----------|-----------|---------------|
| **Vector Clocks + Application Merge (Chosen)** | Tracks `(node_id, counter)` per replica; detects causal dominance vs true concurrency and returns siblings to client | Zero silent data loss under partitions or clock skew; exact causality tracking | Fails when clients cannot implement domain merge logic, or when unbounded client IDs cause clock growth without pruning (capped at `10` entries in [DESIGN.md](./DESIGN.md)) |
| **Last-Write-Wins (LWW)** | Compares physical timestamps (`updated_at_ms`); highest timestamp overwrites | Zero client complexity; fixed metadata size; no sibling lists | Silently drops concurrent writes whenever NTP clock drift exceeds write spacing; unsafe for counters, carts, or financial state |
| **CRDTs (Conflict-Free Replicated Data Types)** | Restricts values to mathematically convergent types (e.g., G-Counter, OR-Set, LWW-Element-Set) | Automatic, deterministic, lossless server-side convergence with no client merge step | Loses for arbitrary opaque binary payloads (`up to 1 MB` blobs) where no generic algebraic merge rule exists |

---

## 4. Partitioning: Consistent Hashing with Vnodes vs Fixed Range Sharding

| Strategy | Key Distribution | Scaling / Rebalancing | When It Loses |
|----------|------------------|-----------------------|---------------|
| **Consistent Hashing + `256` Vnodes (Chosen)** | Uniform across `7,680` tokens (`30` nodes) | Adding/removing a node moves only `~1/N` of keys across all peers in parallel | Loses when the workload requires efficient lexicographical range scans (`SCAN k1..k2`), because adjacent keys scatter across random nodes |
| **Fixed Range Sharding** | Contiguous key ranges per shard | Requires splitting hot ranges and migrating full shards | Loses on sequential keys (timestamps, auto-increment IDs) where all writes hammer the single rightmost range |

## Beginner vs Staff

### Beginner
- Reaches for one familiar store, or for `N = 3, R = 2, W = 2` as a rule, without tying the choice to a failure the product must survive.
- Treats last-write-wins as a harmless default for conflicts.

### Staff
- Starts from the availability and consistency the product needs under a partition, then picks leaderless quorum or per-shard consensus to match.
- Explains what `R + W > N` does and does not buy, including sloppy quorum, and which reads need a stronger tool.
- Names the operational cost of the choice: compaction pressure, tombstone retention, repair cadence and vector clock growth.

---

*See [DESIGN.md](./DESIGN.md) for the full architecture and [Storage Engine Internals](../../03-hld-concepts/storage-engine-internals/THEORY.md) for deeper LSM vs B-Tree analysis.*
