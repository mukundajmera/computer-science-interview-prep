# Distributed Lock Problem

Design a fault-tolerant, linearizable distributed lock service that provides mutual exclusion, deadlock-free leases, and fencing tokens for safety across distributed workers.

> **Related docs:** [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Problem Statement

Design a distributed lock service used by internal microservices (such as billing reconcilers, job schedulers, and inventory coordinators) to coordinate exclusive access to shared resources. The service must guarantee that at most one active holder can mutate a protected resource at a time, recover automatically if a holder crashes, survive node and availability-zone failures, and protect downstream storage from delayed writes issued by paused clients.

---

## Why Use a Distributed Lock (and When Not To)

Before designing the service, clarify **which of two goals** the lock serves:

- **Efficiency:** Avoiding duplicate, expensive work (for example, running the same report or recomputing a cache entry twice). If two workers occasionally overlap, the cost is wasted compute, not corrupted data.
- **Correctness:** Preventing concurrent mutations from corrupting state (for example, double-charging a customer, overwriting a ledger balance, or splitting leadership of a stateful partition). Overlap causes silent data loss or invariant violations.

A distributed lock adds latency, operational complexity, and a coordination dependency. **Do not use a distributed lock** when a simpler primitive solves the problem:

- **Idempotent writes:** If downstream mutations carry an idempotency key and are safe to execute twice, deduplication at the store is cheaper and safer than locking.
- **Compare-and-set (optimistic concurrency):** When updating a single database row or object, a conditional update (`UPDATE ... WHERE version = expected_version` or `If-Match` ETag) enforces mutual exclusion without a separate lock service.
- **Single-partition queue ownership:** When processing a stream of events for a given entity (such as an order or account), partitioning a message queue by `entity_id` ensures a single consumer owns that key sequentially without per-message locking.
- **Database row or advisory locks:** If all contenders already share one relational database and the critical section is short and local to that database, a row lock (`SELECT ... FOR UPDATE`) or session advisory lock avoids introducing another distributed system.

---

## Requirements and Constraints

### Functional Requirements

1. **Mutual exclusion:** At most one client holds a given `lock_key` at any point in time.
2. **Deadlock freedom:** Every lock is granted as a bounded time-to-live (TTL) lease so a crashed or partitioned holder cannot block waiters indefinitely.
3. **Lease renewal (heartbeat):** The current holder can extend its active lease before expiry while its work is still healthy.
4. **Safe release:** Only the current holder presenting a matching `lease_id`, `owner_id`, and `fencing_token` can release the lock; a stale holder must never release a newer holder's lease.
5. **Fencing token issuance:** Every successful lock acquisition returns a strictly monotonically increasing 64-bit `fencing_token` that downstream resources validate to reject stale writes from paused holders.
6. **Lock inspection:** Callers and operators can perform a linearizable read of a lock's current owner, fencing token, and expiry metadata.

### Non-Functional Requirements

| Requirement | Target (Scenario Assumptions) |
|---|---|
| **Availability** | `99.99%` within a single region (5-node consensus groups across 3 AZs, tolerating 2 node failures per shard) |
| **Latency (Acquire / Renew / Release)** | `p50 <= 6 ms`, `p99 <= 15 ms` in-region |
| **Throughput** | `30,000` avg write QPS, `80,000` peak write QPS |
| **Consistency** | Linearizable (CP) — consensus quorum required for every lease grant, renewal, release, and linearizable read |
| **Durability** | Committed lease state and monotonic fencing counters persisted to quorum WAL before acknowledgment |
| **TTL bounds** | Default `30 s` (renewed every `10 s`, i.e., `TTL / 3`), configurable between `1 s` and `300 s` |

### Scale Assumptions

All sizing numbers below are labeled scenario assumptions consistent with [DESIGN.md](./DESIGN.md):

- **Active locks:** `100,000` concurrent active locks across `5,000` service instances.
- **Write mix (average):** `10,000` acquire QPS + `10,000` release QPS + `10,000` renew QPS (`100,000 / 10 s`) = `30,000` avg write QPS.
- **Write mix (peak):** `3x` burst on acquire (`30,000` QPS) and release (`30,000` QPS) + `2x` burst on renew (`20,000` QPS) = `80,000` peak write QPS.
- **Active lease record size:** `~256 B` (`lock_key`, `owner_id`, `lease_id`, `fencing_token`, deadlines, metadata), giving `25.6 MB` of active state in RAM.
- **WAL write volume:** `~300 B` per Raft log entry → `9.0 MB/s` average, `24.0 MB/s` peak across the cluster.

### Out of Scope (Non-Goals)

- **Cross-region active-active multi-master locking** without global consensus (cannot preserve linearizable mutual exclusion across regions without cross-region quorum latency).
- **Server-side reentrant (recursive) locking:** Reentrancy is omitted from the core server protocol and, if needed, is layered inside the client SDK using local reference counting tied to the active lease.
- **Multi-key atomic lock acquisition (distributed transactions / 2PL):** Callers lock one `lock_key` per request; deadlock detection across multiple keys is left to caller lock-ordering conventions or transactional databases.
- **General-purpose key-value storage or large payloads:** Lock values store small ownership metadata, not application blobs.

---

## Clarifying Questions to Ask

Ask these in the first 3–5 minutes to anchor scope and avoid over- or under-engineering:

1. **Efficiency or correctness?** *"If two workers briefly overlap on the same resource, is that wasted work or data corruption?"* — Determines whether best-effort caching locks suffice or linearizable consensus plus fencing tokens are mandatory.
2. **Can downstream resources validate a fencing token?** *"Do we control the storage layer or downstream API so it can check a monotonic token on writes?"* — If yes, fencing tokens close the client-pause safety gap; if no, discuss wrapper proxies or shorter-lived leases with explicit risk acknowledgment.
3. **Single-region or multi-region?** *"Are all contenders in one region across multiple AZs, or spread across regions?"* — Multi-region linearizable locking adds WAN RTT (`50–150 ms+`) to every quorum commit.
4. **Scale and contention profile:** *"How many concurrent locks, acquire/renew QPS, and how hot can a single `lock_key` get?"* — Determines whether one consensus group suffices or hash-sharded Raft groups and watch-based wait queues are needed.
5. **Fairness and blocking semantics:** *"Should `acquire` fail fast with `409 Conflict` (try-lock), or queue waiters in FIFO order?"* — Clarifies whether to expose non-blocking try-lock with retry/jitter or server-side watches / sequential wait queues.
6. **Reentrancy and hold duration:** *"How long are locks held (milliseconds vs. minutes), and can the same thread re-acquire a lock it already holds?"* — Shapes default TTL (`30 s`), heartbeat interval (`10 s`), and client SDK design.

---

## Related Concepts

- [Distributed Consensus (Raft)](../../03-hld-concepts/distributed-consensus-raft/)
- [Distributed Coordination](../../03-hld-concepts/distributed-coordination/)
- [ZooKeeper](../../03-hld-concepts/zookeeper/)
- [Contention Control](../../03-hld-concepts/contention-control/)
- [Idempotency](../../03-hld-concepts/idempotency/)
- [Logical Clocks & TrueTime](../../03-hld-concepts/logical-clocks-truetime/)
