# Multi-Region Active-Active — Rubric

A structured scoring rubric for evaluating Multi-Region Active-Active system design interviews across 6 weighted dimensions, with concrete 1/3/5 descriptors plus red flags and green flags.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Scoring Table

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| **Requirements, SLOs & Capacity** | 15% | Skips RTO/RPO, latency budgets, and bandwidth math; assumes active-active is free. | Identifies global regions (US/EU/APAC), low-latency goal, and rough read/write split. | Pins down 99.999% availability, `< 50 ms` read / `< 150 ms` write p99, `< 1 s` lag, RTO (seconds) vs RPO (< 1 s); derives 100K QPS (80/20 R/W), ~6.6K writes/s per region, ~26 MB/s cross-region bandwidth, ~2.2 TB/day replication logs, and `N+1` headroom (<= 65% per region). |
| **Global Routing & Data Placement** | 15% | Relies solely on DNS without acknowledging TTL caching; ignores data residency and ID collisions. | Proposes GeoDNS and discusses failover delay; mentions sticky sessions or regional routing. | Contrasts Anycast BGP (seconds-level route withdrawal) vs GeoDNS; adds gateway-level routing for home-region affinity and EU/regional PII residency cells; specifies coordination-free globally unique IDs (region-prefixed Snowflake / UUIDv7). |
| **Replication Architecture** | 20% | Assumes the database "magically replicates" or proposes synchronous 2PC over WAN links. | Proposes async multi-master replication and mentions replication queues or CDC. | Justifies async multi-master via speed-of-light WAN RTT math; details CDC Replication Engine owning replication state with named source offsets, durable queues, and idempotent sinks for exactly-once end-to-end replication delivery (`POST /api/v1/internal/replicate`). |
| **Conflict Resolution & Consistency** | 25% | Ignores concurrent writes, clock drift, and read-after-write anomalies during failover. | Uses timestamps for LWW, notes NTP drift, and mentions sticky sessions for read-your-writes. | Explains Hybrid Logical Clocks (HLC) + deterministic tie-breakers, compares HLC-LWW vs CRDTs vs application merge vs home-region pinning, handles deletes via tombstones, and implements cross-region read-after-write via `X-Client-Version` / `X-Server-Version` tokens with bounded wait or origin proxy. |
| **Partition Healing, Failover & Operations** | 15% | No plan for split-brain recovery, failback, or production testing; suggests full table dumps on reconnect. | Mentions background sync on recovery and basic failover health checks. | Details split-brain divergence vs quorum/fencing for CP data, durable queue sizing, Merkle-tree anti-entropy reconciliation, safe failback (catch-up + cache warm), expand-and-contract schema migrations, and recurring failover game days. |
| **Trade-offs & Communication** | 10% | Dogmatically chooses one pattern without trade-offs; disorganized narrative. | Explains active-active vs active-passive and latency vs consistency at a high level. | Structures a crisp 45–50 min walkthrough; explicitly identifies where async active-active loses (strict billing/inventory invariants, unfiltered PII residency) and recommends a hybrid tier per workload. |

---

## Red Flags

- **Proposing synchronous 2PC or cross-ocean Raft on every write** while promising `< 150 ms` p99 write latency and 99.999% availability.
- **Using raw NTP wall-clock timestamps for LWW** without recognizing clock skew and silent loss of newer writes.
- **Assuming DNS TTL changes provide instant failover**, ignoring sticky ISP and OS resolver caches.
- **Ignoring read-after-write anomalies** when a user fails over or roams across regions within the replication lag window.
- **Deleting rows without tombstones** or forgetting `N+1` capacity headroom and cold-cache impact during regional evacuation.
- **Replicating regulated EU PII globally** without mentioning regional cells or residency boundaries.

---

## Green Flags

- **Grounds async replication in network physics** (80–250 ms cross-ocean RTT vs `< 150 ms` write SLA) and derives exact replication bandwidth (~26 MB/s) and daily log volume (~2.2 TB/day per region).
- **Clearly defines CDC state ownership**: named source checkpoints plus idempotent target sinks guarantee no lost or duplicated replication batches across retries.
- **Selects conflict strategies per data type**: HLC-LWW (ideally per-field) for general records, CRDTs for counters/sets, and home-region pinning or consensus for strict financial invariants.
- **Solves read-after-write cleanly with causal version tokens** (`X-Client-Version` / `X-Server-Version`) instead of relying solely on fragile sticky cookies.
- **Thinks like an operator**: plans `N+1` capacity (<= 65% in 3 regions), Merkle-tree anti-entropy, tombstone grace periods, safe failback, expand-and-contract migrations, and regular chaos/failover drills.

---

## Quick Calibration Guide

| Weighted Score (1.0 – 5.0) | Rating | Recommendation |
|---|---|---|
| **4.3 – 5.0** | Strong Hire | Commands routing, CDC replication, HLC/CRDT trade-offs, version-token consistency, split-brain recovery, and operations |
| **3.4 – 4.2** | Hire | Solid active-active architecture with minor gaps in operational drills, residency, or edge-case recovery |
| **2.5 – 3.3** | Lean No Hire | Understands multi-region goals but misses clock drift, read-after-write tokens, or partition reconciliation |
| **1.0 – 2.4** | No Hire | Proposes synchronous WAN commits, ignores conflicts, or treats global replication as transparent |

---

*Use this rubric alongside [STRONG-ANSWER](./STRONG-ANSWER.md) for calibration and [PITFALLS](./PITFALLS.md) to spot common failure modes.*
