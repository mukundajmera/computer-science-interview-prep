# Common Pitfalls

The top mistakes candidates make when designing a Multi-Region Active-Active system—why each breaks global latency, correctness, or availability, and what to design instead.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## 1. Relying on Raw Physical Wall Clocks (NTP) for Last-Write-Wins

- **Pitfall**: Using standard wall-clock timestamps (`System.currentTimeMillis()`) across US, EU, and APAC to decide which concurrent write wins.
- **Why it hurts**: NTP-synchronized clocks routinely drift by 1–50 ms (or jump during slews and VM pauses); an older write from a region whose clock runs ahead silently overwrites a chronologically newer write.
- **Better**: Use **Hybrid Logical Clocks (HLC)**—combining physical time with a monotonic logical counter and deterministic `region_id` tie-breaker—so causality is preserved, and move mergeable fields to per-column LWW or CRDTs.

## 2. Attempting Synchronous Cross-Region Writes Over the WAN

- **Pitfall**: Proposing two-phase commit (2PC) or synchronous cross-ocean replication on every user write across US, EU, and APAC.
- **Why it hurts**: Intercontinental fiber RTT (80–250 ms) guarantees that synchronous commits violate the `< 150 ms` p99 write latency target and turn any transoceanic link brownout into a global write outage.
- **Better**: Commit writes locally in the receiving region and replicate asynchronously via a durable **CDC Replication Engine**, reserving synchronous consensus or home-region locking strictly for narrow strong-consistency workloads like billing.

## 3. Assuming GeoDNS Gives Instant Regional Failover

- **Pitfall**: Relying solely on DNS record updates to shift traffic out of a failed region in seconds.
- **Why it hurts**: Recursive ISP resolvers, corporate proxies, and client OS caches routinely ignore low TTLs (30–60 s), keeping users pinned to a dead region for minutes and breaking a 99.999% availability SLA.
- **Better**: Terminate global ingress with **Anycast BGP** at the edge (withdrawing routes in seconds when a region fails) and pair it with health-checked application gateways that can proxy over the private backbone.

## 4. Ignoring Unbounded Replication Queues During Prolonged Partitions

- **Pitfall**: Streaming cross-region mutations through in-memory queues or undersized disks without calculating outage backlog growth.
- **Why it hurts**: At ~26 MB/s (~2.2 TB/day per region), a multi-hour or multi-day network partition fills local CDC disks, crashing replication brokers or forcing log truncation that causes permanent silent divergence.
- **Better**: Size durable CDC queues with multi-day disk headroom (or spill to object storage), alert on lag and disk utilization, and pair queue recovery with **Merkle-tree anti-entropy** scans when the partition heals.

## 5. Forgetting Read-After-Write Consistency Across Failover or Roaming

- **Pitfall**: Assuming async replication under 1 second is "fast enough" so users will not notice stale reads.
- **Why it hurts**: If a user updates a profile in the US and immediately refreshes after a route shift to the EU 100 ms later, they see their old data—an immediately visible correctness bug.
- **Better**: Return an `X-Server-Version` **version token** (the write's HLC) on every mutation and send it as `X-Client-Version` on reads; if the serving region is behind that token, wait briefly for catch-up or proxy the read to the origin region.

## 6. Under-Provisioning Failover Capacity Headroom and Ignoring Cold Caches

- **Pitfall**: Running all three regions at 85–90% utilization during normal traffic to save cloud spend.
- **Why it hurts**: When one region fails and its ~33K QPS spills into the two surviving regions, sudden 50% traffic surges plus cold caches push surviving regions past 100% CPU and trigger a cascading global outage.
- **Better**: Enforce `N+1` capacity headroom (keep each of the 3 regions below ~60–65% peak utilization), shed non-critical work during failover, and pre-warm caches before failing back.

## 7. Treating All Workloads with One Conflict Model (Whole-Row LWW Everywhere)

- **Pitfall**: Applying whole-row LWW blindly to counters, shopping carts, collaborative edits, and financial balances.
- **Why it hurts**: Whole-row LWW silently drops concurrent updates to different fields, loses increments on counters, and allows double-spends on balance checks.
- **Better**: Match the conflict strategy to the data type—per-field HLC-LWW for independent attributes, **CRDTs** for counters/sets, **application merge** for complex objects, and **home-region pinning** or consensus for strict financial invariants.

## 8. Violating Data Residency with Unfiltered Global Replication

- **Pitfall**: Replicating every user table asynchronously across US, EU, and APAC without checking regional privacy laws.
- **Why it hurts**: Copying regulated EU personal data (GDPR) onto US or APAC disks creates an immediate legal and compliance violation that cannot be patched easily after launch.
- **Better**: Partition regulated user data into **regional home cells** (keeping EU PII strictly inside EU regions) and replicate only non-PII global routing metadata or anonymized aggregates worldwide.

## 9. Using Auto-Increment Primary Keys Across Regions

- **Pitfall**: Generating sequential integer IDs independently in each region or calling a central ID generator over the WAN.
- **Why it hurts**: Independent counters collide across regions during CDC merge (overwriting unrelated users' records), while a central generator adds a cross-ocean RTT and a single point of failure.
- **Better**: Generate **globally unique, coordination-free IDs** locally using region-prefixed Snowflake IDs (`timestamp | region_id | worker_id | seq`) or UUIDv7.

## 10. Deleting Rows Without Tombstones and Failing to Fence Split-Brain Writers

- **Pitfall**: Hard-deleting rows locally without tombstones, and assuming a partitioned region will automatically stop accepting conflicting writes.
- **Why it hurts**: Hard deletes fail to propagate or get resurrected as "zombie" records during anti-entropy sync; un-fenced leaders in CP/home-region tiers corrupt state during split-brain.
- **Better**: Represent deletes as replicated **tombstones** retained past the anti-entropy grace period (`tombstone = true` + `hlc_timestamp`), and use monotonic **fencing tokens** with an odd-node quorum or witness for any single-writer tier.

## 11. Skipping Production Failover Drills and Failback Runbooks

- **Pitfall**: Designing active-active on paper without testing regional evacuation, failback reconciliation, or backward-compatible schema migrations.
- **Why it hurts**: Untested failover paths break under real incident pressure (misconfigured BGP weights, stale schema consumers, or premature failback serving stale data before anti-entropy finishes).
- **Better**: Schedule regular **regional failover game days**, enforce expand-and-contract schema migrations, and gate failback on verified CDC catch-up and cache warming.

---

## Quick checklist

- [ ] Did I state the 3-region traffic math (100K QPS global 80/20 R/W, ~6.6K writes/s per region, ~26 MB/s cross-region bandwidth, ~2.2 TB/day replication logs)?
- [ ] Did I justify Anycast BGP over GeoDNS for fast failover and note how gateways handle user/data affinity?
- [ ] Did I explain why synchronous cross-region writes fail `< 150 ms` p99 latency due to WAN RTT physics?
- [ ] Did I compare LWW with Hybrid Logical Clocks (HLC), CRDTs, application merge, and per-key home-region pinning?
- [ ] Did I guarantee read-after-write consistency across failover using `X-Client-Version` / `X-Server-Version` tokens?
- [ ] Did I state explicit RTO (seconds) and RPO (< 1 s async lag) targets plus `N+1` regional capacity headroom (<= 65% in 3 regions)?
- [ ] Did I cover split-brain behavior, durable CDC queues with idempotent sinks, tombstones, and Merkle-tree anti-entropy recovery?
- [ ] Did I address globally unique coordination-free IDs (region-prefixed Snowflake / UUIDv7) and regional data residency cells?
- [ ] Did I cover safe failback (catch-up + cache warm before re-entry), expand-and-contract schema migrations, and regular failover drills?

---

*See [RUBRIC](./RUBRIC.md) for how these mistakes impact interview scoring and [STRONG-ANSWER](./STRONG-ANSWER.md) for a complete worked solution.*
