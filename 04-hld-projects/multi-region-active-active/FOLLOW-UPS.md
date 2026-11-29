# Follow-Up Questions

Graduated interview follow-up questions for Multi-Region Active-Active Architecture—organized by Mid, Senior, and Staff levels—with concise, decision-oriented model answers.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [COMPARISON](./COMPARISON.md)

---

## Mid-level questions

### 1. How do you handle a scenario where a user travels from the US to the EU mid-session?

When the user writes in the US, the API returns an `X-Server-Version` header containing the write's Hybrid Logical Clock (`version_token`), which the client stores and sends back as `X-Client-Version` on subsequent requests. Once the user reconnects in the EU (or fails over mid-session), the EU API gateway compares the client's `version_token` against the local replica's replication checkpoint or row `hlc_timestamp`. If the EU region has already replicated past that HLC (normal lag is under 1 second), it serves the read locally in under 50 ms. If the EU replica is still behind, the gateway either waits briefly (bounded wait, e.g., 100–200 ms) for CDC catch-up or proxies that single read over the private backbone to the US origin region so the user never sees stale data.

### 2. Why can't we use synchronous cross-region writes across US, EU, and APAC?

The speed of light in fiber imposes an irreducible cross-ocean round-trip time of roughly 80 ms between US and EU and 150–250 ms between US/EU and APAC. A synchronous two-phase commit or cross-region quorum write requires at least one to two WAN round trips before acknowledging the client, which immediately breaks our `< 150 ms` p99 write latency target. Worse, any transient transoceanic link brownout or regional outage stalls writes globally, violating our 99.999% availability goal. Accepting writes locally and replicating asynchronously via durable CDC queues decouples user-facing write latency from intercontinental network physics.

### 3. How do you generate globally unique IDs across US, EU, and APAC without cross-region coordination?

Never use a centralized auto-increment sequence across regions because it reintroduces a single point of failure and a WAN round trip on every write. Instead, embed a unique `region_id` (and node/worker ID) inside each generated identifier—such as a 64-bit Snowflake-style ID (`timestamp | region_id | worker_id | sequence`) or a time-ordered UUIDv7 prefixed with region metadata. Because every region owns a disjoint partition of the ID space, all three regions generate collision-free IDs locally at 6.6K+ writes/sec with zero coordination. Time-ordered prefixes also preserve LSM-tree write locality and avoid random index fragmentation on disk.

### 4. How do you monitor and alert on replication lag across regions?

Instrument the CDC Replication Engine to emit per-pair lag metrics (`US->EU`, `US->APAC`, `EU->US`, etc.) measuring both **time lag** (difference between current wall time and the oldest unacknowledged event's HLC) and **backlog depth** (queued bytes and pending mutations). Track p50, p95, and p99 lag against our `< 1 s` normal SLA and alert in tiers: a warning when lag exceeds 2 seconds or queue disk usage passes 50%, and a page when lag breaches the RPO budget or a peer link stalls. Pair this with synthetic canary writes—periodically writing a heartbeat record in one region and measuring end-to-end visibility time in the other two—so alerts reflect real user-visible staleness rather than just internal queue offsets.

---

## Senior-level questions

### 5. If we need strict global serializability for billing or inventory transactions, how does this architecture change?

Async multi-master with HLC-LWW cannot safely enforce invariants like "account balance must stay non-negative" or "sell the last ticket once" because two concurrent writes in US and EU would both pass local checks and oversell. For that subset of data, split the workload: keep profiles, preferences, and sessions on the async active-active store, and move billing or inventory onto a **strongly consistent tier**. You have two main options: either pin each account or SKU to a single **home region** that owns all authoritative mutations (accepting +1 WAN RTT for roaming writes), or use a consensus-backed distributed SQL store (Spanner/CockroachDB-style Paxos/Raft groups) with cross-region quorum commits, explicitly trading write latency for linearizability and zero RPO.

### 6. Explain how you would handle schema migrations in an active-active environment.

In an active-active cluster, you cannot stop all three regions simultaneously for a locking migration, and replication streams will carry both old and new payload versions during a rolling deploy. Use the **expand-and-contract** pattern: first add new columns or fields as nullable/optional across all regions and ensure CDC consumers ignore unknown fields (forward compatibility). Next, deploy application code that dual-writes or reads both old and new formats while backfilling existing rows asynchronously in throttled batches so backfill does not saturate the ~26 MB/s cross-region replication links. Only after every region and replication queue has drained old-format events do you remove the legacy code paths and drop the deprecated column.

### 7. Why do deletes need tombstones in active-active replication, and what happens if tombstones are purged too early?

In an asynchronous multi-master store, simply erasing a row locally leaves no record to replicate to peer regions, so the deleted row either survives in EU/APAC or gets resurrected back into the US during the next anti-entropy sync. Instead, a delete writes a **tombstone** record (`tombstone = true` with an `hlc_timestamp`) that replicates through CDC just like an update and wins over older writes via HLC-LWW. Tombstones must be retained longer than the worst-case partition or anti-entropy repair window (for example, `gc_grace_seconds` of several days). If compaction purges a tombstone before a partitioned region reconnects, the surviving old copy from the partitioned region will overwrite the deletion and cause "zombie" data resurrection.

### 8. How do you plan regional failover and failback without triggering a cascading outage?

A naive failover dumps 100% of a dead region's traffic onto surviving regions whose caches are cold and whose CPU is already near peak, knocking over the whole global service. In our 3-region topology (`US`, `EU`, `APAC`), keep each region provisioned to run at or below **~60–65% peak utilization** (`N+1` headroom) so any two surviving regions can absorb the third region's ~33K QPS without saturating. When failing over, shed non-critical background jobs, ramp traffic or apply edge rate-limiting while caches warm up, and avoid hair-trigger automatic toggles that cause route flapping. During **failback**, do not immediately re-advertise Anycast BGP routes for the recovered region until its CDC queues have caught up, Merkle-tree anti-entropy has reconciled missed mutations, and local caches are pre-warmed.

---

## Staff-level questions

### 9. How do you satisfy strict regional data residency (such as EU GDPR) inside a multi-region active-active architecture?

Unfiltered global multi-master replication copies EU personal data into US and APAC disks, violating regional data localization rules. The Staff-level pattern is **regional cellular partitioning (home-region cells)**: keep all EU users' PII tables strictly inside EU regions (replicated across multiple EU availability zones or two EU regions for HA), and replicate only a lightweight, non-PII global routing directory (`user_id -> home_cell`) worldwide. When an EU user travels to the US, the US Anycast edge terminates TLS locally for fast connection setup and proxies the authenticated request over an encrypted private backbone to the EU cell without persisting PII outside Europe. Non-PII global reference data (catalogs, feature flags) still replicates active-active everywhere.

### 10. Walk through a prolonged network partition (split-brain) between US and EU/APAC—how do you bound risk and reconcile cleanly?

When the WAN link isolates the US from EU and APAC, our AP active-active design lets both sides continue serving local writes, while durable CDC replication queues buffer mutations on disk (at ~26 MB/s ≈ 2.2 TB/day per region, disks must be sized for multi-day outage headroom or spill to object storage). To prevent unbounded queue exhaustion, alert when disk backlog crosses 50% and fall back from live log shipping to snapshot/Merkle-tree catch-up if the retention window wraps. For any subset of keys requiring strict single-writer semantics (like home-region billing locks), use an **odd-number quorum or external witness** plus monotonic **fencing tokens** so only the majority side commits writes and the isolated minority fails closed. Once connectivity returns, CDC drains queued batches idempotently, and background anti-entropy exchanges Merkle trees per token range to detect and merge any missed keys using `hlc_timestamp`.

### 11. How do you design and run continuous failure drills (game days) to prove 99.999% availability and RPO/RTO targets?

Five nines allows only ~5.26 minutes of total downtime per year, so untested failover runbooks virtually guarantee an SLA breach during a real outage. Run scheduled, progressive **regional evacuation drills** in production during controlled windows: first shift 5–10% of synthetic and canary traffic away from a region via Anycast/gateway weights, validate latency, error rates, and `X-Client-Version` read-after-write hit rates, and then execute a full regional drain to verify `N+1` capacity headroom and cold-cache behavior. Pair traffic drills with automated chaos injection—artificially delaying CDC replication links to test lag alerts and bounded-wait fallbacks, injecting clock skew to verify HLC monotonicity, and auditing post-drill RTO (target seconds) and RPO (target < 1 s) against concrete SLOs.

### 12. When a record has high concurrent write contention across regions, how do you prevent HLC-LWW from silently losing user edits?

Even with perfect Hybrid Logical Clocks, whole-row LWW discards one user's update whenever US and EU edit different fields of the same record concurrently. First, narrow the conflict granularity from whole-row LWW to **per-column / per-field LWW** (supported natively in wide-column stores like Cassandra/ScyllaDB) so concurrent edits to `email` and `avatar_url` both survive cleanly. Second, replace LWW with **CRDTs** (such as PN-Counters or OR-Sets) for naturally mergeable fields like counts, tags, or cart items. Third, for complex nested entities where neither per-field LWW nor CRDTs preserve intent, store **vector-clock / dotted-version-vector siblings** and run deterministic application-level merge logic on read, logging conflict rates per keyspace to catch unexpected contention spikes.

---

*See [STRONG-ANSWER](./STRONG-ANSWER.md) for the full time-boxed interview walkthrough and [Multi-Region Active-Active Interview Q&A](../../03-hld-concepts/multi-region-active-active/INTERVIEW-QA.md) for additional concept-level questions.*
