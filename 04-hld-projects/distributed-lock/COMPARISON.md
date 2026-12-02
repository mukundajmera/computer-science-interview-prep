# Comparison

How a consensus-backed distributed lock service compares against single-node Redis, multi-node independent Redis quorums, ZooKeeper/etcd coordination services, database locks, and lock-free alternatives, including when each option wins and loses.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Distributed Lock Implementation Alternatives

| Dimension | Consensus Lock Service (Sharded Raft / etcd style) | ZooKeeper (ZAB + Ephemeral Sequential Nodes) | Single-Node Redis (`SET NX PX` + Lua) | Multi-Node Independent Redis Quorum | Database Row / Advisory Locks (`FOR UPDATE`, `pg_advisory_lock`) |
|---|---|---|---|---|---|
| **Primary use case** | High-throughput correctness locks (`30k–80k` write QPS) with fencing tokens | Leader election, coarse-grained locks, fair FIFO wait queues | Best-effort efficiency locks where rare overlap is harmless | Higher-availability efficiency locks without running a consensus cluster | Short critical sections scoped to data already in one relational DB |
| **Consistency & safety** | Linearizable (CP) via Raft quorum commit | Sequential consistency for writes via ZAB; linearizable with `sync` + leader check | Atomic on one node; **unsafe** across async primary-replica failover | Majority quorum across independent clocks; vulnerable to clock jumps, unsynced restarts, and process pauses | Full ACID within the single database transaction or session |
| **Monotonic fencing token** | Built-in (`uint64` per-shard Raft counter or revision) | Built-in (znode sequence number or `zxid`) | Not durable across failover/restart | Not natively monotonic across independent nodes without consensus | Possible via DB sequence/version column inside the same DB |
| **Typical in-region latency** | `p50 ~ 6 ms`, `p99 <= 15 ms` (quorum RTT + WAL `fsync`) | `p50 ~ 5–10 ms`, `p99 ~ 15–30 ms` | `< 1 ms` in-memory | `2–5 ms` (parallel RTT to N nodes) | `1–5 ms` (if DB is not saturated) |
| **Fault tolerance** | Tolerates `2` node failures per 5-node shard across 3 AZs | Tolerates `f` failures in `2f + 1` ensemble | **Single point of failure** (async failover risks dual ownership) | Tolerates minority node loss, but clock/restart edge cases remain | Bounded by primary DB failover (`seconds` to `tens of seconds`) |
| **Fairness / queueing** | Watch streams + optional FIFO wait queue | Native FIFO via ephemeral sequential nodes watching predecessor `n - 1` | Polling with backoff/jitter (no native FIFO queue) | Polling with backoff/jitter | Engine wait queue (risks lock convoy / pool exhaustion) |
| **Scaling ceiling** | Horizontal via hash-sharded Raft groups (`8 shards = 80k+` peak write QPS) | Single ZAB leader bottleneck (~`5k–15k` write QPS per ensemble) | Very high on one node (~`50k–100k` ops/s), no safe HA | Scales by sharding independent node sets, still lacks fencing | Poor for high-frequency external locks; exhausts DB connections |
| **Operational complexity** | Medium–High (managing sharded Raft clusters, WAL compaction, snapshots) | Medium–High (JVM tuning, session timeouts, watcher hygiene) | Low (one Redis instance or existing cache tier) | Medium (N independent masters, strict clock/persistence discipline) | Very Low (reuses existing primary database) |

---

## Recommendation

For the target scenario in [DESIGN.md](./DESIGN.md) (`100,000` active locks, `30,000` avg / `80,000` peak write QPS, strict correctness, `99.99%` in-region availability):

- **Recommended default:** **Sharded Raft consensus lock service (8 × 5-node shards) issuing monotonic `uint64` fencing tokens validated by downstream storage.**
- **Why it wins here:** It sustains `80,000` peak write QPS at `p99 <= 15 ms` (where a single ZooKeeper ensemble saturates), survives 2 node failures per shard without breaking mutual exclusion (where single-node Redis and async failover fail), and provides durable monotonic fencing tokens (where multi-node independent Redis quorums fall short).

---

## When Each Alternative Loses

### When Single-Node Redis Loses
- **Correctness-critical mutations:** If a Redis primary crashes right after granting a lock and before asynchronous replication reaches the replica, the promoted replica has no record of the lock and grants it to a second holder simultaneously.
- **High-availability SLAs without overlap:** A single un-replicated Redis node is a single point of failure; restarting it stalls every caller or drops active lock state if `fsync` is relaxed.
- **When it wins:** Best-effort efficiency locks (such as deduplicating cache warmers or periodic jobs) where sub-millisecond latency matters and occasional double execution is cheap.

### When Multi-Node Independent Redis Quorum Loses
- **Strict mutual exclusion under pauses and clock skew:** Acquiring a lock on a majority of independent Redis instances relies on bounded clock drift and local TTL expiry to maintain safety. A forward NTP step on a subset of nodes can expire a lock early and allow a second client to win a new majority; a node rebooting without synchronous disk persistence can forget a previously granted lock and grant it again.
- **Fencing requirements:** Because the independent nodes do not share a consensus log, the algorithm does not naturally produce a strictly monotonic fencing token to protect downstream storage against a paused client.
- **When it wins:** Efficiency-oriented workloads that already operate independent Redis instances and want better availability than a single node without adopting a consensus system.

### When ZooKeeper Loses
- **High write throughput across many keys:** All writes serialize through one ZAB leader. At `80,000` peak write QPS (acquires + renews + releases), a single ZooKeeper ensemble becomes a bottleneck unless you manually shard across multiple ensembles.
- **High-churn short-lived locks:** Creating and deleting tens of thousands of ephemeral znodes per second drives heavy snapshot, transaction-log, and JVM GC overhead.
- **When it wins:** Coarse-grained locks, leader election, and workloads that want built-in FIFO fairness using ephemeral sequential nodes where each waiter watches only its predecessor.

### When Database Row or Advisory Locks Lose
- **External I/O inside the critical section:** Holding a relational database transaction (`SELECT ... FOR UPDATE`) or session-scoped advisory lock (`pg_advisory_lock`) while calling slow external APIs ties up scarce database connections, blocks autovacuum/MVCC cleanup, and causes cascading pool exhaustion.
- **High-frequency lock churn (`30k–80k` QPS):** Lock heartbeats and contention retries compete directly with customer-facing OLTP queries on the primary database.
- **When it wins:** Short, in-database critical sections (milliseconds) where all contenders already talk to the same relational database and no separate lock infrastructure is justified.

### When a Consensus Lock Service Loses
- **Simple single-resource updates:** Running a 15-node sharded Raft cluster just to guard updates to a single SQL row or S3 object is unnecessary operational overhead when a conditional write (CAS) solves it natively.
- **Cross-region active-active low-latency locking:** Enforcing linearizable quorum commits across continents adds `50–150 ms+` WAN RTT to every acquire and renew, violating tight latency budgets.

---

## Lock-Free Alternatives Comparison (When Not to Lock at All)

| Pattern | Mechanism | Pros | Cons / When It Loses |
|---|---|---|---|
| **Idempotent writes** | Store deduplicates by deterministic `idempotency_key` | Zero lock latency, safe under retries and pauses | Does not stop duplicate compute before the write; requires downstream store support |
| **Compare-and-set (Optimistic concurrency)** | `UPDATE ... WHERE version = v` or ETag `If-Match` | No separate lock service, zero deadlock risk | High contention causes wasted retries (livelock); only covers one atomic store operation |
| **Single-partition queue ownership** | Partition topic (e.g., Kafka) by `entity_id`; 1 consumer per partition | High throughput, natural FIFO ordering per key, no per-message lock | Rebalances can briefly overlap consumers (still need idempotency or fencing); fixed parallelism per partition |
| **Distributed lock + fencing** | Consensus lease + monotonic `fencing_token` checked by storage | Coordinates multi-step, cross-service critical sections safely | Highest latency and operational complexity; requires storage to validate fencing tokens |

## Beginner vs Staff

### Beginner
- Treats a TTL lease as mutual exclusion and ships a single Redis `SET NX PX` lock, without asking what happens when the holder pauses past its expiry.
- Compares options on speed and setup effort only.

### Staff
- Separates efficiency locks, where a rare double run is harmless, from correctness locks, where it is not, and picks the backend for each class.
- For correctness locks, requires a fencing token that the protected resource checks, and names the resource that cannot check one as the open risk.
- Prices the consensus option against its real costs: a write-path round trip of about `6 ms` p50, a leader election pause, and the resharding work in the DESIGN scale-out plan.

---

*See [DESIGN](./DESIGN.md) for the sharded Raft architecture and [FOLLOW-UPS](./FOLLOW-UPS.md) for interview questions comparing these approaches.*
