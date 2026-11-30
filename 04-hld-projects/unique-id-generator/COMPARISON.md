# Comparison

A side-by-side comparison of the major distributed ID generation strategies—covering bit size, coordination, B-tree index locality, failure modes, and exactly when each strategy loses.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Strategy Comparison Matrix

| Dimension | UUID v4 (Random) | DB Auto-Increment / Ticket Server | Range / Segment Allocation | UUIDv7 / ULID | Snowflake-Style (64-Bit) |
|---|---|---|---|---|---|
| **Bit width & format** | 128-bit binary / 36-char hex string | 64-bit `BIGINT` | 64-bit `BIGINT` | 128-bit binary (ULID: 26-char Base32; UUIDv7: 36-char hex) | 64-bit signed `BIGINT` (8 bytes) |
| **Time-sortable** | No (purely random) | Strictly per server; approximate across stepped shards | Per-segment only; interleaved across nodes | Yes (48-bit ms timestamp, ~8,900 yrs) | Yes (41-bit ms timestamp, ~69.7 yrs) |
| **Hot-path coordination** | None (fully local) | Every ID hits DB write lock | None per ID; async DB fetch per segment (e.g., every 10K IDs) | None (fully local) | None per ID; startup/heartbeat lease in etcd/ZK |
| **Peak throughput ceiling** | Virtually unlimited (CPU-bound RNG) | Low-to-moderate (DB write IOPS / lock contention) | Very high (RAM increment between segment fetches) | Virtually unlimited (local clock + RNG) | 4,096 IDs/ms/node (4.096M/s/node; ~4.19B/s at 1,024 nodes) |
| **B-tree index locality** | Poor (random page splits, buffer-pool thrashing) | Excellent (append-only right edge) | Good (append-mostly per node; mild interleaving) | Good (time-prefixed right-edge appends; 2× key size) | Excellent (compact 8-byte right-edge appends) |
| **Clock-skew sensitivity** | None | None | None | Low (random tail prevents duplicates; ordering blurs on rollback) | High (must guard backward clock steps to prevent duplicates) |
| **Volume / time leakage** | None (opaque) | High (exact sequential count) | High (sequential per segment) | Medium (exposes ms timestamp; hides exact volume) | Medium (exposes ms timestamp, DC/worker ID, coarse rate) |
| **Operational complexity** | Minimal | Low (single DB) to Medium (stepped multi-master) | Medium (segment DB + double-buffer prefetch) | Minimal | Medium (etcd/ZK worker leases, NTP slew, epoch plan) |

---

## Deep-Dive Comparisons

### UUID v4 vs. UUIDv7 / ULID (128-Bit Coordination-Free Family)

Both eliminate worker-ID leases and central databases, making them attractive when 128-bit keys are acceptable:

- **UUID v4** (`java/UUIDGen.java`, `python/v2_uuid.py`) distributes writes uniformly across the entire keyspace. In clustered B-tree engines (such as InnoDB or PostgreSQL primary indexes), random inserts land on cold interior pages, trigger frequent 50% page splits, increase write amplification, and evict hot working sets from the buffer pool.
- **UUIDv7 and ULID** keep 128 bits but place a 48-bit millisecond timestamp in the most-significant bits and 74–80 bits of randomness in the trailing bits. Inserts cluster at the right edge of the B-tree while preserving zero-coordination generation.
- **Why both still lose here:** Every primary key and every secondary index entry (which stores the primary key in clustered tables) doubles from 8 bytes to 16 bytes (or 26–36 bytes if stored as text), violating the strict 64-bit `BIGINT` requirement in [DESIGN.md](./DESIGN.md).

### DB Ticket Server vs. Range / Segment Allocation

- **Stepped Ticket Servers** (`auto_increment_increment = N`, `auto_increment_offset = k`, modeled in minimal form by `java/TicketServer.java` and `python/v1_ticket.py`) require a database transaction for every ID. At 500K peak IDs/sec, lock contention and replication lag make them unviable, and changing `N` to add shards is operationally risky.
- **Range / Segment Allocation** fixes the per-ID bottleneck by leasing blocks of IDs (for example, 10,000 at a time) from a tiny database table and serving them from memory with asynchronous double-buffering at 80% consumption.
- **Where Range Allocation beats Snowflake:** Zero sensitivity to NTP clock rollbacks, no 1,024-node cap, and clean namespace isolation per business table (`biz_tag`).
- **Where Range Allocation loses to Snowflake:** IDs do not encode creation time (so range queries by ID do not map cleanly to time windows), multi-region active-active requires pre-partitioned ranges or cross-region segment fetches, and sequential IDs leak exact business volume if exposed externally.

### Snowflake-Style vs. Everything Else

Snowflake (`java/Snowflake.java`, `python/v3_snowflake.py`) occupies the sweet spot for high-throughput relational and distributed systems that mandate 64-bit `BIGINT` keys and time ordering:

- **Storage efficiency:** 8 bytes per key keeps B-tree fan-out high and secondary indexes compact.
- **Multi-region autonomy:** Dedicating 5 bits to `datacenter_id` (0–31) gives up to 32 regions disjoint ID spaces with zero cross-region coordination.
- **Trade-off accepted:** You must manage 10-bit worker leases (etcd/ZooKeeper with local expiry fencing), guard against backward clock jumps, and plan for the 69.7-year 41-bit timestamp horizon.

---

## Recommendation and When Each Strategy Loses

**Default recommendation for this problem:** **Snowflake-style 64-bit IDs** (1 sign + 41 timestamp + 5 DC + 5 worker + 12 sequence), backed by etcd/ZooKeeper worker leases and slew-only NTP, as detailed in [DESIGN.md](./DESIGN.md).

Pick a different strategy—or expect your chosen strategy to lose—in these concrete situations:

| Strategy | When It Loses |
|---|---|
| **Snowflake-style (64-bit)** | Loses when you cannot run a lease coordinator (serverless/ephemeral functions with > 1,024 concurrent instances), when untrusted client devices must generate IDs offline, when strict gapless numbering is legally required (invoices), or when 128-bit keys are already allowed and you want zero clock/lease ops. |
| **UUID v4** | Loses as a clustered B-tree primary key at high write volume (random page splits and cache thrashing), when time-ordered pagination is needed, or when storage/memory requires 64-bit integers. |
| **UUIDv7 / ULID** | Loses when schemas, legacy protocols, or memory budgets strictly enforce 64-bit `BIGINT` keys (2× key width hurts secondary-index memory footprint). |
| **DB Auto-Increment / Ticket Server** | Loses above a few tens of thousands of IDs/sec, across multi-region active-active deployments, or whenever a single DB failover cannot pause global writes. |
| **Range / Segment Allocation** | Loses when IDs must carry rough wall-clock ordering across nodes, when multi-region writers cannot tolerate a central segment DB, or when exposing sequential volume externally is unacceptable without an obfuscation layer. |

---

## Sibling Pack: Implementation-Level Trade-offs

This document compares **architectural ID strategies**. Once you choose Snowflake, implementation choices—such as waiting vs. throwing on clock regression, leap-second smearing, custom epoch selection, ZooKeeper ephemeral sequential leases vs. etcd, and `synchronized`/locks vs. atomic CAS—are compared in depth in [Distributed Unique ID Generator (Snowflake) — Comparison](../distributed-unique-id-snowflake/COMPARISON.md).
