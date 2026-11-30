# Strong Answer

A complete, time-boxed worked answer for a 40-minute Unique ID Generator system design interview, presented in interview order with all arithmetic shown.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [COMPARISON](./COMPARISON.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Clarify Requirements and Scope (0–5 min)

Opening framing: *"I will first lock down the format, ordering, and coordination constraints, because whether we must stay within 64 bits and avoid hot-path coordination decides the entire architecture."*

**Confirmed requirements (from [DESIGN.md](./DESIGN.md)):**
- **Functional:** Generate globally unique, non-negative 64-bit integer IDs (`BIGINT`); support both single-ID and bounded batch generation; produce roughly time-ordered IDs (strictly monotonic per node, roughly monotonic across nodes); run independently across multiple datacenters with zero hot-path coordination.
- **Non-Functional (scenario assumptions):** 99.999% availability; `< 2 ms` P99 internal RPC latency (`< 10 µs` local bit assembly); `100,000` avg IDs/sec and `500,000+` peak IDs/sec globally; 100% collision-free; `69+` years lifespan from a custom epoch.
- **Out of scope:** Cryptographic unpredictability (IDs are not security tokens), strict global linearizability across regions, and storing application payloads.

---

## 2. Back-of-the-Envelope Estimation (5–10 min)

Show the arithmetic on the board and connect every number to a design decision:

```text
1. Traffic & Bandwidth (scenario assumptions):
   - Avg demand  = 100,000 IDs/sec
   - Peak demand = 100,000 * 5 (burst factor) = 500,000 IDs/sec
   - Peak raw bandwidth  = 500,000 * 8 bytes   = 4,000,000 B/s  ~= 4 MB/s
   - Peak JSON bandwidth = 500,000 * ~80 bytes = 40,000,000 B/s ~= 40 MB/s

2. 64-Bit Layout Capacity (1 sign + 41 timestamp + 5 DC + 5 worker + 12 sequence):
   - Timestamp range = 2^41 ms = 2,199,023,255,552 ms
     In seconds      = 2,199,023,255.552 s
     In years        = 2,199,023,255.552 / (365.25 * 86,400)
                     = 2,199,023,255.552 / 31,557,600 ~= 69.7 years
   - Node capacity   = 2^5 DCs * 2^5 workers/DC = 32 * 32 = 1,024 concurrent nodes
   - Per-node rate   = 2^12 IDs/ms * 1,000 ms/sec = 4,096 * 1,000 = 4,096,000 IDs/sec
   - Cluster ceiling = 1,024 * 4,096,000 = 4,194,304,000 ~= 4.19 billion IDs/sec

3. State & Coordination Footprint:
   - Per-node RAM    = < 1 KB (datacenterId, workerId, lastTimestamp, sequence) + 64-byte watermark file
   - etcd/ZK storage = 1,024 lease records * ~256 bytes = 262,144 bytes (< 1 MB total)
```

**Why this math matters:**
- `500,000` peak IDs/sec eliminates a single relational auto-increment table due to write-lock contention.
- A single generator node's `4.096M` IDs/sec ceiling is 8× our global peak, so we size the fleet for **high availability and local AZ proximity** (for example, 3+ nodes per AZ) rather than raw CPU.
- `69.7 years` of 41-bit millisecond range forces a **custom epoch** (for example, `2025-01-01T00:00:00Z`) instead of raw 1970 Unix time.

---

## 3. API Contract (10–14 min)

Expose gRPC (Protobuf) for internal service-to-service traffic and REST/JSON over HTTPS behind an internal L7 load balancer. Always return 64-bit IDs as **decimal strings** in JSON so JavaScript clients do not truncate integers above `2^53 - 1` (`9,007,199,254,740,991`).

- `POST /api/v1/ids` → `200 OK`:
  ```json
  { "id": "718294051293847552", "timestamp_ms": 1764288000123, "datacenter_id": 2, "worker_id": 14 }
  ```
- `POST /api/v1/ids/batch` with `{"count": 100}` (capped at `1 <= count <= 1000`) → `200 OK`:
  ```json
  { "count": 100, "ids": ["718294051293847553", "718294051293847554"], "node_id": 78 }
  ```
- **Auth & errors:** mTLS or signed service tokens; per-caller token-bucket rate limiting (`429 Too Many Requests`); `400 Bad Request` for out-of-range `count`; `503 Service Unavailable` when a node encounters a severe clock rollback or loses its lease so the load balancer retries transparently on a healthy peer.

---

## 4. Data Model and Bit Layout (14–18 min)

### 64-Bit Snowflake Layout
```text
 0 | 41-bit ms timestamp offset | 5-bit DC ID | 5-bit Worker ID | 12-bit Sequence
(1)          (0 .. 2^41 - 1)       (0 .. 31)      (0 .. 31)        (0 .. 4095)
```
Bit assembly:
```text
id = ((now_ms - CUSTOM_EPOCH) << 22) | (datacenter_id << 17) | (worker_id << 12) | sequence
```

### State Model
- **Hot path (RAM only):** `(datacenter_id, worker_id, last_timestamp_ms, sequence)` guarded by a lightweight lock or atomic CAS loop. Zero DB or disk I/O per ID.
- **Lease store (etcd / ZooKeeper):** `/idgen/dc/{dc_id}/worker/{worker_id}` storing `{ host_id, lease_id, ttl_sec, last_watermark_ms }`.
- **Local high-water mark:** Flush `last_timestamp_ms` every 1–5 seconds to local disk or the lease record so a restarted node never issues timestamps behind its pre-crash state.

---

## 5. Core Design and Strategy Justification (18–24 min)

Briefly justify why we reject the alternatives before finalizing the architecture:
- **DB Ticket Server (`TicketServer.java` / `v1_ticket.py`):** Per-ID DB write locks choke well before 500K/sec, and stepped multi-master offsets are brittle to rescale.
- **Range / Segment Allocation:** Solves per-ID DB locks via double-buffered RAM blocks (e.g., 10K IDs/fetch) and is immune to clock skew, but lacks cross-node time ordering and needs central/regional segment DB coordination.
- **UUID v4 (`UUIDGen.java` / `v2_uuid.py`):** Zero coordination, but 128 bits violates `BIGINT` and random inserts cause B-tree page splits and buffer-pool thrashing.
- **UUIDv7 / ULID:** Solves B-tree locality without coordination via a 48-bit timestamp prefix, but still costs 128 bits (2× primary and secondary index footprint).
- **Snowflake-Style (Chosen; prototype in `Snowflake.java` / `v3_snowflake.py`):** Fits in 64 bits, appends to the right edge of B-tree indexes, and needs coordination only on startup/heartbeat.

**Request Flow:**
1. Caller sends `POST /api/v1/ids` (or `/batch`) to the local AZ's L7 load balancer → healthy generator node.
2. Node checks its local monotonic `lease_expiry_monotonic_ms` (no network call).
3. Node reads `now_ms`. If `now_ms < last_timestamp_ms`, invoke clock-rollback handling.
4. If `now_ms == last_timestamp_ms`, increment `sequence = (sequence + 1) & 4095`. If `sequence == 0` (or remaining slots cannot fit a batch), wait until `now_ms > last_timestamp_ms` and reset `sequence = 0`.
5. Compose the 64-bit integer(s), update `last_timestamp_ms`, and return stringified ID(s).

---

## 6. Deep Dives and Failure Modes (24–34 min)

### Deep Dive 1: Clock Rollback Handling
- **Prevention:** Configure Chrony/NTP in **slew-only mode** (adjust clock frequency smoothly instead of stepping backwards) and derive wall time from a boot-anchored monotonic offset (`boot_wall_ms + (monotonic_ms - boot_monotonic_ms)`).
- **Tiered runtime recovery:**
  - `<= 5 ms`: Sleep until `now_ms >= last_timestamp_ms`, then continue.
  - `5–50 ms`: Return `503 Service Unavailable` so the L7 load balancer retries immediately on a healthy peer (preferred over advancing a logical clock when multiple peers are healthy).
  - `> 50 ms`: Return `503`, fail the readiness health check to eject the node from the LB pool, and alert operators.
- **Restart guard:** On boot, refuse to serve until `now_ms > last_watermark_ms`.

### Deep Dive 2: Worker-ID Leases and Split-Brain Fencing
- Each datacenter runs its own local etcd/ZooKeeper 5-node quorum (avoiding cross-region consensus).
- On boot, a node atomically leases an unused `worker_id` (0–31) with a **30 s TTL** and renews every **10 s**.
- **Fencing:** If renewal fails and the local monotonic clock shows `< 5 s` left on the lease, the node immediately stops issuing IDs (`503`) *before* the coordinator can expire and hand the slot to another host.
- **Reuse cool-down:** Released slots enforce a **60 s cool-down** (or carry `last_watermark_ms`) so minor clock skew between the old and new host cannot overlap timestamps. During a sustained coordinator outage, operators can fall back to static StatefulSet ordinal mappings.

### Deep Dive 3: B-Tree Index Locality and Business-Volume Leakage
- **Index locality:** Because the top 41 bits increase with time, inserts into clustered B-trees (InnoDB, PostgreSQL) append near the rightmost leaf page—maximizing page fill factor and keeping hot pages resident in RAM instead of triggering random 50% page splits like UUID v4.
- **Volume/timestamp leakage:** Snowflake IDs reveal millisecond creation time, DC/worker ID, and coarse rate. Keep raw IDs internal; for public-facing URLs or APIs, map or encrypt them into opaque external handles.

---

## 7. Trade-offs and 60–90 Second Wrap-Up (34–40 min)

| Trade-off | Decision | What We Give Up |
|---|---|---|
| 64-bit compactness vs. zero ops | Snowflake (64-bit) over UUIDv7/ULID (128-bit) | Must run per-region lease coordinators, NTP slew, and an epoch-migration plan |
| Availability vs. strict uniqueness on clock rollback | Fail fast (`503`) above 5 ms drift | One node drops out briefly; LB retries preserve 99.999% fleet availability |
| Rough vs. strict global ordering | Per-node monotonic, roughly ordered globally | Cross-node ordering blurs within NTP skew; avoids cross-DC consensus latency |

**Closing summary (say in 60–90 seconds):**
> "To sustain 500K+ peak IDs/sec with 64-bit time-sortable keys, we designed a stateless fleet of Snowflake-style generator nodes exposing single and bounded-batch RPCs, with 5-bit datacenter and 5-bit worker IDs leased from per-region etcd/ZooKeeper quorums. The hot path runs entirely in memory at under 10 microseconds per ID, while slew-only NTP, tiered rollback handling, startup watermarks, and 5-second local lease-expiry fencing guarantee zero collisions. The core trade-off is accepting lightweight startup coordination and clock-skew safeguards—instead of coordination-free 128-bit UUIDv7—to keep clustered B-tree primary keys compact at 8 bytes. As a next step, if we ever exceed 32 workers per region or approach the 69.7-year epoch boundary, we can rebalance the 10-bit node split or migrate to a v2 epoch / 128-bit format."
