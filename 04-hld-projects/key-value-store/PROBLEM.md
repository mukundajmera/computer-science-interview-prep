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

## Related Links

- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)
- [Comparison](./COMPARISON.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Consistent Hashing](../../03-hld-concepts/consistent-hashing/)
- [CAP Theorem](../../03-hld-concepts/cap-theorem/)
- [Database Replication](../../03-hld-concepts/database-replication/)
