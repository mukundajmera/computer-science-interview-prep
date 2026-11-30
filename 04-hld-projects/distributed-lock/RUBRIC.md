# Rubric

A structured rubric for evaluating Distributed Lock system design interviews across 7 dimensions, with 1/3/5 scoring anchors, red flags, green flags, and a calibration guide.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Scoring Matrix

| # | Dimension | Weight | 1 — Poor | 3 — Acceptable | 5 — Strong |
|---|---|---|---|---|---|
| 1 | **Problem Framing & Scope** | 10% | Jumps straight into naming Redis or ZooKeeper without clarifying goals, scale, or whether a lock is even needed. | Clarifies mutual exclusion, deadlock freedom, fault tolerance, and approximate scale; states basic functional and non-functional requirements. | Immediately distinguishes **efficiency vs. correctness** locks, explains when *not* to use a lock (idempotency, CAS, single-partition queue, DB locks), confirms in-region vs. cross-region scope, and explicitly scopes out reentrancy and multi-key 2PL. |
| 2 | **Capacity & Bottleneck Math** | 10% | Skips estimation or claims `25 MB` of locks fits on one node without checking write QPS or latency. | Estimates active locks, renew/acquire/release QPS, and rough memory; recognizes that writes are the limiting factor. | Derives `30k` avg / `80k` peak write QPS (`100k` locks, `30 s` TTL, `10 s` renew), `25.6 MB` active RAM, `9–24 MB/s` WAL, and shows why Raft write serialization (`10–15k` ops/s/shard) forces `8` Raft shards (`40` replicas across `15` nodes) at `p99 <= 15 ms`. |
| 3 | **API & Fencing Contract** | 15% | Vague `lock()`/`unlock()` signatures with no lease ID, no TTL bounds, no idempotency, and no error semantics. | Defines `acquire`, `renew`, `release` with TTL and owner verification; mentions `409 Conflict` when held. | Specifies complete REST/gRPC contracts (`acquire`, `renew`, `release`, linearizable `GET`), `Idempotency-Key` for safe acquire retries, atomic compare-and-delete on `(lease_id, owner_id, fencing_token)`, bounded TTLs (`1–300 s`), and the exact downstream storage fencing check (`>= last_fencing_token`). |
| 4 | **Data Model & Clock Safety** | 15% | Stores lock keys in a generic DB with wall-clock expiry timestamps; no mention of monotonic clocks or counter retention. | Defines a lease table with `lock_key`, `owner_id`, `fencing_token`, and expiry; mentions in-memory state + WAL. | Designs Raft state-machine schema (`LeaseRecord`, per-shard `FencingCounter`, `IdempotencyRecord`), explains `O(1)` hash map + min-heap/timing-wheel expiry, uses `CLOCK_MONOTONIC` on the leader with safe failover timer reset, and justifies per-shard counters to avoid unbounded tombstones. |
| 5 | **Architecture & Consensus** | 20% | Proposes a single Redis instance or async primary-replica failover for correctness locks without addressing split brain or quorum loss. | Designs a replicated consensus cluster (Raft/etcd/ZooKeeper) across AZs with leader-based mutations and client heartbeats. | Draws end-to-end flow: Client SDK → L7 Router (`hash(lock_key) % 8`) → 8 × 5-node Raft shards across 3 AZs (NVMe WAL + 15-min snapshots) → fenced downstream storage; explains quorum commits (3/5), `CheckQuorum` step-down, and `0.5–1.5 s` failover recovery. |
| 6 | **Deep Dives: Safety, Pauses & Alternatives** | 20% | Mentions Redis TTL or ZooKeeper buzzwords without explaining process pauses, fencing validation, or backend trade-offs. | Traces a GC pause causing lease expiry, explains fencing tokens at a high level, and compares Redis vs. ZooKeeper. | Traces the full client-pause failure end-to-end, explains why holders cannot trust their own clocks, critiques single-node and multi-node independent Redis quorums accurately in own words, details ZK ephemeral sequential nodes + predecessor watches for fairness, and covers client SDK partition abort behavior and observability. |
| 7 | **Trade-offs & Communication** | 10% | Picks technologies dogmatically, ignores operational complexity, or rambles without structure or time awareness. | States at least two trade-offs (e.g., CP vs. AP, Redis vs. ZooKeeper) and follows a logical interview flow. | Proactively frames every choice with revisit triggers (efficiency vs. correctness, CP safety vs. availability, static 8 shards vs. dynamic Multi-Raft, server vs. SDK reentrancy), uses clear traces, and closes with a crisp summary of risks and scaling evolution. |

---

## Red Flags

- **Treating Redis TTL alone as safe for correctness:** Failing to recognize that async primary-replica failover or a client GC pause breaks mutual exclusion.
- **Issuing fencing tokens without storage validation:** Returning a counter from the lock server but never checking `request.fencing_token >= resource.last_fencing_token` at downstream storage.
- **Non-atomic release (`GET` then `DELETE`):** Allowing a paused client to delete a newer holder's lock.
- **Trusting wall clocks across machines:** Relying on `CLOCK_REALTIME` or client-side `now() < expires_at_ms` checks for hard mutual exclusion.
- **Ignoring write-throughput limits:** Assuming one consensus leader handles `80,000` peak write QPS simply because `100,000` locks fit in `25.6 MB` of RAM.
- **Silent split brain:** Not explaining what happens to an isolated old leader during a network partition or how minority partitions behave.
- **Detached client heartbeats:** Letting a worker continue mutating resources after lease renewal fails with `404`/`409` or network timeout.
- **Locking everything by default:** Never questioning whether idempotency, CAS, single-partition queues, or DB row locks would eliminate the distributed lock entirely.

---

## Green Flags

- **Efficiency vs. correctness framing up front:** Immediately asks what happens if two clients briefly overlap and tailors the architecture accordingly.
- **End-to-end process-pause trace:** Walks cleanly through Client A acquiring token `1048577`, pausing `45 s`, Client B acquiring `1048578` and writing, and storage rejecting Client A's stale write.
- **Nuanced critique of multi-node independent Redis quorums:** Explains clock-jump, unsynced-restart, and missing-fencing risks in clear engineering terms without treating it as either magic or useless.
- **Monotonic clock + failover timer discipline:** Explicitly distinguishes `CLOCK_MONOTONIC` from wall clocks and explains why a newly elected leader resets remaining `ttl_ms` timers conservatively.
- **Practical ZooKeeper / etcd mechanics:** Knows how ephemeral sequential nodes and predecessor-only watches (`n - 1`) eliminate thundering herds and provide FIFO fairness.
- **Client SDK and operational maturity:** Covers `Idempotency-Key` on `acquire`, context cancellation on renewal loss, and concrete observability metrics (lock wait time, hold time, lease expiry rate, `409` contention rate, Raft commit latency).

---

## Quick Calibration Guide

| Total Score (out of 35) | Rating | Recommendation |
|---|---|---|
| **30–35** | Strong Hire | Demonstrates Staff/Senior rigor on safety invariants, fencing, consensus sharding, and failure traces |
| **22–29** | Hire | Solid distributed systems fundamentals with clear fencing and consensus design; minor gaps in edge cases or sizing |
| **15–21** | Lean No Hire | Covers basic TTL locks and Redis/ZooKeeper names, but misses storage-side fencing, clock safety, or split-brain handling |
| **7–14** | No Hire | Treats distributed locking as a single-node cache key with no safety analysis under pauses or partitions |

---

*Use this rubric alongside [STRONG-ANSWER](./STRONG-ANSWER.md) for calibration and [PITFALLS](./PITFALLS.md) to spot common failure patterns.*
