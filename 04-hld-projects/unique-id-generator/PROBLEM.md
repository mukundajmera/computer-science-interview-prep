# Unique ID Generator Problem

Design a distributed unique ID generator that issues globally unique, roughly time-ordered 64-bit numeric identifiers at high throughput with no cross-node coordination on the hot path.

> **Related docs:** [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [COMPARISON](./COMPARISON.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Problem Statement

Modern distributed systems—sharded relational databases, event streams, order ledgers, and microservice meshes—need globally unique primary keys across hundreds of independent writers. A single auto-incrementing database column becomes a write bottleneck and a single point of failure, while naive random 128-bit UUIDs double index size and fragment B-tree pages.

Your task is to design an ID generation service that evaluates the core strategy space (UUID v4, database ticket servers, range/segment allocation, ULID/UUIDv7 encodings, and Snowflake-style 64-bit layouts) and delivers a production-ready architecture capable of sustaining hundreds of thousands of IDs per second across multiple datacenters.

---

## Scope and Requirements

### Functional Requirements

1. **Globally unique 64-bit numeric IDs:** Every issued ID must be a unique, non-negative signed 64-bit integer (`BIGINT`-compatible) across all active nodes, restarts, and regions.
2. **Roughly time-ordered (sortable):** IDs generated later should sort numerically greater than IDs generated earlier—strictly monotonic within a single generator node and approximately monotonic across nodes within NTP clock-skew bounds.
3. **Single and batch generation:** Support both single-ID requests (`POST /api/v1/ids`) and bounded batch requests (`POST /api/v1/ids/batch`, up to 1,000 IDs per call) so bulk writers can amortize RPC overhead.
4. **No hot-path coordination:** Generating an ID must execute locally in memory without synchronous database writes or cross-datacenter consensus calls.
5. **Multi-datacenter operation:** Independent datacenters and availability zones must continue issuing unique IDs even during cross-region network partitions.

### Non-Functional Requirements

| Requirement | Target (Scenario Assumption) | Why It Matters |
|---|---|---|
| **Availability** | 99.999% | ID generation sits on the critical write path of every downstream service. |
| **Latency** | < 2 ms P99 over internal RPC (< 10 µs local bit assembly) | Must not add noticeable overhead to database inserts or event ingestion. |
| **Throughput** | 100,000 avg IDs/sec; 500,000+ peak IDs/sec globally | Rules out single-writer SQL tables under burst load. |
| **Uniqueness** | 100% collision-free across nodes, restarts, and clock adjustments | Duplicate primary keys cause silent overwrites or failed writes. |
| **Format** | Signed 64-bit integer (8 bytes raw; decimal string in JSON) | Compact B-tree primary keys; string serialization avoids JavaScript 53-bit truncation. |
| **Lifespan** | 69+ years from a custom epoch | Avoids early timestamp wraparound in a 41-bit millisecond field. |

---

## Scale Assumptions

All figures below are scenario assumptions used for back-of-the-envelope sizing in [DESIGN.md](./DESIGN.md):

- **Average global demand:** 100,000 IDs/sec across internal microservices.
- **Peak global demand (5× burst):** 500,000 IDs/sec.
- **Fleet topology:** Up to 32 datacenters × 32 active generator workers per datacenter = 1,024 concurrent nodes (10-bit node space).
- **Per-node sequence budget:** 12 bits = 4,096 IDs/ms = 4,096,000 IDs/sec ceiling per node.
- **Theoretical cluster ceiling:** 1,024 × 4,096,000 ≈ 4.19 billion IDs/sec.
- **Custom epoch lifespan:** 41 bits of milliseconds = $2^{41}$ ms ≈ 2.199 × $10^{12}$ ms ≈ 69.7 years from a custom epoch (for example, `2025-01-01T00:00:00Z`).
- **Peak outbound bandwidth:** 500,000 IDs/sec × 8 bytes ≈ 4 MB/s raw (or ~40 MB/s with ~80 bytes/ID JSON framing).

---

## Out of Scope

- **Cryptographic unpredictability:** Generated IDs are not session tokens, password-reset secrets, or unguessable public handles; callers needing opaque external IDs should hash, encrypt, or map them separately.
- **Strict global linearizability across datacenters:** Strict wall-clock ordering across regions would require synchronized atomic clocks or cross-region consensus on every ID; rough time ordering within NTP skew is sufficient.
- **Entity storage or ID-to-payload mapping:** The service only issues identifiers; downstream services store the records.
- **Custom vanity or human-readable slugs:** Short alphanumeric aliases belong to systems like a [URL Shortener](../url-shortener/PROBLEM.md).

---

## Clarifying Questions to Ask in an Interview

Ask these in the first 3–5 minutes to anchor the strategy choice before drawing boxes:

1. **Bit width and type:** "Must IDs fit in a signed 64-bit integer (`BIGINT`), or are 128-bit identifiers like UUIDv7 or ULID acceptable?"
2. **Ordering guarantee:** "Do we need strictly contiguous sequential numbers (no gaps), strict per-node monotonicity, or roughly time-ordered IDs across nodes?"
3. **Predictability and security:** "Will these IDs be exposed in public URLs or APIs where leaking order volume or creation timestamps is a concern?"
4. **Throughput and burst profile:** "What are the average and peak IDs/sec, and do bulk ingestion jobs need a batch endpoint?"
5. **Deployment topology:** "Is this single-region or multi-region active-active, and can we run a lightweight coordination store like etcd or ZooKeeper for startup leases?"
6. **Clock-skew policy:** "If a host's wall clock steps backward due to NTP, should that node briefly wait, return `503` so the load balancer retries on a peer, or advance a logical clock?"

---

## Related Reference Code and Sibling Pack

- Prototype progression in this pack: [`java/`](./java/) (`TicketServer.java`, `UUIDGen.java`, `Snowflake.java`) and [`python/`](./python/) (`v1_ticket.py`, `v2_uuid.py`, `v3_snowflake.py`).
- Deep Snowflake implementation view (ZooKeeper ephemeral sequential leases, injectable `Clock`, fail-fast `ClockMovedBackwardsException`): [Distributed Unique ID Generator (Snowflake)](../distributed-unique-id-snowflake/PROBLEM.md).
