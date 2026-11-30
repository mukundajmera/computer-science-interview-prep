# Approach

A time-boxed, step-by-step interview walk-through for designing a distributed unique ID generator—moving from naive strategies to a production 64-bit Snowflake-style service.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [COMPARISON](./COMPARISON.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Interview Time-Box Overview (40 Minutes)

| Phase | Time Box | Goal |
|---|---|---|
| 1. Clarify requirements & constraints | 0–5 min | Lock down 64-bit numeric format, rough time ordering, scale, and multi-DC scope |
| 2. Back-of-the-envelope estimation | 5–10 min | Prove why single-DB counters fail and size bit fields, nodes, and bandwidth |
| 3. Survey candidate strategies | 10–18 min | Compare UUID v4, ticket servers, range/segment allocation, UUIDv7/ULID, and Snowflake |
| 4. Core architecture & API | 18–26 min | Design single/batch RPCs, 64-bit bit layout, and etcd/ZooKeeper worker leases |
| 5. Deep dives & failure modes | 26–35 min | Solve backward clock jumps, sequence exhaustion, lease fencing, and B-tree index locality |
| 6. Trade-offs & wrap-up | 35–40 min | Summarize accepted trade-offs, business-volume leakage, and multi-region evolution |

---

## Step 1: Clarify Requirements and Constraints (0–5 min)

Start by separating hard constraints from negotiable ones. Every strategy in this problem wins or loses on four axes:

- **Format:** Signed 64-bit `BIGINT` (8 bytes) vs. 128-bit binary/string (16–36 bytes).
- **Ordering:** Unordered (UUID v4) vs. roughly time-ordered (Snowflake, UUIDv7, ULID) vs. strictly contiguous (single counter).
- **Coordination:** Zero coordination (UUID v4/v7, ULID) vs. startup-only lease (Snowflake) vs. periodic batch lease (range/segment server) vs. per-ID DB write (ticket server).
- **Visibility:** Internal primary keys vs. public identifiers where monotonic IDs leak creation time and business volume.

Confirm the baseline targets from [DESIGN.md](./DESIGN.md): 100K avg / 500K+ peak IDs/sec, < 2 ms P99 RPC latency, 99.999% availability, 64-bit signed integer output, roughly time-sortable, and multi-datacenter operation with no hot-path coordination.

---

## Step 2: Back-of-the-Envelope Estimation (5–10 min)

Only compute numbers that eliminate wrong architectures or determine bit widths:

```text
Demand (scenario assumptions):
  Average = 100,000 IDs/sec
  Peak    = 500,000 IDs/sec (5x burst)

Bandwidth at peak:
  Raw 64-bit payload = 500,000 * 8 bytes  = 4 MB/s
  JSON (~80 B/ID)    = 500,000 * 80 bytes = 40 MB/s

64-bit Snowflake budget (1 sign + 41 ts + 5 DC + 5 worker + 12 seq = 64 bits):
  Timestamp lifespan = 2^41 ms = 2,199,023,255,552 ms
                     = 2,199,023,255.552 s / (365.25 * 86,400) ~= 69.7 years
  Concurrent nodes   = 2^5 DCs * 2^5 workers/DC = 32 * 32 = 1,024 nodes
  Per-node ceiling   = 2^12 IDs/ms * 1,000 ms/sec = 4,096,000 IDs/sec
  Cluster ceiling    = 1,024 * 4,096,000 ~= 4.19 billion IDs/sec
```

**Design takeaway:** One generator node can theoretically emit 4.096M IDs/sec—8× our entire global peak—so fleet size is driven by high availability (for example, 3+ nodes per AZ) and regional latency rather than CPU. Meanwhile, 500K+ peak IDs/sec rules out per-ID writes to a single relational database.

---

## Step 3: Walk Through the Strategy Progression (10–18 min)

Interviewers want to see you reason through alternatives before picking Snowflake, mirroring the `v1 → v2 → v3` code progression in this pack:

### 1. Database Auto-Increment and Stepped Ticket Servers (`v1_ticket.py` / `TicketServer.java`)
- **Idea:** Use a relational DB `AUTO_INCREMENT` (or a small pair of DB servers with `auto_increment_increment = N` and distinct offsets such as odd/even).
- **What the prototype shows:** `TicketServer` simply increments an in-memory counter (`++val`). In production, persisting every increment hits disk/replication locks.
- **Why it falls short at 500K/sec:** Every ID requires a network round trip and lock contention on the ticket DB; adding a new ticket server requires changing the step size across all existing servers; sequential IDs also leak exact business volume.

### 2. Range / Segment Allocation
- **Idea:** A central DB stores `(biz_tag, max_id, step)`. Each app/generator node atomically reserves a block (for example, `step = 10,000`) and hands out IDs from RAM, prefetching the next block asynchronously at 80% utilization (double-buffering).
- **Pros:** 64-bit `BIGINT`, zero per-ID DB writes, no clock-skew dependency, trivial to isolate per business domain.
- **Cons:** IDs are monotonically increasing per node, not time-ordered across nodes; a crashed node wastes its remaining buffered segment; sequential numbers still reveal volume unless obfuscated.

### 3. UUID v4 (`v2_uuid.py` / `UUIDGen.java`) and Time-Ordered 128-Bit IDs (UUIDv7 / ULID)
- **UUID v4:** 128-bit random value (`UUID.randomUUID()` / `uuid.uuid4()`). Zero coordination and scales infinitely, but violates the 64-bit requirement and destroys B-tree index locality because random inserts split interior pages and thrash the buffer pool.
- **UUIDv7 / ULID:** 128-bit formats combining a 48-bit millisecond timestamp (~8,900 years of range) with 74–80 bits of randomness (ULID encodes as 26-character Crockford Base32). Solves B-tree locality without coordination, but still doubles primary-key and secondary-index storage compared to a 64-bit `BIGINT`.

### 4. Snowflake-Style 64-Bit Time-Ordered IDs (`v3_snowflake.py` / `Snowflake.java`)
- **Idea:** Pack `1 sign bit (0) | 41-bit ms timestamp | 5-bit DC ID | 5-bit worker ID | 12-bit sequence` into a signed 64-bit integer.
- **What the prototype shows:** `Snowflake.java` and `v3_snowflake.py` demonstrate the core bit composition `(timestamp << 22) | (workerId << 12) | sequence`, throwing on backward clocks and spinning when `sequence` wraps to `0`. Note that the minimal prototypes shift raw Unix time without subtracting a custom epoch and omit lease management; production adds a custom epoch (`2025-01-01T00:00:00Z`), DC/worker split, and etcd/ZooKeeper leases.
- **Why it wins here:** Meets all four hard constraints—64-bit `BIGINT`, roughly time-ordered, append-friendly B-tree writes, and zero hot-path coordination.

---

## Step 4: Define the API, Bit Layout, and Architecture (18–26 min)

1. **API contract:** Expose gRPC (internal low-latency default) and REST/JSON (`POST /api/v1/ids` and `POST /api/v1/ids/batch` capped at `1 <= count <= 1000`). Always serialize 64-bit IDs as decimal **strings** in JSON because JavaScript `Number` loses integer precision above $2^{53} - 1$.
2. **Bit assembly:** `id = ((now_ms - CUSTOM_EPOCH) << 22) | (datacenter_id << 17) | (worker_id << 12) | sequence`.
3. **Architecture:** Clients → Internal L7 Load Balancer → Stateless ID Generator Nodes (3+ per AZ, holding only `< 1 KB` RAM state) ← out-of-band lease & heartbeat to etcd/ZooKeeper (`< 1 MB` total metadata) + slew-only Chrony/NTP.

---

## Step 5: Deep-Dive Critical Failure Modes (26–35 min)

Focus your deep-dive minutes on the four issues interviewers probe hardest:

1. **Clock moving backwards (NTP step):** Anchor generation on a boot-time wall clock plus monotonic clock (`boot_wall_ms + (monotonic_ms - boot_monotonic_ms)`) and run Chrony/NTP in slew-only mode. At runtime, apply tiered handling: sleep if rollback `<= 5 ms`; fail fast with `503` (so the LB retries on a healthy peer) for `5–50 ms`; fail readiness probe and page operators above `50 ms`. Persist a `last_watermark_ms` every 1–5 seconds so a rebooted host refuses to serve behind previously emitted timestamps.
2. **Worker-ID assignment, reuse, and split-brain:** Lease `(datacenter_id, worker_id)` in etcd/ZooKeeper with a 30 s TTL and 10 s heartbeat. Enforce **local lease-expiry fencing**: if renewal fails and remaining monotonic margin drops below 5 s, stop issuing IDs (`503`) before the coordinator can hand the slot to another host. Apply a 60 s cool-down or check the previous `last_watermark_ms` before reassigning a slot.
3. **Sequence exhaustion (> 4,096 IDs/ms on one node):** Spin/wait until `now_ms > last_timestamp_ms` and reset `sequence = 0`. Cap batch requests at `1,000` IDs so one caller cannot starve peers within a millisecond.
4. **Index locality and B-tree write patterns:** Explain *why* time-ordered 64-bit keys matter for clustered B-trees (InnoDB, PostgreSQL): sequential/roughly-ordered inserts append to the rightmost leaf page (high page fill factor, hot right edge stays in RAM), whereas random UUID v4 keys scatter writes across the entire index, triggering 50% page splits, write amplification, and buffer-pool thrashing.

---

## Step 6: Trade-offs, Security, and Wrap-Up (35–40 min)

Close by naming the deliberate trade-offs:
- **64-bit compactness vs. coordination:** We accept lightweight startup leases and clock guards to stay at 64 bits instead of jumping to coordination-free 128-bit UUIDv7/ULID.
- **Volume and timestamp leakage:** Monotonic or Snowflake IDs reveal approximate creation time and coarse node rate if exposed publicly. Keep raw IDs internal, or wrap public handles with format-preserving encryption / opaque external mappings.
- **Multi-region evolution:** Because 5 bits encode `datacenter_id` (up to 32 DCs), each region generates disjoint ID spaces locally with zero cross-region round trips.

For the implementation-level mechanics of Snowflake (CAS vs. lock, ZooKeeper ephemeral sequential leases, leap seconds, and `Clock` injection), see the sibling pack [Distributed Unique ID Generator (Snowflake)](../distributed-unique-id-snowflake/DESIGN.md).
