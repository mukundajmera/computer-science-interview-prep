# Problem: Distributed Key-Value Store

Design a distributed, highly available, and scalable key-value store (Dynamo-style).

## Problem Statement

Applications need a store that keeps answering reads and writes when machines or whole zones fail, and that grows by adding nodes. Build a Dynamo-style key-value store that spreads keys over many nodes, copies each key to several of them, and lets each request choose how many copies must agree. The hard parts are conflicting writes, repair after failures, and a growing cluster that stays balanced.

## Requirements

*   **Core functionality:** `put(key, value)` and `get(key)`.
*   **High availability:** The system must be able to serve read and write requests even if some nodes fail or are unreachable due to network partitions.
*   **Scalability:** The system should scale incrementally by adding more nodes without requiring a complete rewrite or downtime.
*   **Tunable consistency:** Allow clients to balance availability and consistency (e.g., using N, R, W quorum parameters).

## Scope constraints

*   Values are relatively small (e.g., up to 1MB).
*   Keys are generally uniformly distributed.

## Users and Scope
- Callers are services doing point lookups (`get`, `put`, `delete`) on small values (average ~1 KB, max 1 MB); range scans, secondary indexes, and multi-key transactions are explicitly out.
- Each request picks its own consistency level (`ONE`, `QUORUM`, `ALL`), so one cluster serves both latency-sensitive and consistency-sensitive callers.

## Constraints
- Default layout is `N = 3` replicas spread across 3 AZs with `R = 2`, `W = 2`, so `R + W > N` gives quorum reads strong freshness while single-node loss never blocks a request.
- Deletes are versioned tombstones, not immediate erases, so a delete can win conflicts and still replicate.

## Example scenarios
1. **Sizing**: 8.64B ops/day is 8.64 x 10^9 / 86,400 = 100K average QPS, and 3x burst is 300K peak. Storage: 10B keys at ~1 KB each is 10 TB logical, 30 TB with N=3, about 60 TB provisioned after LSM overhead and fill headroom, so ~30 storage nodes at 2 TB usable NVMe each.
2. **Node down during a write**: the coordinator still collects W=2 acknowledgements using hinted handoff for the unreachable replica; when the node returns, the hint replays and the background Merkle-tree anti-entropy pass repairs anything else stale.
3. **Concurrent conflicting writes**: two coordinators accept writes to the same key during a partition; on read, vector clocks detect the conflict, the client resolves it (or a default like LWW applies), and read repair updates the stale replica.

## Related Links

- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)
- [Comparison](./COMPARISON.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Consistent Hashing](../../03-hld-concepts/consistent-hashing/)
- [CAP Theorem](../../03-hld-concepts/cap-theorem/)
- [Database Replication](../../03-hld-concepts/database-replication/)
