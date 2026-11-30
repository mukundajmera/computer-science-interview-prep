# Pitfalls

Common mistakes candidates make when designing a distributed unique ID generator, why each hurts in an interview or production, and the stronger alternative.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [COMPARISON](./COMPARISON.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Assuming Wall Clocks Never Move Backwards

- **Pitfall**: Reading `System.currentTimeMillis()` or `time.time()` and assuming timestamps are strictly non-decreasing.
- **Why it hurts**: NTP step adjustments, VM live migrations, and leap seconds can push wall-clock time backwards, causing a worker to re-enter a previous millisecond and emit duplicate `(timestamp, node_id, sequence)` IDs.
- **Better**: Run Chrony/NTP in slew-only mode, anchor generation on a monotonic clock offset, and apply tiered rollback handling (sleep `<= 5 ms`, return `503` so the load balancer retries on a healthy peer above `5 ms`, and fail readiness above `50 ms`).

## 2. Ignoring Sequence Exhaustion Within One Millisecond

- **Pitfall**: Incrementing `sequence` without checking for 12-bit wraparound (`4,096` IDs/ms) or allowing it to overflow into adjacent worker-ID bits.
- **Why it hurts**: Overflowing `4,095` either corrupts the worker-ID field (creating cross-node collisions) or wraps silently to `0` within the same millisecond (creating same-node duplicates).
- **Better**: Mask with `& 4095` (`0xFFF`), spin/wait until `now_ms > last_timestamp_ms` whenever `sequence == 0`, and cap batch API requests (`<= 1,000`) so one bulk caller cannot starve peers in the same millisecond.

## 3. Hardcoding Worker IDs or Skipping Lease Fencing

- **Pitfall**: Assigning `worker_id` via static config files in an autoscaling fleet, or leasing IDs from etcd/ZooKeeper without local expiry checks.
- **Why it hurts**: Manual configs break under container restarts and autoscaling, while a GC pause or network partition can let the coordinator expire and reassign a `worker_id` while the old node still believes it owns the slot—producing silent duplicate IDs.
- **Better**: Lease `(datacenter_id, worker_id)` via etcd/ZooKeeper (30 s TTL, 10 s renewal), enforce local monotonic lease-expiry fencing (stop serving `503` when remaining margin drops below 5 s), and apply a cool-down period or `last_watermark_ms` check before slot reuse.

## 4. Using Standard Unix Epoch Instead of a Custom Epoch

- **Pitfall**: Shifting raw Unix milliseconds into a 41-bit field (as in minimal prototypes like `Snowflake.java` and `v3_snowflake.py`) without subtracting a recent custom epoch.
- **Why it hurts**: A 41-bit millisecond counter holds only ~69.7 years (`2^41` ms). Starting from `1970-01-01` wastes more than 55 years immediately, leaving less than 15 years before the timestamp overflows into the sign bit and produces negative IDs.
- **Better**: Subtract a recent custom epoch (for example, `2025-01-01T00:00:00Z`) to unlock the full ~69.7-year lifespan, and monitor epoch age so migrations happen years before exhaustion.

## 5. Returning 64-Bit IDs as JSON Numbers to Browser Clients

- **Pitfall**: Serializing 64-bit Snowflake IDs as raw numeric JSON fields (`"id": 718294051293847552`).
- **Why it hurts**: JavaScript represents numbers as IEEE-754 double-precision floats, which only preserve exact integers up to `2^53 - 1` (`9,007,199,254,740,991`). Larger 64-bit IDs silently lose their low-order bits, causing frontend clients to request or update the wrong records.
- **Better**: Serialize 64-bit IDs as decimal strings (`"id": "718294051293847552"`) in JSON APIs while keeping native 64-bit integers in gRPC/Protobuf and SQL `BIGINT` columns.

## 6. Recommending UUID v4 as a Clustered B-Tree Primary Key Without Trade-offs

- **Pitfall**: Proposing random UUID v4 as the universal answer without mentioning 128-bit storage overhead or B-tree write amplification.
- **Why it hurts**: Random 128-bit keys violate the 64-bit constraint, double primary and secondary index size, scatter inserts across cold B-tree leaf pages, trigger frequent 50% page splits, and thrash database buffer pools under heavy write loads.
- **Better**: Explain the B-tree locality trade-off explicitly—recommend 64-bit Snowflake when `BIGINT` is required, or UUIDv7/ULID when 128-bit keys are acceptable and zero coordination is preferred.

## 7. Relying on a Single Database Auto-Increment Table at High QPS

- **Pitfall**: Proposing a single SQL `AUTO_INCREMENT` table (or naive stepped ticket servers) for 500,000+ peak IDs/sec.
- **Why it hurts**: Every ID generation forces a network round trip and serialized write lock on the database, creating a throughput bottleneck and single point of failure; multi-master stepped offsets also make adding new ticket servers operationally brittle.
- **Better**: Use database-backed counters only via **range/segment allocation** (fetching blocks of e.g. 10,000 IDs into RAM with double-buffering) when clock-free 64-bit IDs are needed, or move to Snowflake for time-ordered multi-region generation.

## 8. Forgetting Restart Watermark Protection

- **Pitfall**: Guarding clock rollbacks only in memory (`last_timestamp_ms`) without persisting a high-water mark across process restarts.
- **Why it hurts**: If a host crashes, its clock steps backwards during reboot, and it reclaims the same `worker_id` (or restarts quickly), its fresh in-memory `last_timestamp_ms = -1` will blindly reissue IDs from timestamps already emitted before the crash.
- **Better**: Flush `last_timestamp_ms` periodically (every 1–5 s) to local disk or the lease record in etcd/ZooKeeper, and refuse to serve on startup until `now_ms > last_watermark_ms`.

## 9. Exposing Raw Sequential or Snowflake IDs as Public Identifiers

- **Pitfall**: Returning raw ticket-server or Snowflake IDs in public URLs or external APIs without discussing information leakage.
- **Why it hurts**: Sequential IDs expose exact business volume (orders/day, new signups) to competitors and invite enumeration/scraping; Snowflake IDs still leak millisecond creation timestamps, datacenter/worker topology, and coarse throughput.
- **Better**: Keep raw 64-bit IDs internal for storage and indexing, and expose an opaque external ID (UUID v4, format-preserving encrypted value, or separate public token) whenever volume or creation-time confidentiality matters.

## 10. Claiming Strict Global Ordering Across Nodes

- **Pitfall**: Stating that Snowflake IDs are strictly globally ordered by real-world creation time across all servers and regions.
- **Why it hurts**: Independent hosts experience NTP clock skew (commonly single-digit to tens of milliseconds). An ID generated on Node A whose clock is 10 ms ahead will sort greater than an ID generated 5 ms later on Node B.
- **Better**: State the exact invariant: IDs are **strictly monotonic per node** and **roughly time-ordered globally** within NTP clock-skew bounds; strict global linearizability requires synchronized atomic clocks or cross-region consensus, which breaks the no-hot-path-coordination requirement.

## 11. Omitting Multi-Region ID Space Partitioning

- **Pitfall**: Designing a 10-bit worker ID space with a single global ZooKeeper/etcd cluster spanning multiple regions.
- **Why it hurts**: Cross-region consensus adds tens to hundreds of milliseconds of latency to lease heartbeats, increases split-brain risk during WAN partitions, and turns a regional outage into a global ID outage.
- **Better**: Reserve 5 bits for `datacenter_id` (0–31) and 5 bits for `worker_id` (0–31), and run a local etcd/ZooKeeper quorum per datacenter so every region leases its own 32 worker slots independently.

---

## Quick checklist

- Clarified whether 64-bit `BIGINT` is mandatory or 128-bit UUIDv7/ULID is allowed.
- Showed the bit-layout arithmetic: 41-bit timestamp (~69.7 years), 10-bit node space (1,024 nodes), 12-bit sequence (4,096 IDs/ms/node).
- Subtracted a custom epoch rather than using raw Unix milliseconds from 1970.
- Handled backward clock steps with slew-only NTP, monotonic clock anchoring, tiered wait/503 recovery, and startup watermark checks.
- Handled sequence exhaustion within a millisecond by waiting for the next tick and capping batch sizes.
- Designed dynamic worker-ID leases (etcd/ZooKeeper) with local monotonic lease-expiry fencing and slot cool-down.
- Serialized 64-bit IDs as strings in JSON responses to prevent JavaScript 53-bit precision loss.
- Explained B-tree index locality differences between random UUID v4 and time-ordered keys.
- Partitioned multi-region ID spaces via datacenter bits with per-region lease coordinators.
- Called out business-volume and timestamp leakage for externally visible IDs.
