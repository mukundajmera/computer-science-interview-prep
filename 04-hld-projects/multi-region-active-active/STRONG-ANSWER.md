# Multi-Region Active-Active — Strong Answer

A time-boxed 45–50 minute worked model answer for Multi-Region Active-Active Architecture in interview order—covering requirements, replication bandwidth math, APIs, data model, routing, conflict resolution, split-brain recovery, and trade-offs.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Time Allocation (45–50 Minutes)

| Phase | Duration | Focus |
|---|---|---|
| 1. Clarify Requirements & SLOs | 5 min | Regions (US/EU/APAC), RTO/RPO, latency, consistency, residency |
| 2. Capacity & Bandwidth Estimation | 5 min | QPS split, cross-region replication bandwidth, log storage, N+1 headroom |
| 3. API & Data Model | 10 min | Version-token headers, HLC + tombstone schema, coordination-free IDs |
| 4. Core Architecture | 12 min | Anycast BGP, Gateway, Local Multi-Master DB, CDC Replication Engine |
| 5. Deep Dives | 10 min | HLC-LWW vs CRDTs vs home region, read-after-write, split-brain & residency |
| 6. Failure Modes, Drills & Wrap-up | 5 min | Failover/failback, game days, trade-offs, 60–90s closing |

---

## 1. Clarify Requirements & SLOs (5 min)

### Clarifying Questions
1. "Which regions must be active simultaneously—US, EU, and APAC—and is traffic roughly balanced across them?"
2. "What are our read/write p99 latency targets (`< 50 ms` reads, `< 150 ms` writes) and availability target (99.999%)?"
3. "Do we need strict global serializability (like financial ledgers), or is eventual/causal consistency with per-user read-after-write acceptable?"
4. "What are our acceptable **RTO** (recovery time objective—seconds) and **RPO** (recovery point objective—`< 1 s` unreplicated lag) during a full regional outage?"
5. "Are there data residency rules (such as EU GDPR) that forbid replicating raw PII out of a region?"

### Agreed Scope & Targets
- **Functional:** Geographic routing across US, EU, APAC; local low-latency reads and writes; near real-time async cross-region replication; deterministic conflict resolution; per-user read-after-write consistency; graceful partition recovery.
- **Non-Functional:** 99.999% availability (~5.26 min/year downtime budget), p99 read `< 50 ms`, p99 write `< 150 ms`, normal cross-region replication lag `< 1 s`, RTO in seconds, RPO `< 1 s`.

---

## 2. Capacity & Bandwidth Estimation (5 min)

All figures below are illustrative scenario assumptions consistent with [DESIGN](./DESIGN.md):

### Global Traffic & Per-Region Load
```text
Global traffic attempts:   100,000 QPS (80% reads = 80K QPS, 20% writes = 20K QPS)
Even 3-region split:       ~33.3K total QPS per region (~26.7K reads/s, ~6.6K successful writes/s)
N+1 failover headroom:     If 1 of 3 regions fails, remaining 2 regions absorb 50K QPS each (1.5× normal).
                           Target <= 60–65% normal peak utilization per region so failover stays safe.
```

### Cross-Region Replication Bandwidth & Log Storage
```text
Average mutation payload:  2 KB per record
Peer fan-out (3 regions):  Each region receives writes from 2 peer regions (2× local write rate)
Inbound repl bandwidth:    6,600 writes/s × 2 peers × 2 KB = ~26.4 MB/s (~26 MB/s, ~210 Mbps) per region
Outbound repl bandwidth:   6,600 local writes/s × 2 peers × 2 KB = ~26.4 MB/s per region
Replication log storage:   26 MB/s × 86,400 sec/day ≈ 2.25 TB/day (~2.2 TB/day) per region
3-day partition buffer:    2.2 TB/day × 3 days ≈ 6.6 TB durable CDC queue headroom per region
```

**Design impact:** ~26 MB/s fits comfortably on dedicated inter-region links, but durable CDC queues must hold terabytes of backlog to survive prolonged WAN partitions without crashing brokers or dropping mutations.

---

## 3. API & Data Model (10 min)

### Core APIs
```http
POST /api/v1/records
Header: X-Client-Version: <hlc_version_token>
Body: { "id": "<region_prefixed_id>", "data": { ... } }
Response: 200 OK | Header: X-Server-Version: <new_hlc_token>

GET /api/v1/records/{id}
Header: X-Client-Version: <hlc_version_token>
Response: 200 OK | Header: X-Server-Version: <record_hlc_token>

POST /api/v1/internal/replicate
Body: { "region": "US", "batch_id": "...", "mutations": [ ... ] }
```

### Data Model & ID Generation
- **`UserRecord(id, data, hlc_timestamp, origin_region, tombstone)`** stored in a wide-column / LSM-backed distributed key-value store (such as Cassandra or ScyllaDB) with native per-column timestamps and tunable local quorum consistency (`LOCAL_QUORUM`).
- **`ReplicationCheckpoint(target_region, last_hlc_synced)`** tracks CDC progress per peer region.
- **Globally unique IDs:** Generate coordination-free IDs locally using a 64-bit region-prefixed Snowflake scheme (`41-bit timestamp | 4-bit region_id | 7-bit worker_id | 12-bit sequence`) or UUIDv7 so US, EU, and APAC never collide and LSM writes stay append-friendly.
- **Tombstones for deletes:** Deletes set `tombstone = true` with an `hlc_timestamp` and are retained past the anti-entropy grace window so offline/partitioned regions do not resurrect deleted records.

---

## 4. Core Architecture (12 min)

```text
Global Users (US / EU / APAC)
    │
    ▼
Anycast BGP Edge PoPs (seconds-level route withdrawal on region failure)
    │
    ▼
Regional API Gateway (validates X-Client-Version; enforces home-region / RYW)
    │
    ▼
Local Multi-Master DB (LOCAL_QUORUM write < 150ms, read < 50ms)
    │  Change Data Capture (CDC)
    ▼
Durable CDC Replication Engine (named source checkpoints + retry queues)
    │  POST /api/v1/internal/replicate (idempotent sink, ~26 MB/s)
    ▼
Peer Regions (US <-> EU <-> APAC) + Background Merkle-Tree Anti-Entropy
```

- **Why avoid synchronous cross-region writes:** Fiber RTT across oceans is 80–250 ms; a synchronous 2PC or global Raft commit breaks our `< 150 ms` p99 write SLA and turns WAN blips into global downtime.
- **Routing:** Anycast BGP routes users to the nearest healthy region without GeoDNS TTL cache lag; the regional gateway inspects `X-Client-Version` (and user home-region metadata when residency applies).
- **CDC state ownership:** The CDC Replication Engine owns replication offsets and checkpoints; pairing durable source checkpoints with an idempotent sink at the peer database guarantees exactly-once end-to-end replication across retries and timeouts.

---

## 5. Deep Dives (10 min)

### 5a. Conflict Resolution: HLC-LWW vs CRDTs vs Application Merge vs Home Region
- **Default (`UserRecord`):** **Last-Write-Wins with Hybrid Logical Clocks (HLC)**. Physical NTP clocks drift by 1–50 ms; HLC combines physical time with a logical counter and deterministic `region_id` tie-breaker to preserve causality without centralized coordination. Prefer per-column HLC-LWW over whole-row LWW so concurrent edits to different fields both survive.
- **Mergeable types (counters, tags, carts):** Use **CRDTs** (PN-Counters, OR-Sets) so concurrent regional updates converge without silent data loss.
- **Complex concurrent edits:** Retain vector-clock siblings and run **application-level merge** on read.
- **Strict invariants & data residency:** Assign a **home region** per user/account (regional cell). EU users' PII stays strictly inside EU regions; only a non-PII routing directory (`user_id -> home_region`) replicates globally, and roaming users proxy over the private backbone.

### 5b. Replication Lag & Read-Your-Writes
- On write, the server returns `X-Server-Version` (the write's HLC).
- On subsequent reads, the client sends `X-Client-Version`.
- If the handling region's local state (or checkpoint for `origin_region`) is `>= X-Client-Version`, serve locally in `< 50 ms`. If behind (due to failover or `< 1 s` replication lag), perform a bounded wait (e.g., 100–200 ms) or proxy the single read to `origin_region` over the private backbone.

### 5c. Split-Brain & Anti-Entropy Partition Recovery
- **AP data:** Isolated regions continue serving local writes while durable CDC queues buffer mutations (~2.2 TB/day per region). When the link heals, queues drain idempotently and background **Merkle-tree anti-entropy** compares key-range hashes across regions to repair any missed updates using `hlc_timestamp`.
- **CP / home-region data:** Require an odd-region quorum or external witness plus monotonic **fencing tokens** so an isolated minority region fails closed instead of accepting divergent authoritative writes.

---

## 6. Failure Modes, Drills & Trade-offs (5 min)

### Regional Failover, Failback & Failure Drills
- **Failover:** Withdraw Anycast BGP routes from the unhealthy region (seconds-level RTO); surviving two regions absorb 1.5× traffic using reserved `N+1` headroom (<= 65% normal utilization) while shedding non-critical background jobs to protect cold caches.
- **Failback:** Keep the recovered region dark to public traffic until CDC backlog drains, Merkle-tree anti-entropy finishes, and local caches are warmed—preventing stale reads on re-entry.
- **Failure drills:** Run recurring regional evacuation game days, synthetic cross-region lag canaries, clock-skew tests, and expand-and-contract schema migrations so 99.999% availability is verified continuously rather than assumed.

### Key Trade-offs
| Decision | Choice | Trade-off |
|---|---|---|
| Routing | Anycast BGP + Gateway routing | Instant failover without DNS cache lag; requires edge TCP termination and gateway affinity logic |
| Replication | Async Multi-Master via CDC | Meets `< 150 ms` p99 write SLA and 99.999% availability; accepts `< 1 s` RPO and write conflicts |
| Conflict Resolution | HLC-LWW (default) + CRDTs / Home Region per workload | Simple generic model without global locks; whole-row LWW can drop concurrent edits if not scoped per field |
| Capacity | `N+1` headroom (<= 65% per region) | Prevents cascading failover outages; adds ~35% steady-state infrastructure cost |

---

## 60-90 Second Wrap-Up

**Say:** "To achieve sub-50ms latency for a globally distributed user base while surviving regional outages, we implemented a multi-region active-active architecture."

**Say:** "Traffic is routed to the closest healthy region using Anycast BGP, allowing immediate, network-level failover without DNS propagation delays."

**Say:** "To keep write latency low, we accept writes locally in each region and replicate them asynchronously. We explicitly trade strict consistency for availability and speed, resolving concurrent cross-region writes using Last-Write-Wins powered by Hybrid Logical Clocks."

**Say:** "To ensure a seamless user experience, we maintain read-after-write consistency by passing version tokens to the client. If a network partition occurs, regions operate independently, relying on durable replication queues and background anti-entropy processes to reconcile data safely once connectivity is restored."

---

*See [RUBRIC](./RUBRIC.md) for how this answer maps to scoring criteria and [PITFALLS](./PITFALLS.md) for common mistakes to avoid.*
