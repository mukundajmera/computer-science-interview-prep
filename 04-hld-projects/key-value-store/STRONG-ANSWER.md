# Strong Answer: Key-Value Store

A complete, time-boxed model answer for a 45-minute Distributed Key-Value Store interview, walking in interview order from clarification and sizing arithmetic through API, data model, core design, deep dives, failure modes, and trade-offs.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Opening Framing (30 seconds)

> "I will design a leaderless, Dynamo-style key-value store that partitions data with consistent hashing and virtual nodes, replicates across three availability zones with per-request `N/R/W` tunable quorums, resolves concurrent writes with bounded vector clocks, and persists locally on an LSM-tree engine for high sequential write throughput."

---

## 1. Clarify Requirements and Scope (0–5 min)

### Questions to Confirm
1. **Payload limits:** Are keys small (`<= 256 B`) and values up to `1 MB` (with larger binary blobs stored in object storage)?
2. **Consistency model:** Should callers be able to tune consistency per request (`ONE`, `QUORUM`, `ALL`) rather than paying global linearizable consensus on every operation?
3. **Workload profile:** Confirm scenario scale — `8.64 billion` ops/day (`80%` reads, `20%` writes/deletes, `3x` peak burst) over `10 billion` logical keys averaging `1 KB`.
4. **Access pattern:** Point operations (`get`, `put`, `delete`) only; multi-key ACID transactions, SQL secondary indexes, and full-text search are out of scope.

### Locked Targets (Scenario Assumptions)
- **Functional:** `get(key)`, `put(key, value)` with optional `context` and `ttl_seconds`, `delete(key)` via versioned tombstone, per-request consistency (`ONE`, `QUORUM`, `ALL`).
- **Non-Functional:** `99.99%` availability; in-region `QUORUM` latency `p50 <= 5 ms`, `p99 <= 15 ms` (`p99 <= 8 ms` for `ONE`); `100,000` avg QPS (`300,000` peak QPS); `N = 3` replicas across `3` distinct AZs.

---

## 2. Back-of-Envelope Estimation (5–10 min)

Show the arithmetic step by step so every component size is justified:

```text
1) Traffic (8.64B ops/day, 80% reads / 20% writes, 3x peak burst):
   Avg total QPS   = 8.64 x 10^9 / 86,400 s         = 100,000 QPS
   Avg reads / s   = 100,000 x 0.80                  =  80,000 reads/s
   Avg writes / s  = 100,000 x 0.20                  =  20,000 writes/s
   Peak total QPS  = 100,000 x 3                     = 300,000 QPS
   Peak reads / s  =  80,000 x 3                     = 240,000 reads/s
   Peak writes / s =  20,000 x 3                     =  60,000 writes/s

2) Storage & Node Count (10B keys, avg 1 KB = 64 B key + 36 B metadata/VC + 900 B value):
   Raw logical dataset      = 10^10 x 1 KB           = 10 TB
   Replicated (N = 3)       = 10 TB x 3              = 30 TB
   LSM + Bloom overhead     = 30 TB x 1.3            = 39 TB
   Max 70% NVMe disk fill   = 39 TB / 0.70           = 55.7 TB -> provision 60 TB usable NVMe
   Storage nodes (2 TB/node)= 60 TB / 2 TB           = 30 nodes (10 nodes per AZ across 3 AZs)

3) Per-Node Peak Load Verification (30 nodes, N = 3, default R = 2, W = 2):
   Coordinator requests/node = 300,000 / 30          = 10,000 req/s/node
   Replica writes/node       = (60,000 x 3) / 30     =  6,000 writes/s/node (~6.0 MB/s WAL)
   Replica reads/node        = (240,000 x 3) / 30    = 24,000 reads/s/node
   Network I/O per node      = (24,000 + 6,000)x1 KB = 30 MB/s (~240 Mbps << 10 Gbps NIC)
   Cluster RAM (64 GB/node)  = 30 x 64 GB            = 1.92 TB (caches hot MemTables & SSTable blocks)

4) In-Region Latency Budget (N = 3, R = 2, W = 2):
   Client -> Coordinator                             = 1–2 ms
   Coordinator -> 3 replicas in parallel (2nd ack)   = 2–4 ms RTT
   Local LSM op (WAL+MemTable 1–3 ms; read <1–5 ms)  = 1–5 ms
   Vector-clock reconciliation + response            = ~1 ms
   Total                                             = p50 ~ 5 ms, p99 <= 15 ms
```

---

## 3. API Design (10–14 min)

Expose gRPC (primary low-latency binary transport) and HTTP/JSON REST to any peer coordinator node, with mTLS/API-key auth and per-tenant token-bucket rate limiting:

- **`GET /api/v1/kv/{key}?consistency=QUORUM`** -> `200 OK` with `values[]` (single resolved version, or sibling list if concurrent writes diverged) and opaque `context` (encoded vector clock). Returns `404` if absent or shadowed by an active tombstone.
- **`PUT /api/v1/kv/{key}`** (with `Idempotency-Key`, `value`, optional `context`, `consistency`, optional `ttl_seconds`) -> `200 OK` with updated `version`, `context`, `replicas_acked`, and `hinted_replicas`. Enforces `key <= 256 B` (`400`) and `value <= 1 MB` (`413`).
- **`DELETE /api/v1/kv/{key}?consistency=QUORUM`** (with `context`) -> `200 OK` with `deleted: true`, `tombstone_version`, and `replicas_acked`.
- **Errors:** `400` bad request, `404` not found/tombstoned, `409` conditional conflict, `413` payload `> 1 MB`, `429` rate limited, `503` `QUORUM_NOT_MET`.

---

## 4. Data Model and Local Storage Layout (14–18 min)

Each replica persists a `KVRecord` envelope in its local LSM-tree:

```text
KVRecord:
  key               BYTES(1..256)          PRIMARY KEY (sorted lexicographically in SSTables)
  value             BYTES(0..1 MB)         NULL when is_tombstone = true
  vector_clock      MAP<node_id, uint64>   Capped at 10 entries (prune oldest by timestamp)
  updated_at_ms     UINT64                 Physical timestamp (tie-breaker / TTL / VC pruning)
  is_tombstone      BOOL                   True for logical DELETE markers
  ttl_expires_at_ms UINT64                 0 = no TTL
  checksum          UINT32                 CRC32 integrity check
```

**Why LSM-Tree over B-Tree:** At `6,000` replica writes/s/node, converting random key updates into sequential **WAL** appends and in-memory **MemTable** (skip list / red-black tree) inserts eliminates random B-tree page splits. When a MemTable reaches `64 MB`, it freezes and flushes sequentially to an immutable **SSTable** (`4–16 KB` compressed blocks, in-RAM sparse index, per-SSTable **Bloom filter**). Background leveled compaction merges SSTables, drops overwritten versions and expired TTL entries, and purges tombstones only after `gc_grace_seconds = 7 days`.

---

## 5. Core Architecture (18–25 min)

Every node is a symmetric peer — no master node, no single point of failure.

```text
Client -> Peer Coordinator (any of 30 nodes)
            |-- Gossip Ring View (7,680 vnodes, AZ-aware preference list)
            |-- Parallel RPCs to N = 3 AZ-distinct replicas (Node 1, Node 2, Node 3)
            |      |-- Write: WAL append -> MemTable -> ack W replicas (Hint to Node 4 if sloppy)
            |      |-- Read:  MemTable -> Bloom filter -> Block cache / SSTable -> wait R -> Read Repair
            +-- Background: Per-vnode Merkle-tree Anti-Entropy (every 24 h)
```

- **Write path:** Coordinator looks up the `N = 3` AZ-distinct replicas on the consistent hash ring, increments its own entry in the key's vector clock, fans out `(key, value, vc)` in parallel, and returns `200 OK` once `W` replicas durably append to WAL + MemTable.
- **Read path:** Coordinator fans out `get(key)` to all `N = 3` replicas, waits for `R` responses, compares vector clocks, returns the dominating version (or all concurrent siblings for client merge), and issues **Read Repair** to any stale replica.

---

## 6. Deep Dives (25–35 min)

### 6.1 Consistent Hashing, Virtual Nodes, and AZ-Aware Placement
- Map keys and nodes onto a `128-bit` ring with `256` virtual nodes per physical node (`30 x 256 = 7,680` tokens).
- Adding `10` nodes (`30 -> 40`) moves only `~10/40 = 25%` of key ranges across all `30` existing nodes in parallel (throttled to protect live QPS), rather than remapping `~97.5%` under modulo hashing.
- Walking clockwise from `hash(key)`, the coordinator skips vnodes on already-selected physical hosts or AZs so the `N = 3` replicas always land on `3` distinct nodes in `3` distinct AZs.

### 6.2 Tunable Quorum Overlap Arithmetic (`N`, `R`, `W`)
Given replication factor `N = 3`:

| Mode | `(R, W)` | `R + W` vs `N` | Overlap Guarantee | Fault Tolerance |
|------|----------|----------------|-------------------|-----------------|
| `QUORUM` (default) | `(2, 2)` | `2 + 2 = 4 > 3` | At least `1` replica in every read quorum saw the latest strict write | Survives `1` node or `1` AZ outage |
| Write-fast | `(3, 1)` | `3 + 1 = 4 > 3` | Strong read overlap (`1` replica) | Writes survive `2` outages; reads fail on `1` outage |
| Read-fast | `(1, 3)` | `1 + 3 = 4 > 3` | Strong read overlap (`1` replica) | Reads survive `2` outages; writes fail on `1` outage |
| Eventual (`ONE`) | `(1, 1)` | `1 + 1 = 2 <= 3` | No guaranteed overlap (eventual convergence via read repair / anti-entropy) | Survives `2` simultaneous outages (`p99 <= 8 ms`) |

- **Strict vs sloppy nuance:** `R + W > N` guarantees overlap only under **strict quorum** (all `W` and `R` acks come from the `N = 3` primary replicas). Strict-consistency callers disallow sloppy quorum and enforce synchronous read repair on conflicting reads; if full linearizability (CAS or multi-key ACID) is needed, switch from leaderless quorums to Raft/Paxos per shard.

### 6.3 Conflict Resolution: Vector Clocks vs LWW vs Application Merge
- **Causality check:** Clock `B` dominates clock `A` iff every node counter in `B` is `>=` the corresponding counter in `A` (and strictly greater for at least one node). Dominating versions silently supersede older ones.
- **True concurrency:** If neither clock dominates (e.g., `[N1:2, N2:1]` vs `[N1:1, N2:2]` during a partition), `GET` returns both siblings; the client performs domain-specific **application merge** and writes back with the merged `context` (`[N1:2, N2:2]`).
- **Why not LWW by default:** Physical clock drift across `30` nodes causes LWW to silently drop concurrent updates. Bounding vector clocks to `10` entries (pruning oldest by timestamp) prevents metadata bloat without silent loss.

### 6.4 LSM Read Path, Tombstones, and Operational Safety
- **Fast reads:** MemTable -> per-SSTable **Bloom filters** (configured `1%` false-positive rate skips `~99%` of non-matching SSTables) -> in-RAM sparse index -> `64 GB` per-node block cache (`< 1 ms`) or single NVMe seek (`2–5 ms`).
- **Tombstones and delete visibility:** `DELETE` writes a versioned tombstone (`is_tombstone = true`). Reads stop at the tombstone and return `404`. Compaction retains tombstones for `gc_grace_seconds = 7 days` (well above the `24-hour` anti-entropy cadence), and nodes offline `> 7 days` are rebuilt cleanly so deleted keys never resurrect.
- **Operational controls:** Mitigate **compaction storms** via leveled compaction, compaction I/O throttling, and WAL I/O isolation. Mitigate **hot keys** via coordinator/client short-TTL caching, `R = 1` reads across all `3` replicas, key salting (`key#0..key#k`) for write-heavy keys, and per-tenant `429` rate limits.

---

## 7. Failure Modes and Multi-DC Replication (35–41 min)

1. **Transient replica failure (`< 3 hours`):** Under sloppy quorum, coordinator writes a hint (`target = Node 3`) to fallback `Node 4` (bounded to `3 hours` or `10 GB`). Once **gossip** (`1 s` heartbeats + **phi-accrual** detector `UP -> SUSPECT -> DOWN`) marks `Node 3` alive, `Node 4` replays hints in batches and deletes them on ack.
2. **Stale hot key:** **Read Repair** on `GET` pushes the dominating version to any lagging replica.
3. **Permanent disk loss or cold-key drift:** Per-vnode **Merkle trees** compare root hashes every `24 hours`, walking only mismatched subtrees and streaming exact divergent keys. Replacement nodes bootstrap SSTables from healthy peers before serving reads.
4. **Network partition:** Under strict `QUORUM` (`R = 2, W = 2`), the `2`-AZ majority continues serving while the `1`-AZ minority returns `503 QUORUM_NOT_MET` (preventing split-brain). Under `ONE` or sloppy quorum, both sides stay writable and reconcile via vector clocks + Merkle trees after heal.
5. **Multi-DC replication:** Replicate `N = 6` (`3` per region across `3` AZs). Default to `LOCAL_QUORUM` (`2` of `3` local replicas) to preserve `p99 <= 15 ms` with async batched WAN forwarding (one remote coordinator fans out locally), or `EACH_QUORUM` when callers explicitly accept assumed `40–100 ms` WAN RTT for cross-region durability.

---

## 8. Trade-offs and Wrap-Up (41–45 min)

| Decision | Chosen | Alternative | Why Chosen Now | Revisit Trigger |
|----------|--------|-------------|----------------|-----------------|
| Replication | Leaderless `N/R/W` quorum | Raft per shard | No leader-election pause; per-request consistency tuning | Need linearizable CAS or multi-key ACID |
| Conflict handling | Vector clocks + client merge | LWW (wall clock) | Zero silent lost updates under clock skew | Clients cannot implement sibling merge |
| Storage engine | LSM-Tree + Bloom filters | B-Tree | Sequential NVMe appends sustain `6,000` writes/s/node | Read-heavy workload exceeds RAM cache budget |
| Partitioning | Consistent hashing (`256` vnodes) | Range sharding | Uniform distribution + low rebalancing cost | Need lexicographical range scans (`SCAN k1..k2`) |

### Closing Summary (60 seconds)
> "To wrap up: we sized a `30`-node, `3`-AZ Dynamo-style key-value store for `100K` average (`300K` peak) QPS and `10 TB` raw (`60 TB` provisioned NVMe) storage. Consistent hashing with `256` vnodes per node and AZ-aware placement balances load and isolates zone failures; `N = 3, R = 2, W = 2` gives strict quorum overlap within `p99 <= 15 ms` while allowing per-request tuning down to `ONE`; vector clocks prevent silent LWW data loss; bounded hinted handoff, read repair, and per-vnode Merkle trees cover transient, hot, and permanent failures; and an LSM-tree with Bloom filters and `7-day` tombstones keeps both writes and deletes safe and fast."
