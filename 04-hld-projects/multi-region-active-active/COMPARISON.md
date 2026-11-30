# Architecture Comparisons

How a multi-region active-active architecture compares to active-passive failover, home-region cellular pinning, and globally synchronous consensus databases—plus routing and conflict-resolution trade-offs, with a clear recommendation and when each option loses.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Multi-Region Topology Comparison

| Feature | Active-Active Async Multi-Master | Active-Active with Home-Region Pinning | Active-Passive (Warm Standby) | Globally Synchronous Consensus (Spanner-style) |
|---|---|---|---|---|
| **Write Latency** | Low (< 150 ms p99; local to US/EU/APAC) | Low for users in home region; +1 WAN RTT (~80–250 ms) while roaming | Low in primary region; high (+1 WAN RTT) for distant continents | High (1–2 cross-ocean WAN RTTs for quorum commit, often 150–300+ ms) |
| **Read Latency** | Low (< 50 ms p99 local read) | Low locally (stale-free in home region) | Low via local read replicas (eventual) or high if routed to primary | Low for bounded-stale reads; higher for strictly linearizable reads |
| **Consistency Model** | Eventual / Causal (with HLC + version tokens) | Strong per key/user within home region | Strong in primary; async lag to standby | External consistency / strict linearizability globally |
| **Conflict Resolution** | Required (HLC-LWW, CRDTs, or app merge) | None during normal operation (single owning region per key) | Trivial (single primary serializes all writes) | None (Paxos/Raft quorum serializes commits) |
| **Failover Speed (RTO)** | Near-instant (seconds via Anycast BGP shift) | Seconds to minutes (requires home-region reassignment or proxy) | Minutes (detect outage, promote standby, re-point traffic) | Automatic seconds-level quorum leader election if majority survives |
| **Data Loss Risk (RPO)** | Unreplicated local writes (< 1 s normal lag) | Unreplicated home-region writes during sudden region loss | Replication lag at failover moment | Zero committed data loss (RPO = 0) |
| **Data Residency Fit** | Poor for raw PII (replicates everywhere unless filtered) | Excellent (EU users stay strictly inside EU cells) | Poor for global multi-jurisdiction residency | Good when configured with per-row placement constraints |
| **Resource Utilization** | High (all 3 regions serve writes; run <= 65% for N+1 headroom) | High (each cell serves its regional users) | Lower (standby region sits idle or read-only) | High hardware + cross-region bandwidth overhead |

---

## Routing Layer: Anycast BGP vs GeoDNS vs Home-Region Gateway

| Dimension | Anycast BGP | GeoDNS (Latency/Geo Routing) | Application Home-Region Routing |
|---|---|---|---|
| **Failover Speed** | Seconds (withdraw BGP route from failed PoP/region) | Slow (bounded by DNS TTLs and sticky ISP/OS resolvers) | Instant at gateway once health check trips |
| **TCP Session Stability** | Mid-flight BGP flaps can reset long-lived connections unless edge proxies terminate TCP | Stable once resolved to a regional VIP | Stable; gateway proxies over private backbone |
| **Data Affinity** | Routes to topologically nearest region, unaware of user ID | Routes by resolver IP (can misplace VPN/corporate users) | Inspects user/tenant ID or `X-Client-Version` to route accurately |
| **Best Role** | Global edge ingress and fast regional failover | Simple coarse routing when Anycast is unavailable | Enforcing home-region ownership, residency, and read-after-write |

---

## Conflict Resolution: HLC-LWW vs CRDTs vs Application Merge

| Strategy | How It Converges | Data Loss Risk | Best Fit | Where It Loses |
|---|---|---|---|---|
| **LWW with HLC** | Highest `(physical_time, logical_counter, region_id)` wins deterministically | Drops concurrent edits to sibling fields on the same record | User profiles, preferences, session metadata, simple KV records | Collaborative documents, financial ledgers, multi-field concurrent merges |
| **CRDTs (State or Op-based)** | Commutative, associative, idempotent merge rules built into data types | None for supported operations (adds/increments) | Counters, likes, presence, shopping carts, collaborative sets | Arbitrary business invariants (for example, `balance >= 0`, unique seat booking) |
| **Application Merge (Siblings / Vector Clocks)** | Store concurrent versions and merge via domain rules or user prompt | Minimal; preserves both intents | Shopping carts, calendar events, document branches | High write-conflict rates (sibling explosion) and extra client complexity |

---

## Recommendation & When Each Option Loses

- **Recommended for this problem (US/EU/APAC, < 50 ms p99 reads, < 150 ms p99 writes, 99.999% availability, < 1 s lag):** Use **Anycast BGP edge routing + asynchronous multi-master replication via CDC + HLC-based LWW** for general records, paired with **client `X-Client-Version` tokens** for read-after-write consistency and **Merkle-tree anti-entropy** for partition healing (see [DESIGN](./DESIGN.md)). Add **per-key home-region cells** for any regulated PII or low-conflict user data, and **CRDTs** for counters or sets.
- **When Async Active-Active (LWW) loses:**
  - **Strict global invariants** (financial double-entry ledgers, unique inventory allocation, seat reservations): use a globally synchronous consensus database (Spanner/CockroachDB-style) or single-writer home-region locking.
  - **Strict regional data residency (GDPR/local PII laws):** Unfiltered global replication violates compliance; switch to **home-region cellular partitioning** and replicate only non-PII routing metadata.
  - **Small teams or low-latency-insensitive workloads:** Active-passive warm standby avoids conflict-resolution bugs, N+1 cross-region capacity tax, and continuous failover-drill overhead.
- **When Active-Passive loses:** Global users outside the primary continent suffer 80–250 ms cross-ocean write latency, and regional outages incur minutes of RTO during standby promotion.
- **When Globally Synchronous Consensus loses:** Physics (speed-of-light WAN RTT across US–EU–APAC) pushes p99 write latency above the 150 ms budget and reduces write availability if a network partition isolates a region from quorum.

---

*For deeper conceptual background, see [Multi-Region Active-Active Theory](../../03-hld-concepts/multi-region-active-active/THEORY.md) and [Database Replication Theory](../../03-hld-concepts/database-replication/THEORY.md).*
