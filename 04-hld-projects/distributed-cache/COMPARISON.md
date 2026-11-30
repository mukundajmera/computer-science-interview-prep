# Distributed Cache — Comparison

## Distributed Cache vs URL Shortener Storage

| Concern | Distributed Cache | URL Shortener Storage |
|:----------|:------------|:--------------|
| Durability expectation | Often non-durable | Durable canonical mapping required |
| Consistency target | Eventual acceptable | Stronger correctness for writes |
| Expiry model | TTL/eviction-driven | Business-expiry driven |

## Distributed Cache vs Ride Sharing Location Store

| Concern | Distributed Cache | Ride Sharing |
|------------|--------------|----------------|
| Key distribution | General key space | Geo-indexed location state |
| Hotspot shape | Hot keys | Hot geo zones/events |
| Recovery behavior | Replica promotion + rebalance | Dispatch continuity + state reconciliation |

## Distributed Cache vs Video Streaming Edge Cache

| Concern | Distributed Cache | Video Streaming |
|:-------------|:---------------|:-----------------|
| Data granularity | Key-value objects | Segment/manifests |
| Client behavior | Service-to-service | End-user playback |
| Invalidations | Key-based TTL/invalidation | Content takedown and cache purge |

## Design options the DESIGN weighs

| Decision | This cache | Alternative | What separates them |
|:---------|:-----------|:------------|:--------------------|
| Consistency | Eventual (availability + latency first) | Strong per-key linearizability | The workload tolerates staleness; paying for strong consistency would tax every read at <10ms P99 |
| Partitioning | Consistent hashing with token ranges | Fixed modulo sharding | Node add/remove remaps only adjacent ranges; modulo remaps nearly everything |
| Replication | R=3 (1 primary + 2 replicas) | Single copy per key | A node loss must not become a miss storm on the backing database |
| Eviction | TTL + LRU/LFU under memory pressure | No eviction, grow forever | ~50 GB usable per node is the budget; eviction policy IS the capacity model |
| Client protocol | Binary protocol (RESP-class) or gRPC via proxy | REST everywhere | At 100K QPS x 1KB, serialization overhead is a measurable latency and CPU tax |

## Sizing that drives the architecture

The cluster is strictly memory-bound: ~1.28 TB of live key space needs ~26 nodes at ~50 GB usable each, times R=3 replication = 78 physical nodes. Network is NOT the constraint - 78 nodes with 10 Gbps NICs dwarf the ~960 Mbps offered load (120K attempts/sec incl. rate-limited traffic, 100K successful QPS at 90/10 read/write). Every architectural choice - consistent hashing, in-memory concurrency model, eviction policy - serves the memory-bound reality.

## The miss-storm frame

Every row above can be re-derived from one question: "what happens on a miss, at 90K reads/sec?" The answer - a backing-store hit, or a stampede - is why replication factor, rebalance speed, hot-key replication, and membership stability are designed the way they are. A cache design review that never mentions the database behind it has missed the point of the system.

## What NOT to borrow from the neighbors

From URL-shortener storage: durable-write semantics and strong correctness are wasted on data that is regenerable by definition. From ride sharing: spatial partitioning logic does not apply - cache keys are uniform by design (hash), and hotspot control happens per key, not per region. From video edge caches: the client is a service, not a browser - there is no CDN layer to absorb retries, so backoff and thundering-herd protection must live in the client/proxy contract.

## What makes a distributed cache harder than its neighbors

Its failure modes are inverted: for most systems, losing a node loses data; for a cache, losing a node loses PERFORMANCE - the miss storm that follows can take down the database behind it. That is why the design obsesses over replica promotion, gradual rebalancing with miss-rate guardrails, and hot-key handling: the cache's real SLA is protecting the systems underneath it.

## Beginner vs Staff

### Beginner
- Compares Redis vs Memcached feature lists.
### Staff
- Compares failure economics: what a miss costs, what a node loss cascades into, and which consistency the callers can actually tolerate.
- Sizes from the binding constraint (memory: 78 nodes) and can show why the network is over-provisioned, not the other way round.
