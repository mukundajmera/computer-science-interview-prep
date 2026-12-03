# Distributed Unique ID Generator (Snowflake) — Interview Scoring Rubric

Use this rubric to evaluate design quality and implementation thinking consistently for the Snowflake ID generator project.

> Related: [PROBLEM](./PROBLEM.md) · [APPROACH](./APPROACH.md) · [DESIGN](./DESIGN.md)

---

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Identifies strict 64-bit size constraint, numerical sorting necessity, and high throughput needs. |
| Domain model quality | 25% | Clean logical separation of timestamp, worker ID, and sequence components within the 64-bit integer. |
| Worker Coordination | 25% | Robust understanding of how to assign unique Worker IDs using a CP system like ZooKeeper to avoid collisions. |
| Failure & Clock Drift | 20% | Explicit strategy for NTP backward clock shifts (e.g., wait vs fail-fast) and sequence exhaustion. |
| Extensibility & Trade-offs| 15% | Discusses custom epoch lifespan limits, handling integer precision in JavaScript clients, and latency vs consistency trade-offs during clock drift. |

## Performance bands

- `1/5`: Proposes UUIDv4 without realizing index fragmentation, or central database auto-increment without addressing scaling bottlenecks. Ignores clock drift entirely.
- `3/5`: Mentions the Snowflake bit layout and worker ID concept, but lacks a concrete mechanism for assigning worker IDs or mishandles the JavaScript 53-bit precision issue.
- `5/5`: Clear architecture using ZooKeeper for dynamic worker lease assignment, strict clock backward shift logic, and clear trade-off articulation between availability and collision-freedom.

### Bit-budget anchor

The 64-bit layout is a budget, and a strong answer spends it deliberately: 1 sign bit, 41 timestamp bits, 10 worker bits, 12 sequence bits. The arithmetic each candidate should produce on demand: 2^41 milliseconds is about 69.7 years from the custom epoch; 2^12 is 4,096 IDs per millisecond per worker (about 4 million per second per node); 2^10 is 1,024 workers, so the theoretical cluster ceiling is roughly 4.2 billion IDs per second.

A 3-level answer recites the layout; a 5-level answer derives the lifespan, per-node and cluster ceilings from the bit counts and ties each to a requirement (69-year lifespan, 10K/sec per-node target with huge headroom, 1,024-node scalability target). It also connects the layout to the failure modes: why a shared worker ID breaks collision-freedom, and why a JavaScript client needs the ID serialized as a string at the API boundary to survive the 53-bit safe-integer limit that silently truncates raw JSON numbers.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
