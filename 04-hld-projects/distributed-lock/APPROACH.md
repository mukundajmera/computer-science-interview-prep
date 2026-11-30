# Approach

A time-boxed, step-by-step walk-through for designing a distributed lock service in a 40-minute system design interview, moving from simple TTL locks to a sharded consensus service with fencing tokens.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Interview Time Budget (40 Minutes)

| Step | Time Box | Primary Goal |
|---|---|---|
| 1. Clarify scope & question whether a lock is needed | `0–5 min` | Distinguish efficiency vs. correctness; rule out non-lock alternatives when simpler |
| 2. Estimate scale & identify the real bottleneck | `5–10 min` | Derive `30k` avg / `80k` peak write QPS, `25.6 MB` RAM, and why Raft write serialization forces sharding |
| 3. Define API contract & fencing protocol | `10–16 min` | Specify `acquire`, `renew`, `release`, `GET`, idempotency keys, and downstream fencing check |
| 4. Design data model & high-level architecture | `16–23 min` | 8 hash-partitioned 5-node Raft shards, monotonic clocks, WAL + snapshots, client SDK |
| 5. Deep dives: safety, pauses, alternatives & fairness | `23–35 min` | Fencing tokens, process pause trace, single-node/multi-node Redis vs. Raft/ZK/etcd, watches & queueing |
| 6. Failure modes, observability & trade-offs | `35–40 min` | Split brain, client behavior on partition, key metrics, and clean wrap-up |

---

## Step 1: Clarify Scope & Challenge the Need for a Lock (0–5 min)

Start by asking whether the lock protects **efficiency** or **correctness**:

- If the goal is **efficiency** (avoiding duplicate background work), a lightweight lease with occasional overlap is acceptable.
- If the goal is **correctness** (preventing double-charges or corrupted writes), mutual exclusion alone at the lock server is not enough; you need consensus-backed leases **and** fencing tokens enforced by the downstream resource.

Explicitly note **when not to build a distributed lock**:
- **Idempotent writes** handle duplicate delivery without coordination.
- **Compare-and-set (CAS)** or optimistic version checks protect single-row updates directly inside the database.
- **Single-partition queue ownership** serializes work per entity key without per-request locks.
- **Database row or advisory locks** suffice when all contenders already share one database and critical sections are short.

Confirm core requirements matching [PROBLEM.md](./PROBLEM.md): mutual exclusion, deadlock freedom via bounded TTL leases (`30 s` default, `1 s–300 s` bounds), heartbeat renewal, safe release, monotonic fencing tokens, and `99.99%` in-region availability.

---

## Step 2: Back-of-Envelope Estimation (5–10 min)

Derive numbers out loud so every architectural choice has a quantitative trigger (scenario assumptions from [DESIGN.md](./DESIGN.md)):

1. **Write QPS:**
   - `100,000` concurrent active locks across `5,000` service instances.
   - Default TTL `30 s`, renewed every `TTL / 3 = 10 s` → `100,000 / 10 s = 10,000` avg renew QPS.
   - Assume `10,000` avg acquire QPS and `10,000` avg release QPS → **`30,000` avg write QPS**.
   - Apply `3x` burst on acquire/release (`30,000` each) and `2x` burst on renew (`20,000`) → **`80,000` peak write QPS**.
2. **Memory and WAL:**
   - `256 B` per active lease × `100,000` locks = **`25.6 MB`** active RAM (trivial memory footprint).
   - `300 B` per Raft WAL entry × `30,000` avg QPS = **`9.0 MB/s`** avg (`24.0 MB/s` peak).
3. **Sharding Trigger:**
   - Storage is tiny (`25.6 MB`), so **memory does not force sharding**.
   - A single 5-node Raft group across 3 AZs with NVMe group-committed `fsync` sustains `~10,000–15,000` committed write ops/s at `p99 <= 15 ms`.
   - Sizing each shard at `10,000` peak write QPS: `80,000 / 10,000 = 8` Raft shards (`8 × 5 = 40` replicas placed across `15` nodes, `5` per AZ).

---

## Step 3: API Design & Fencing Contract (10–16 min)

Expose gRPC (primary for internal services and watch streams) with a REST gateway:

- `POST /api/v1/locks/{lock_key}/acquire` — takes `owner_id`, `ttl_ms`, and an `Idempotency-Key` header so retries after transient timeouts return the same lease instead of `409 Conflict`. Returns `lease_id`, `fencing_token`, `ttl_ms`, and informational `expires_at_ms`.
- `POST /api/v1/locks/{lock_key}/renew` — takes `lease_id`, `owner_id`, `fencing_token`, `ttl_ms`. Rejects mismatched or expired leases with `404` or `409`.
- `POST /api/v1/locks/{lock_key}/release` — atomic compare-and-delete requiring matching `lease_id`, `owner_id`, and `fencing_token`.
- `GET /api/v1/locks/{lock_key}` — linearizable read of current lease metadata.

**Downstream Fencing Contract (critical for correctness):**
Every write from the lock holder to downstream storage includes `fencing_token`. Storage persists `last_fencing_token` per protected resource and atomically enforces:
- Reject (`409` / `412`) if `request.fencing_token < resource.last_fencing_token`.
- Accept and update `resource.last_fencing_token = request.fencing_token` if `request.fencing_token >= resource.last_fencing_token`.

---

## Step 4: Data Model & Core Architecture (16–23 min)

Walk through the progressive evolution mirrored by the repo's reference code:
- **v1 (`v1_lock.py` / `LockV1.java`):** Simple in-memory boolean lock — fails on crash (deadlock) and single-node failure.
- **v2 (`v2_lock.py` / `LockV2.java`):** Adds TTL expiry — solves crash deadlock, but still vulnerable to unsafe release, wall-clock drift, and paused holders overwriting newer holders.
- **v3 (`v3_fencing_lock.py` / `LockV3.java` -> production HLD):** Adds linearizable consensus (Raft), atomic owner/token checks, monotonic leader timers, and server-issued fencing tokens validated by storage.

**Production Architecture:**
- **Client SDK:** Acquires lease, runs background heartbeat renewal every `TTL / 3` (`10 s`), guards against local deadline overrun using a monotonic clock, and attaches `fencing_token` to downstream calls.
- **L7 Router / Shard Directory:** Deterministic hash routing (`hash(lock_key) % 8`) to each shard's Raft leader.
- **8 Raft Consensus Shards (5 nodes each across 3 AZs):** In-memory hash map by `lock_key` + min-heap / timing wheel ordered by `expires_at_monotonic_ms`, backed by NVMe WAL and 15-minute snapshots (`~20 GB` retained per shard).
- **Per-shard monotonic `uint64` fencing counter:** Persisted in Raft state (or derived from committed Raft log index) so tokens never decrease across releases, expiries, or failovers without keeping per-key tombstones forever.

---

## Step 5: Deep Dives (23–35 min)

### 5.1 Why a Lock Holder Cannot Trust Its Own Clock & Process Pause After Acquire
Suppose Client A acquires a `30 s` lease with `fencing_token = 1048577`, then hits a `45 s` stop-the-world GC pause (or CPU starvation / network stall) right before writing to storage:
1. Client A's heartbeats stop; at `t = 30 s`, the Raft leader expires the lease via a committed `ExpireLease` entry.
2. Client B acquires the lock with `fencing_token = 1048578` and writes to storage (`last_fencing_token` becomes `1048578`).
3. Client A wakes up. Even if Client A checked its own clock before the write, a pause can happen **between** the clock check and the packet arriving at storage, or NTP can step the client's wall clock backward.
4. Client A's delayed write carries `1048577`. Storage sees `1048577 < 1048578` and rejects it.

### 5.2 Evaluating Lock Backends
- **Single-node Redis (`SET key value NX PX ttl` + Lua compare-and-delete):** Sub-millisecond latency and simple operations, but a single point of failure. Adding asynchronous Redis primary-replica failover breaks mutual exclusion: a client acquires a lock on the primary, the primary crashes before replicating the write, a replica is promoted, and a second client acquires the same lock.
- **Multi-node independent Redis quorum:** Acquiring the same key on a majority of independent Redis instances avoids a single point of failure, but without a consensus protocol or monotonic fencing tokens it remains vulnerable to timing assumptions. If a node's wall clock jumps forward, a lease expires early; if a node restarts without durable `fsync` before acknowledging, it can forget a granted lock; and without a shared consensus log, it cannot issue a globally monotonic fencing token. Acceptable for best-effort efficiency locks, not strict correctness locks.
- **Consensus-backed coordination (Raft / etcd / ZooKeeper):** Every lock acquisition commits through a majority quorum (3/5) before acknowledgment.
  - **ZooKeeper style:** Clients create **ephemeral sequential** znodes (`/locks/job-42/lock-0000000001`). The lowest sequence number holds the lock; each waiter watches only its immediate predecessor (`n - 1`) to avoid the herd effect. Session expiry automatically deletes ephemeral nodes, and the znode's creation transaction ID (`zxid`) or sequence number acts as a monotonic fencing token.
  - **etcd / Raft lease style:** Clients create a Raft-backed lease, attach a key via a transaction (`Compare(CreateRevision(key) == 0)`), and use the key's monotonic `revision` as the fencing token.
- **Database row or advisory locks:** Great when contenders already share a single relational DB (`SELECT ... FOR UPDATE` or `pg_advisory_lock`), but holding DB connections open during long external I/O exhausts connection pools and couples lock traffic to application DB load.

### 5.3 Fairness, Queueing, and Reentrancy
- **Fairness and queueing:** Plain `409 Conflict` polling can starve waiters and cause thundering herds when a hot lock releases. For contended keys, pair non-blocking `acquire` with **server-side watch streams** (gRPC) or **ephemeral sequential wait queues** where each waiter watches only the previous entry, waking exactly one successor in FIFO order.
- **Reentrancy:** Keep the server protocol non-reentrant to avoid masking lease-expiry bugs across nested calls. If an application needs reentrancy within one process, implement a local reference counter keyed by `(lock_key, lease_id)` in the client SDK that only sends `release` when the local count hits `0` and aborts if the background heartbeat fails.

---

## Step 6: Failure Modes, Client Partition Behavior, Observability & Wrap-Up (35–40 min)

### Availability vs. Safety & Split Brain
- This is a **CP** system: during a network partition separating 2 nodes from 3 nodes, the minority (2/5) refuses all lock writes rather than risking dual ownership.
- The old leader in the minority uses Raft `CheckQuorum` to step down automatically within one election timeout (`300–500 ms`), stopping stale linearizable reads.

### Client Library Behavior on Partition
- If a client loses connectivity to the lock service during `acquire` (timeout or `503`), it retries with bounded exponential backoff + jitter using the **same `Idempotency-Key`**.
- If a client already holds a lease and `renew` fails with a transient network error, it retries until `local_monotonic_deadline - safety_margin`. If renewal still has not succeeded by the safety margin—or immediately on `404`/`409`—the SDK **cancels the worker's context / aborts the critical section** so the process stops mutating external systems even before downstream fencing rejects it.

### Observability Metrics
Track these core signals per shard and per `lock_key` prefix:
- **Lock wait time (`p50`, `p95`, `p99`):** Detects contention hotspots and unfair starvation.
- **Lock hold time distribution:** Flags critical sections approaching the `30 s` TTL.
- **Lease expiry rate (unreleased timeouts):** High expiry rate signals crashed workers, GC pauses, or broken heartbeat loops.
- **Renewal failure rate (`404`/`409`/`503`) and `409` contention rate:** Early warning for partition events or hot keys.
- **Raft health:** Leader election count, quorum commit latency, and WAL `fsync` latency.

---

## Interview Closing Checklist

- Restate why you chose **CP consensus + fencing tokens** over best-effort Redis locks.
- Tie your **8-shard Raft sizing** directly to the `80,000` peak write QPS estimate (`10,000` QPS/shard).
- Highlight the **client-pause failure trace** and how downstream fencing preserves data integrity.
- Note the revisit trigger: if workloads only need efficiency locking, a simpler Redis lease avoids consensus overhead; if peak writes exceed `100k` QPS, move from static 8-shard hashing to dynamic Multi-Raft range splitting.
