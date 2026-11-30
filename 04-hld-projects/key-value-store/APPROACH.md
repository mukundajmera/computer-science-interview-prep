# Approach: Dynamo-Style Key-Value Store

A time-boxed, step-by-step walk-through for designing a distributed, highly available, and tunable key-value store in a 45-minute system design interview.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Time Allocation (45-Minute Interview)

| Step | Time Box | Goal |
|------|----------|------|
| 1. Requirements & Scope | 0–5 min | Lock down API operations, consistency model, value size limits, and non-goals |
| 2. Back-of-Envelope Sizing | 5–10 min | Turn traffic and dataset assumptions into node count, RAM, disk, and network budgets |
| 3. API & Record Model | 10–16 min | Define `get`, `put`, `delete`, consistency flags, causal `context`, and tombstone layout |
| 4. High-Level Architecture | 16–24 min | Walk through the peer-to-peer ring, coordinator role, read path, and write path |
| 5. Core Deep Dives | 24–36 min | Partitioning (vnodes), `N/R/W` quorums, conflict resolution, failure recovery, and LSM internals |
| 6. Operations, Multi-DC & Hot Keys | 36–41 min | Address rebalancing, compaction storms, hot keys, and cross-region replication |
| 7. Trade-offs & Evolution | 41–45 min | Summarize key choices, revisit triggers, and `v1 -> v2 -> v3` progression |

---

## Step 1: Requirements Clarification (0–5 min)

Start by confirming the core contract before drawing boxes. We adopt a Dynamo-style leaderless architecture to prioritize high availability, incremental horizontal scalability, and per-request tunable consistency.

### Clarifying Questions to Ask
1. **Payload bounds:** What are the average and maximum key and value sizes? (Assume avg `1 KB`, max key `256 B`, max value `1 MB`; larger blobs belong in object storage.)
2. **Consistency expectation:** Do callers need strict linearizability on every key, or tunable per-request consistency (`ONE`, `QUORUM`, `ALL`)?
3. **Workload mix:** What is the read/write split and peak burst factor? (Scenario assumption: `80%` reads, `20%` writes/deletes, `3x` peak burst.)
4. **Access patterns:** Point lookups only (`get`/`put`/`delete`), or do we need range scans, secondary indexes, or multi-key transactions?
5. **Failure tolerance:** Must the cluster survive single-node and full Availability Zone (AZ) outages without downtime?

### Scope Alignment
- **Functional:** `get(key)`, `put(key, value)`, `delete(key)` (versioned tombstone), per-request consistency level (`ONE`, `QUORUM`, `ALL`), optional `ttl_seconds`.
- **Non-Functional (scenario assumptions):** `99.99%` availability, `p50 <= 5 ms` and `p99 <= 15 ms` for in-region `QUORUM` (`p99 <= 8 ms` for `ONE`), `100,000` avg QPS (`300,000` peak QPS), `N = 3` replicas across `3` distinct AZs.
- **Explicit Out of Scope:** Multi-key ACID transactions, SQL secondary indexes, full-text search, and streaming blobs `> 1 MB`.

---

## Step 2: Back-of-Envelope Estimation (5–10 min)

Derive concrete hardware numbers from the scenario assumptions in [DESIGN.md](./DESIGN.md) so every downstream architectural decision is grounded in arithmetic.

```text
Traffic (scenario assumption: 8.64B ops/day, 80% reads / 20% writes, 3x peak):
- Avg total QPS:      8.64 x 10^9 / 86,400 s = 100,000 QPS
- Avg read / write:   80,000 read QPS / 20,000 write QPS
- Peak total QPS:     100,000 x 3 = 300,000 QPS (240,000 read / 60,000 write)

Storage (scenario assumption: 10B keys, avg 1 KB record = 64 B key + 36 B meta + 900 B value):
- Raw logical size:   10^10 x 1 KB = 10 TB
- Replicated (N = 3): 10 TB x 3 = 30 TB
- Provisioned NVMe:   30 TB x 1.3 (LSM compaction/Bloom overhead) / 0.70 (max 70% fill)
                    = 55.7 TB -> round up to 60 TB usable NVMe
- Cluster size:       60 TB / 2 TB usable NVMe per node = 30 storage nodes (10 nodes/AZ across 3 AZs)

Per-Node Peak Load (30 nodes, N = 3, default R = 2, W = 2):
- Coordinator load:   300,000 / 30 = 10,000 client req/s/node
- Replica writes:     (60,000 x 3) / 30 = 6,000 replica writes/s/node (~6.0 MB/s sequential WAL)
- Replica reads:      (240,000 x 3) / 30 = 24,000 replica reads/s/node
- Network I/O:        (24,000 + 6,000) x 1 KB = 30 MB/s (~240 Mbps << 10 Gbps NIC)
```

**Design signal from the math:** `10 TB` raw (`30 TB` replicated) will not fit on one machine, so partitioning is mandatory. `6,000` replica writes/s/node favor an append-only LSM-tree over random in-place B-tree page updates, while `64 GB` RAM per node (`1.92 TB` cluster RAM) plus per-SSTable Bloom filters keep `24,000` reads/s/node within the `p99 <= 15 ms` budget.

---

## Step 3: API and Data Model (10–16 min)

### API Contract
Expose gRPC (primary binary transport) and HTTP/JSON REST to any peer coordinator node:
- `GET /api/v1/kv/{key}?consistency=QUORUM` -> returns `values[]` (one resolved value, or sibling versions if concurrent writes diverged) plus opaque `context` (encoded vector clock). Returns `404` if missing or shadowed by an active tombstone.
- `PUT /api/v1/kv/{key}` -> accepts `value`, optional causal `context`, `consistency`, optional `ttl_seconds`, and `Idempotency-Key`. Returns updated `version`, `context`, `replicas_acked`, and `hinted_replicas`. Enforces `<= 256 B` key (`400`) and `<= 1 MB` value (`413`).
- `DELETE /api/v1/kv/{key}?consistency=QUORUM` -> writes a versioned tombstone carrying the client's `context` rather than physically erasing bytes immediately.
- **Error semantics:** `400` bad input, `404` missing/tombstoned, `409` conditional version mismatch, `413` payload `> 1 MB`, `429` tenant rate limit, `503` `QUORUM_NOT_MET`.

### Record Layout
Each replica stores a `KVRecord` envelope containing `key`, `value` (`NULL` for tombstones), `vector_clock` (`MAP<node_id, uint64>`), `updated_at_ms`, `is_tombstone`, `ttl_expires_at_ms`, and CRC32 `checksum`.

---

## Step 4: High-Level Architecture (16–24 min)

Explain the leaderless peer-to-peer topology and trace both paths end to end:

1. **Stateless Peer Coordinator:** Any of the `30` nodes can act as coordinator for a request. It hashes `key` onto the ring, picks the `N = 3` AZ-distinct preference list, fans out replica RPCs in parallel, and waits for `R` or `W` acknowledgments.
2. **Write Path (`put` / `delete`):** Coordinator increments its entry in the key's vector clock, dispatches `(key, value, vector_clock)` to all `N = 3` replicas, and returns success once `W` replicas durably append to their WAL and insert into their MemTable. If a primary replica is down and sloppy quorum is allowed, the coordinator writes a hint to the next healthy node (`Node 4`).
3. **Read Path (`get`):** Coordinator queries all `N = 3` replicas in parallel (or reads data from `R` and digests from the rest), waits for `R` responses, compares vector clocks, returns the dominating version (or sibling list if concurrent), and triggers **Read Repair** on any stale replica.

---

## Step 5: Core Deep Dives (24–36 min)

Anchor your deep dive on the seven core abstractions of a Dynamo-style store:

### 5.1 Data Partitioning: Consistent Hashing with Virtual Nodes
- Hash keys and node tokens into a `128-bit` ring. Assign `256` virtual nodes (vnodes) per physical node (`30 x 256 = 7,680` tokens).
- **Why vnodes:** Smooths key-range skew across nodes, supports heterogeneous hardware by assigning proportional vnode counts, and splits recovery/rebalancing bandwidth across all `29` surviving peers instead of hammering a single neighbor.
- **AZ-aware preference list:** Walk clockwise from `hash(key)`, skipping vnodes hosted on an already-chosen physical node or AZ, so the `N = 3` replicas always span `3` distinct nodes in `3` distinct AZs.
- See [Consistent Hashing](../../03-hld-concepts/consistent-hashing/THEORY.md).

### 5.2 Replication and Tunable Quorum (`N`, `R`, `W`)
- Every key is replicated to `N` nodes. Clients select consistency per request:
  - **Strong quorum overlap (`R + W > N`):** With `N = 3, R = 2, W = 2`, `R + W = 4 > 3`. By the pigeonhole principle, any read quorum of `2` replicas intersects any write quorum of `2` replicas on at least `1` node holding the latest write, while still tolerating `1` node or AZ failure.
  - **Write-optimized (`N = 3, W = 1, R = 3`):** Fast writes (`p99 <= 8 ms`), but any single replica outage blocks reads.
  - **Read-optimized (`N = 3, R = 1, W = 3`):** Fast reads (`p99 <= 8 ms`), but any single replica outage blocks writes.
  - **Eventual (`R + W <= N`, e.g., `R = 1, W = 1`):** Lowest latency and survives `2` simultaneous node failures, at the cost of potentially stale reads until read repair or anti-entropy converges.
- **Important nuance:** `R + W > N` guarantees overlap only under **strict quorum** (acknowledgments must come from the `N` primary replicas, not sloppy-quorum fallback nodes) and still requires read repair or synchronous reconciliation to avoid edge-case non-monotonic reads across concurrent coordinators.
- See [CAP Theorem](../../03-hld-concepts/cap-theorem/THEORY.md) and [Database Replication](../../03-hld-concepts/database-replication/THEORY.md).

### 5.3 Conflict Resolution: Vector Clocks vs LWW vs Application Merge
- **Vector clocks:** Track `(node_id, counter)` pairs per key. If every counter in clock `A` is `<=` clock `B` (and at least one is `<`), `B` causally dominates `A` and overwrites it cleanly. If neither dominates, the versions are concurrent siblings; the store returns all siblings to the client for **application merge** (e.g., union of shopping-cart items), and the client writes back the merged value with the combined vector clock. Cap clock size (e.g., `10` entries) and prune the oldest entry by timestamp to bound metadata growth.
- **Last-Write-Wins (LWW):** Resolves conflicts using physical timestamps (`updated_at_ms`). Simple for clients, but NTP clock skew can silently drop newer concurrent writes. Acceptable only when lost updates are tolerable (e.g., ephemeral presence or telemetry).

### 5.4 Failure Handling: Gossip, Hinted Handoff, Read Repair, and Merkle Trees
- **Gossip membership and failure detection:** Every second, each node exchanges heartbeat counters with a few random peers. A **phi-accrual failure detector** outputs a continuous suspicion score (`UP -> SUSPECT -> DOWN`) based on observed heartbeat inter-arrival distribution rather than a brittle fixed timeout, with no central single point of failure.
- **Temporary failures (Hinted Handoff):** If `Node 3` is unreachable during a write under sloppy quorum, the coordinator writes to `Node 4` with a hint header (`target = Node 3`), stored in a bounded queue (`3 hours` or `10 GB` cap). When gossip marks `Node 3` alive, `Node 4` replays hints in batches and deletes them after acknowledgment. Strict-consistency callers disallow sloppy quorum and receive `503 QUORUM_NOT_MET` if fewer than `W` primary replicas ack.
- **Stale hot keys (Read Repair):** On `GET`, when replicas return divergent clocks and one dominates, the coordinator returns the winner and sends a read-repair write to the stale replica(s).
- **Permanent failures and cold keys (Anti-Entropy with Merkle Trees):** Each replica maintains a **Merkle tree** (hash tree) per vnode key range. Every `24 hours`, peer replicas compare root hashes; matching roots transfer zero data, while differing roots walk only mismatched subtrees and stream the exact divergent keys.

### 5.5 Local Storage Engine: LSM-Tree vs B-Tree and Tombstones
- **LSM write path:** Append to sequential **WAL** (crash durability) -> insert into in-memory sorted **MemTable** (skip list / red-black tree) -> when MemTable hits `64 MB`, freeze and flush sequentially to an immutable **SSTable** (`4–16 KB` compressed data blocks, in-RAM sparse index, per-SSTable **Bloom filter**).
- **LSM read path:** Check MemTable -> check immutable MemTables -> probe SSTables newest-to-oldest using Bloom filters (skipping files that cannot contain the key) and block cache -> binary search sparse index -> read one disk block.
- **Why LSM over B-Tree here:** Converts `6,000` random writes/s/node into sequential NVMe appends with no in-place page fragmentation. B-Trees give lower read amplification and simpler point lookups, but suffer higher random write I/O and page-split overhead under heavy writes.
- **Tombstones and delete visibility:** Because SSTables are immutable, `DELETE` writes a versioned **tombstone** (`is_tombstone = true`). Reads stop at the tombstone and return `404`. Background compaction retains tombstones for `gc_grace_seconds = 7 days` (longer than the `24-hour` anti-entropy cadence) so a recovering replica cannot resurrect a deleted key. Any node offline longer than `7 days` is quarantined and rebuilt from peers.
- See [Storage Engine Internals](../../03-hld-concepts/storage-engine-internals/THEORY.md).

---

## Step 6: Operations, Hot Keys, and Multi-DC Replication (36–41 min)

- **Hot keys:** Consistent hashing distributes keys uniformly, not traffic uniformly. A single viral key still hits only `N = 3` replicas. Mitigate with client-side or coordinator-side short-TTL caching (for read-heavy hot keys), `R = 1` reads across all `3` replicas, per-key rate limiting, or key salting (`key#0..key#k`) for write-heavy counters.
- **Rebalancing:** When scaling from `30` to `40` nodes, new nodes claim a proportional slice of vnodes via gossip, stream SSTable ranges from existing owners with bandwidth throttling (`e.g., 50–100 MB/s/node`) to avoid saturating NVMe/NIC, and only serve reads after bootstrap completes.
- **Compaction storms:** Concurrent major compactions across nodes spike disk I/O and tail latency (`p99`). Mitigate with leveled compaction (bounded space and read amplification), I/O rate limiting on compaction threads, staggered compaction schedules, and isolating WAL onto a dedicated NVMe or I/O priority class.
- **Multi-datacenter replication:** Place replicas across regions (e.g., `N = 6`: `3` in Region A, `3` in Region B). Use `LOCAL_QUORUM` (`2` of `3` in the local region) to preserve `p99 <= 15 ms` latency while replicating asynchronously across the WAN, or `EACH_QUORUM` when cross-region durability is required on every write (adding assumed cross-region WAN RTT of `40–100 ms`).

---

## Step 7: Trade-offs and Evolution Plan (41–45 min)

Close by stating what you intentionally gave up and how the system evolves (mirroring the `v1 -> v2 -> v3` simulators in `python/` and `java/`):

| Stage | Scope | Capabilities Added |
|-------|-------|--------------------|
| **v1 — Local Engine** | Single node (`LSMStore`) | WAL durability + MemTable sorted writes + basic `put`/`get` |
| **v2 — Partitioned Cluster** | Multi-node (`HashRing`) | Consistent hashing with virtual nodes (`256`/node) for horizontal scaling and low key movement |
| **v3 — Distributed Production** | `30` nodes across `3` AZs | `N/R/W` tunable quorums, vector clocks, hinted handoff, read repair, Merkle-tree anti-entropy, gossip, multi-DC |

---

*See [DESIGN.md](./DESIGN.md) for full capacity math and diagrams, [STRONG-ANSWER.md](./STRONG-ANSWER.md) for a complete worked interview script, and [PITFALLS.md](./PITFALLS.md) for mistakes to avoid.*
