# Distributed Cache System

## Problem Statement

Design a distributed in-memory cache supporting `set/get/delete`, TTL, and eviction while meeting low-latency and high-availability goals at large scale.

---

## Requirements and Constraints

### Functional Requirements

1. Users can set, get, and delete key-value pairs.
2. Keys can have optional TTL.
3. System evicts stale keys using LRU as default policy.
4. Clients can continue read/write operations during node changes.

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Get/Set latency | < 10 ms P99 |
| Availability | 99.99% |
| Consistency model | Eventual acceptable |
| Throughput | 100K+ requests/sec |
| Working set | ~1 TB total |

### Capacity Assumptions

- 100K peak requests/sec.
- 1 TB logical data size.
- Hot-key skew expected.
- Node membership changes during scale events.

### Out of Scope

- Full transactional semantics.
- Cross-key ACID guarantees.
- Rich secondary-query capabilities.

---

### Users and scope
- Application services are the clients through a router SDK or proxy; the source of truth stays a durable database, and the cache is explicitly disposable.

### Example scenarios
1. **Node joins the cluster**: with consistent hashing, joining one node remaps about 1/N of the keyspace, so only that slice of requests misses and refills; a modulo-based route would remap nearly everything at once.
2. **Hot key**: one celebrity-profile key draws a large share of reads. The router spreads it across replicas and short-TTL local copies instead of letting one node melt.
3. **Sizing check**: 1 TB of logical data becomes about 1.28 TB of physical RAM after allocator overhead (a 1094-byte object rounds up to a 1280-byte bin); at ~50 GB usable per 64 GB node that is ~26 data nodes, times R=3 replication = 78 physical nodes. The cluster is memory-bound: 78 nodes with 10 Gbps NICs dwarf the ~960 Mbps offered load.

## High-Level Design Outline

### Core Services

- Cache Router SDK / Proxy
- Cache Node Service
- Membership and Health Service
- Rebalance Service
- Metrics and Hot-Key Detector

### API Surface (Illustrative)

```http
PUT /api/v1/cache/{key}
GET /api/v1/cache/{key}
DELETE /api/v1/cache/{key}
```

---

## Scoring Rubric (Quick Signals)

1. Correct partitioning/routing strategy.
2. Hot-key mitigation and rebalance safety.
3. Clear eviction + TTL behavior under memory pressure.
4. Explicit failure-mode behavior during node outages.

See [RUBRIC](./RUBRIC.md).

---

## Common Pitfalls

- Modulo-based routing with full remap on membership changes.
- Ignoring hot-key concentration.
- Treating cache as strongly consistent source of truth.

See [PITFALLS](./PITFALLS.md).

---

## Follow-Up Questions

- How do we rebalance with minimal cache miss blast radius?
- How do we handle hot writes for a single key?
- How do we reduce tail latency during failover?

See [FOLLOW-UPS](./FOLLOW-UPS.md).

---

## Variants and Extensions

- Write-through mode for selected keys.
- Multi-region read-local caching.
- Tiered in-process + remote cache.

---

## Related Links

- [DESIGN](./DESIGN.md)
- [APPROACH](./APPROACH.md)
- [STRONG-ANSWER](./STRONG-ANSWER.md)
- [03-hld-concepts/caching](../../03-hld-concepts/caching/)
- [03-hld-concepts/consistent-hashing](../../03-hld-concepts/consistent-hashing/)
- [03-hld-concepts/read-scaling](../../03-hld-concepts/read-scaling/)
