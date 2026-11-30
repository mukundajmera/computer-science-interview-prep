# Strong Answer

A worked, time-boxed 40-minute model answer for a Distributed Lock system design interview, presented in interview order with all capacity arithmetic, APIs, fencing flows, failure traces, and trade-offs.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Time Allocation (40 Minutes)

| Phase | Duration | Focus |
|---|---|---|
| 1. Clarify Scope & Lock Necessity | `5 min` | Efficiency vs. correctness, non-lock alternatives, requirements |
| 2. Estimate Scale & Sizing | `5 min` | Write QPS, RAM/WAL math, Raft shard count, latency budget |
| 3. API & Fencing Contract | `6 min` | Endpoints, idempotency, error model, downstream fencing check |
| 4. Data Model | `5 min` | Raft state machine, indexes, monotonic timers, retention |
| 5. Core Architecture & Traces | `6 min` | Components, normal trace, client-pause failure trace |
| 6. Deep Dives | `8 min` | Fencing & clocks, Redis vs. multi-node vs. ZK/etcd/DB, fairness, SDK |
| 7. Failure Modes, Observability & Trade-offs | `5 min` | Split brain, partition behavior, metrics, trade-offs, wrap-up |

---

## 1. Clarify Scope & Requirements (5 min)

**Opening framing:** *"First, let's clarify whether this lock is for **efficiency** (avoiding duplicate work where rare overlap is harmless) or **correctness** (preventing concurrent writes from corrupting state). If we only need single-row safety or deduplication, idempotent writes, compare-and-set (`WHERE version = v`), single-partition queue ownership, or a local DB row lock would be simpler. Assuming we need cross-service **correctness** locking across internal microservices in a single region with 3 AZs, I will design a linearizable (CP) consensus-backed lock service that issues monotonic fencing tokens."*

### Confirmed Requirements
- **Functional:** Mutual exclusion per `lock_key`; bounded TTL leases (`30 s` default, `1 s–300 s` bounds) for deadlock freedom; heartbeat lease renewal (`TTL / 3 = 10 s`); safe atomic release matching `(lease_id, owner_id, fencing_token)`; strictly monotonic 64-bit `fencing_token` per acquisition; linearizable lock inspection (`GET`).
- **Non-Functional (scenario assumptions):** `99.99%` in-region availability (5-node consensus groups across 3 AZs, tolerating 2 node failures per shard); `p50 <= 6 ms`, `p99 <= 15 ms` in-region; `30,000` avg / `80,000` peak write QPS; linearizable (CP) consistency; quorum WAL durability before ack.
- **Out of Scope:** Cross-region active-active multi-master locking without global consensus; server-side reentrant locking (can be layered in the client SDK via local reference counting if needed); multi-key atomic 2PL locks.

---

## 2. Back-of-Envelope Estimation (5 min)

All figures below are labeled scenario assumptions matching [DESIGN.md](./DESIGN.md):

### Write Throughput Arithmetic
```text
Active locks:        100,000 concurrent locks across 5,000 service instances
Default lease TTL:   30 s  ->  heartbeat interval = TTL / 3 = 10 s

Average write QPS:
  Avg acquire QPS  = 10,000
  Avg release QPS  = 10,000   (~1:1 with acquires, minus expired leases)
  Avg renew QPS    = 100,000 active locks / 10 s = 10,000
  Total avg writes = 10,000 + 10,000 + 10,000 = 30,000 write QPS

Peak write QPS:
  Peak acquire QPS = 10,000 × 3 (burst factor) = 30,000
  Peak release QPS = 10,000 × 3 (burst factor) = 30,000
  Peak renew QPS   = 10,000 × 2 (reconnect wave) = 20,000
  Total peak writes = 30,000 + 30,000 + 20,000 = 80,000 write QPS
```

### Memory, WAL & Cluster Sizing Arithmetic
```text
Active lease record: 256 B (lock_key ~64 B + owner_id 36 B + lease_id 36 B
                            + fencing_token 8 B + deadlines/metadata ~112 B)
Active state in RAM: 100,000 × 256 B = 25.6 MB  (even 10x = 256 MB fits in RAM)

WAL entry size:      300 B (serialized Raft command + header + CRC)
Avg cluster WAL:     30,000 ops/s × 300 B = 9.0 MB/s  (~778 GB/day raw)
Peak cluster WAL:    80,000 ops/s × 300 B = 24.0 MB/s

Per-shard ceiling:   1 single 5-node Raft group across 3 AZs with NVMe group-commit
                     sustains ~10,000–15,000 committed write ops/s at p99 <= 15 ms.
Target per shard:    10,000 peak write QPS (leaves up to ~33% headroom)
Required shards:     80,000 / 10,000 = 8 Raft shards
Total replicas:      8 shards × 5 replicas = 40 replicas
Physical/VM nodes:   15 nodes (5 nodes/AZ across 3 AZs), 2–3 shard replicas/node
Per-node peak load:  80,000 × 5 / 15 = 26,667 Raft appends/s/node
                     26,667 × 300 B = 8.0 MB/s sequential NVMe WAL per node
Retained disk/shard: ~3.2 MB snapshot (25.6 MB / 8) every 15 min
                     + 4-hr rolling WAL (1.125 MB/s × 14,400 s = 16.2 GB) ≈ ~20 GB/shard
```

### Latency Budget (In-Region)
```text
Client -> L7 Router -> Shard Leader:           1–2 ms
Leader -> Quorum Followers (3/5 across 3 AZs): 2–4 ms
Batched NVMe WAL fsync (leader + quorum):      2–5 ms
Response serialization & return:               1–2 ms
Total:                                         p50 ~ 6 ms, p99 <= 15 ms
```

**Key insight:** Memory (`25.6 MB`) does not force sharding—**single-leader Raft write serialization** (`10–15k` ops/s) does. Static hash partitioning across 8 Raft shards scales writes linearly while preserving strict linearizability per `lock_key`.

---

## 3. API & Downstream Fencing Contract (6 min)

Primary transport is **gRPC** (for low overhead and watch streams) with an HTTP/JSON REST gateway, authenticated via mTLS/service tokens verifying `owner_id`:

| Operation | Endpoint | Key Inputs | Success / Key Errors |
|---|---|---|---|
| **Acquire** | `POST /api/v1/locks/{lock_key}/acquire` | `Idempotency-Key` header, `owner_id`, `ttl_ms` | `200 OK` (`lease_id`, `fencing_token`, `ttl_ms`, informational `expires_at_ms`); `409 Conflict` (`current_owner_id`, `retry_after_ms`) |
| **Renew** | `POST /api/v1/locks/{lock_key}/renew` | `lease_id`, `owner_id`, `fencing_token`, `ttl_ms` | `200 OK` (extended `expires_at_ms`); `404 Not Found` / `409 Conflict` if expired or reassigned |
| **Release** | `POST /api/v1/locks/{lock_key}/release` | `lease_id`, `owner_id`, `fencing_token` | `200 OK` (`released: true`); `409 Conflict` on stale owner/token |
| **Inspect** | `GET /api/v1/locks/{lock_key}` | Linearizable read via shard leader | `200 OK` (owner, token, expiry) or `404 Not Found` |

- **Error codes:** `400` (invalid key or `ttl_ms` outside `1–300 s`), `401/403` (auth or `owner_id` mismatch), `404` (expired/missing), `409` (lock held or stale token), `429` (rate limit), `503` (leader election / quorum unavailable → backoff with jitter).
- **Idempotent acquire:** Sending the same `Idempotency-Key` after a transient timeout returns the existing `lease_id` and `fencing_token` instead of failing with `409`.
- **Downstream fencing invariant:** Every mutating write from a lock holder carries `fencing_token`. Downstream storage stores `last_fencing_token` per protected resource and atomically rejects with `409`/`412` if `request.fencing_token < resource.last_fencing_token`, or accepts and sets `resource.last_fencing_token = request.fencing_token` if `request.fencing_token >= resource.last_fencing_token` (allowing multiple writes under the same active lease while blocking any older holder).

---

## 4. Data Model (5 min)

Replicated in-memory Raft state machine per shard (persisted via NVMe WAL + 15-minute snapshots):

- **`LeaseRecord`** (PK: `lock_key`): `lease_id` (unique), `owner_id`, `fencing_token` (`uint64`, strictly monotonic), `ttl_ms`, `expires_at_monotonic_ms` (leader monotonic deadline), `raft_index`, `status` (`ACTIVE`, `RELEASED`, `EXPIRED`).
- **`FencingCounter`** (PK: `shard_id`): `last_fencing_token` (`uint64`) persisted in Raft state; never decreases across releases, expiries, or failovers. A per-shard counter guarantees strict per-key monotonicity with `O(1)` storage—no unbounded per-key tombstones for ephemeral keys.
- **`IdempotencyRecord`** (PK: `(lock_key, idempotency_key)`): `lease_id`, `fencing_token`, `expires_at_monotonic_ms`; retained for `5 minutes` (or until lease expiry, whichever is longer).

**Indexes & Expiry:** `O(1)` hash map by `lock_key` for atomic compare-and-swap transitions, plus a min-heap (or hashed timing wheel) ordered by `expires_at_monotonic_ms` so the shard leader sweeps expired leases in `O(log N)` and commits `ExpireLease` entries through Raft.

---

## 5. Core Architecture & End-to-End Traces (6 min)

```text
Client SDK (acquire, TTL/3 heartbeat, monotonic guard, fencing_token propagation)
   │
   ▼
L7 Router / Shard Directory  ──  hash(lock_key) % 8  ──►  Active Shard Leader
   │
   ▼
8 Independent 5-Node Raft Shards (15 nodes across 3 AZs, NVMe WAL + 15-min snapshots)
   │
   ▼
Protected Downstream Storage (atomic check: request.fencing_token >= resource.last_fencing_token)
```

### Normal Trace
1. Client A calls `POST /api/v1/locks/job-42/acquire` (`ttl_ms=30000`, `Idempotency-Key`).
2. Router forwards to Shard `hash("job-42") % 8` Leader.
3. Leader verifies `job-42` is free, increments `last_fencing_token` to `1048577`, and commits `Acquire` to 3 of 5 replicas.
4. Leader schedules monotonic expiry at `now_monotonic + 30000 ms` and returns `lease_id` + `fencing_token = 1048577`.
5. Client A writes to Downstream Storage with `fencing_token = 1048577`; storage verifies `1048577 >= last_fencing_token`, updates `last_fencing_token`, and commits.
6. Client A calls `release` with `(lease_id, owner_id, 1048577)`; leader commits release via Raft.

### Failure Trace: Process Pause After Acquire
1. Client A acquires `job-42` with `fencing_token = 1048577` and `ttl_ms = 30000`.
2. Client A hits a `45 s` stop-the-world GC pause before writing; heartbeats stop.
3. At `t = 30 s`, the shard leader expires the lease via a committed `ExpireLease` Raft entry.
4. Client B acquires `job-42`, receives `fencing_token = 1048578`, and writes to storage (`last_fencing_token = 1048578`).
5. Client A wakes up and sends its delayed write with `fencing_token = 1048577`.
6. Storage compares `1048577 < 1048578` and rejects Client A with `409 Conflict`, preserving data integrity.

---

## 6. Deep Dives (8 min)

### 6.1 Why the Holder Cannot Trust Its Own Clock
Even if Client A checks `local_clock < expires_at_ms` right before sending a write, a pause or network delay can happen **after** that check and **before** the packet reaches storage, and NTP steps can skew wall clocks between machines. Authoritative expiry therefore runs solely on the shard leader's `CLOCK_MONOTONIC` timer (replicated as `ExpireLease`), and on leader failover the new leader starts fresh monotonic timers using remaining `ttl_ms` (or a conservative full `ttl_ms` grace bound) so cross-node clock skew never expires an active lease early.

### 6.2 Why Sharded Raft Over Redis, Multi-Node Redis, ZooKeeper, and DB Locks
- **Single-node Redis (`SET NX PX` + Lua):** Sub-millisecond and great for efficiency locks, but a single point of failure; async primary-replica failover can lose a newly granted lock and break mutual exclusion.
- **Multi-node independent Redis quorum:** Survives minority node loss, but depends on wall-clock bounds across independent nodes (vulnerable to NTP forward jumps and unsynced restarts) and lacks a consensus log to produce globally monotonic fencing tokens.
- **ZooKeeper / etcd:** Both are consensus-backed and safe; ZooKeeper's **ephemeral sequential nodes** (watching only predecessor `n - 1`) give native FIFO fairness without thundering herds, while etcd's Raft leases + revisions mirror this design. A single ZooKeeper ensemble saturates well below `80k` peak write QPS, which is why we shard into 8 independent Raft groups.
- **DB row / advisory locks:** Great for short, single-DB critical sections, but holding DB connections across external I/O exhausts connection pools.

### 6.3 Fairness, Queueing & Client SDK Partition Behavior
- **Fairness & thundering herds:** Non-blocking `acquire` returns `409` with `retry_after_ms` for exponential backoff + jitter; for contended keys, expose gRPC watch streams or sequential wait queues that wake only the next waiter in FIFO order.
- **Client SDK on partition:** On `acquire` timeout/`503`, retry with the same `Idempotency-Key`. While holding a lock, if `renew` receives `404`/`409` or transient errors persist past `local_monotonic_deadline - safety_margin`, cancel the worker's context immediately so it halts work instead of running detached.

---

## 7. Failure Modes, Observability & Trade-offs (5 min)

### Failure Modes & Split Brain
- **Follower failure (1–2 nodes):** Zero downtime with 5 replicas (quorum = 3); recovering followers catch up via WAL replay or 15-min snapshot install.
- **Leader crash / AZ outage:** Election timeout `300–500 ms`, full failover in `0.5–1.5 s`; committed leases and `last_fencing_token` survive intact on the new leader.
- **Network partition / split brain:** Minority (2/5) cannot commit any mutation; Raft `CheckQuorum` forces the isolated old leader to step down within one election timeout, choosing **safety over availability (CP)**.

### Observability
Monitor per shard and per key prefix: **lock wait time (`p50`/`p95`/`p99`)**, **lock hold time**, **lease expiry rate** (unexpected timeouts vs. explicit releases), **renewal failure rate (`404`/`409`/`503`)**, **`409` contention rate**, **Raft leader election count**, and **WAL `fsync` latency**.

### Key Trade-offs

| Decision | Chosen | Alternative | Trade-off & Revisit Trigger |
|---|---|---|---|
| Consistency vs. Availability | CP (5-node Raft shards) | AP / Redis / independent quorum | Rejects writes during minority partition, but guarantees safety; revisit if only efficiency locks are needed |
| Safety mechanism | Server fencing token + storage validation | Lease TTL alone | Requires downstream store (or proxy) to check tokens, but eliminates pause-induced corruption |
| Fencing counter scope | Per-shard `uint64` counter | Per-key persistent counter | `O(1)` state with no tombstones; revisit only if audit demands dense `1, 2, 3` per-key numbers |
| Scaling model | 8 static hash-partitioned Raft shards | Single global Raft cluster | Hits `80k` peak write QPS cleanly; migrate to dynamic Multi-Raft range splitting above `100k` QPS |

### Closing Statement
> "We designed a linearizable, fault-tolerant distributed lock service sized for `100,000` active locks and `80,000` peak write QPS using 8 hash-partitioned 5-node Raft shards across 3 AZs (`15` nodes total, `p99 <= 15 ms`). Bounded `30 s` leases with `10 s` heartbeats guarantee deadlock freedom, `CLOCK_MONOTONIC` timers and Raft `CheckQuorum` prevent clock-skew and split-brain bugs, and per-shard monotonic fencing tokens validated by downstream storage close the client-pause safety gap."
