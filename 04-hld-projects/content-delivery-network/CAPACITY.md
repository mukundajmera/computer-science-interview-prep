# Back-of-Envelope Estimation (Only What Changes Design)

Sizing for the CDN in [DESIGN.md](./DESIGN.md): 500 PoPs x 20 edge nodes (10,000 nodes), 2-tier hierarchy (Edge -> Origin Shield -> Origin), tiered RAM/NVMe storage, and request coalescing.

## Traffic

| Metric | Value | Derivation |
|---|---|---|
| DAU | 1 Billion | scenario assumption |
| Requests/user/day | 50 | scenario assumption |
| Daily requests | 50 Billion | 1B × 50 |
| Avg QPS | ~580,000 | 50B / 86400 |
| Peak QPS | ~1.16 Million | avg × 2 (burst factor) |

## Storage / Bandwidth

| Data Type | Avg Size | Bandwidth | Capacity Notes |
|---|---|---|---|
| Mixed Assets (Images to Video) | 1 MB | ~4.6 Tbps Avg (580k * 1MB * 8) | Needs NVMe SSDs for tiering |
| Edge Nodes | N/A | Peak 100 Tbps total | 10,000 nodes across 500 PoPs |

## Per-Node Breakdown

| Metric | Value | Formula |
|:---|:---|:---|
| Peak QPS per edge node | ~116 | 1.16M peak / 10,000 nodes |
| Peak bandwidth per edge node | ~10 Gbps | 100 Tbps / 10,000 nodes |
| Peak QPS per PoP | ~2,320 | 1.16M peak / 500 PoPs |

The per-node numbers are deliberately unimpressive - that is the point of 10,000 nodes. No single edge node needs exotic hardware; the engineering difficulty is in the fan-out (purge), the fan-in (coalescing), and the routing, not in per-node throughput.

## Cache Sizing

- Hot working set per node: metadata and the hottest small assets live in RAM (LRU); large video chunks spill to NVMe SSD. The 100 Tbps aggregate and 1 MB average size are what rule out RAM-only designs on cost grounds.
- A 90% edge hit ratio means ~10% of 580K avg QPS - roughly 58K requests/s - falls through to the Shield tier, which is why the Shield needs its own cache and the coalescer, not just a proxy.

## Decision Notes
- **Which estimate forces a design choice?** The peak bandwidth of 100 Tbps and 1MB average asset size dictate that we cannot store everything in RAM. We must use tiered storage at the edge (RAM for hot metadata/small assets, NVMe SSDs for chunks/large files).
- **What assumption is most uncertain?** The cache hit ratio (90%). If it drops to 70% during a cache invalidation event, the 1.16M peak QPS will result in ~348,000 QPS hitting the Origin Shield, making request coalescing absolutely critical.

## The Purge Math

- < 150 ms to reach 10,000 nodes forbids anything with per-node round trips from a single originator. A tree fan-out (global -> regional -> PoP -> node daemon) turns 10,000 sequential deliveries into a few levels of parallel broadcast - the latency is the tree depth times per-hop latency, not the node count times anything.

## The Herd Math

- Worst case after a global purge of a popular asset: all 10,000 edge nodes miss simultaneously. Without coalescing, the Origin sees 10,000 concurrent fetches. With the Shield coalescer collapsing concurrent same-asset requests into one origin fetch (the 100-to-1 requirement), the Origin sees one fetch per asset per Shield region. This single number - origin fetches after a full purge - is what the entire 2-tier hierarchy exists to bound.


## How to Present These Numbers

- Lead with the two numbers that shape the design: 100 Tbps peak bandwidth (rules out RAM-only) and the 90% hit ratio (decides how much reaches the Shield).
- Derive per-node figures live - interviewers trust arithmetic they watch happen.
- Mark every scenario assumption (DAU, assets/user, burst factor) as an assumption, not a fact.

## Beginner vs Staff

### Beginner
- Computes total QPS and stops.
### Staff
- Computes the per-node numbers (unimpressive), the purge fan-out depth (the real constraint), and the post-purge herd at the origin (the failure the architecture is shaped around).
