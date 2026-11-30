# Rubric

A structured scoring rubric for evaluating Unique ID Generator system design interviews across seven dimensions, with 1/3/5 anchors, red flags, and green flags.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [COMPARISON](./COMPARISON.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Scoring Table

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| **1. Requirements & Scope** | 10% | Jumps straight to UUID or DB auto-increment without clarifying bit width, sortability, or scale. | Clarifies 64-bit numeric format, rough time ordering, throughput targets, and multi-DC need. | Separates hard constraints (64-bit `BIGINT`, no hot-path coordination, 99.999% HA) from non-goals (cryptographic secrecy, strict global linearizability) and flags public volume leakage upfront. |
| **2. Estimation & Bit Math** | 15% | Gives hand-wavy numbers or gets bit math wrong (for example, claims 41 bits lasts centuries or forgets the sign bit). | Computes 100K avg / 500K peak IDs/sec and derives 1,024 nodes (10 bits) and 4,096 IDs/ms (12 bits). | Shows exact arithmetic: 41-bit ms timestamp = ~69.7 years from custom epoch, 5 DC + 5 worker = 1,024 nodes, 4.096M/s/node ceiling (~4.19B/s cluster), ~4 MB/s raw / ~40 MB/s JSON peak bandwidth, and links numbers to fleet sizing. |
| **3. Strategy Survey & Trade-offs** | 20% | Names only one option (UUID or Snowflake) without comparing alternatives. | Compares at least three options (ticket server, UUID v4, Snowflake) with basic pros and cons. | Systematically evaluates UUID v4, stepped DB ticket servers, range/segment allocation, UUIDv7/ULID, and Snowflake—explaining B-tree index locality, coordination cost, and exact conditions where each option loses. |
| **4. API & Data Model** | 10% | Omits API contract or returns raw 64-bit JSON numbers without error handling. | Defines single-ID endpoint, basic bit layout, and mentions string serialization or error codes. | Defines single (`POST /api/v1/ids`) and bounded batch (`POST /api/v1/ids/batch`, max 1,000) APIs over gRPC/REST, stringifies 64-bit IDs in JSON for JS 53-bit safety, specifies `400`/`429`/`503` semantics, and separates `< 1 KB` RAM hot state from `< 1 MB` etcd/ZK lease metadata. |
| **5. Core Architecture** | 15% | Puts a database or ZooKeeper on the per-ID hot path, or omits worker-ID assignment. | Draws clients → LB → stateless generator nodes with startup worker-ID assignment and local generation. | Designs zero-coordination hot path with per-AZ redundancy, per-region etcd/ZooKeeper lease coordinator (30 s TTL, 10 s heartbeat), slew-only NTP, and explicit single/batch request flow. |
| **6. Deep Dives & Failure Modes** | 20% | Ignores backward clock jumps, sequence exhaustion, or split-brain worker-ID reuse. | Handles backward clocks (wait or throw) and sequence wraparound (`waitNextMillis`), and mentions dynamic worker leases. | Delivers tiered clock-rollback handling (`<= 5 ms` sleep, `5–50 ms` `503` retry, `> 50 ms` readiness ejection), startup watermark persistence, local monotonic lease-expiry fencing (5 s buffer), 60 s slot cool-down, and multi-region DC partitioning. |
| **7. Communication & Time Management** | 10% | Rambles, spends 25 minutes on a single minor detail, or contradicts earlier assumptions. | Follows a logical interview sequence and answers follow-ups clearly. | Drives the 40-minute structure cleanly, states assumptions before math, connects every component to a requirement, and closes with a crisp trade-off summary. |

---

## Red Flags

- **Ignoring backward clock drift:** Assuming `System.currentTimeMillis()` or `time.time()` is monotonic and never addressing NTP step-backs.
- **Putting a coordinator on the hot path:** Calling ZooKeeper, etcd, or a relational DB for every single ID at 500,000+ peak IDs/sec.
- **Recommending UUID v4 without index impact:** Claiming random 128-bit UUIDs are a drop-in replacement for 64-bit `BIGINT` clustered B-tree primary keys.
- **Hardcoding worker IDs in an autoscaling fleet:** Offering no mechanism to reclaim or fence worker slots when containers crash, restart, or pause for GC.
- **Forgetting JavaScript 53-bit precision:** Returning 64-bit integers as unquoted JSON numbers to web clients.
- **Claiming strict global time ordering:** Stating that Snowflake guarantees exact real-world ordering across independent nodes despite NTP clock skew.

---

## Green Flags

- **Proactive B-tree locality analysis:** Explains *why* time-ordered 64-bit keys preserve right-edge leaf appends, page fill factor, and buffer-pool hit rates compared to random UUID v4.
- **Explicit split-brain lease fencing:** Stops serving `503` locally before an etcd/ZooKeeper lease TTL expires rather than trusting best-effort heartbeats.
- **Restart high-water mark:** Persists `last_watermark_ms` so a host whose clock stepped backward during a reboot cannot reissue prior timestamps.
- **Distinguishing internal vs. public IDs:** Flags that sequential and Snowflake IDs leak volume or timestamps and proposes an opaque external identifier layer when needed.
- **Batch API guardrails:** Adds `POST /api/v1/ids/batch` for bulk ingestion while capping `count <= 1,000` so one caller cannot exhaust a node's 4,096/ms sequence budget.
- **Clean multi-region isolation:** Splits the 10-bit node field into 5-bit `datacenter_id` + 5-bit `worker_id` with independent per-region lease quorums.

---

## Quick Calibration Guide

| Weighted Score (1.0–5.0) | Rating | Hiring Signal |
|---|---|---|
| **4.3 – 5.0** | Strong Hire | Quantifies bit math and throughput accurately, compares all major strategies, and handles clock/lease failure modes proactively. |
| **3.3 – 4.2** | Hire | Solid Snowflake architecture, correct bit layout, and reasonable handling of clock skew and worker leases with minor prompting. |
| **2.3 – 3.2** | Lean No Hire | Knows the high-level Snowflake bit layout but misses lease fencing, B-tree trade-offs, or alternative strategy comparisons. |
| **1.0 – 2.2** | No Hire | Proposes a single-DB bottleneck or unguarded clock/worker design with major correctness gaps. |
