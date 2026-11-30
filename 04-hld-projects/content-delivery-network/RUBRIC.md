# CDN HLD Interview Rubric

Score each section 0 (missing), 1 (weak), 2 (strong). A senior-level hire signal is 8+ of 10 with no zero on section 2 or 5. Calibrated to [DESIGN.md](./DESIGN.md).

## 1. Requirements and Constraints (Core Design Contract)
- **Strong**: Explicitly notes that 1MB average asset size and peak 100 Tbps bandwidth forces a tiered storage approach (RAM + NVMe SSDs). Identifies the critical need for a request coalescer to handle cache stampedes.
- **Weak**: Misses tiered storage necessity or treats the system as fitting entirely in RAM. Fails to mention cache purge SLA.

## 2. Core Architecture and APIs
- **Strong**: Articulates a clear 2-tier cache hierarchy (Edge PoP -> Regional Origin Shield -> Origin) with `GET /asset` and `POST /purge`.
- **Weak**: Single tier cache that overwhelms the customer origin on cache misses, or lacks explicit purge mechanism.

## 3. Deep Dive: Routing (Anycast vs GeoDNS)
- **Strong**: Proposes a Hybrid Anycast + GeoDNS approach, explicitly defining the trade-off: Anycast for raw speed and default routing, GeoDNS for granular load shedding when a PoP is overwhelmed.
- **Weak**: Hand-waves routing with "just use Route 53" without understanding the mechanics of Anycast BGP.

## 4. Deep Dive: Fast Cache Purge
- **Strong**: Specifies a TCP-based multi-level Pub/Sub tree (e.g., Redis or Kafka) to achieve <150ms global invalidation across 10k nodes, avoiding unreliable UDP broadcasts or slow DB polling.
- **Weak**: Suggests database polling which adds unacceptable latency, or UDP without handling message drops.

## 5. Failure Traces & Explicit Verification
- **Strong**: Maps at least one explicit failure trace, e.g., Network Partition between Edge PoP and Shield resulting in reliance on local TTLs, or Origin down triggering `Stale-While-Revalidate`.
- **Weak**: Only covers the happy path cache hit; ignores origin downtime or network partitions.

## What Separates Strong From Weak Overall

1. **Numbers with consequences.** Strong candidates derive the per-node bandwidth and QPS from the 100 Tbps / 10,000-node totals and use the 90% hit ratio to size what reaches the Shield. Weak candidates quote totals and move on.
2. **The herd is the design's center of gravity.** Strong candidates volunteer the post-purge stampede scenario and show the coalescer bounding origin fetches to one per asset per region. Weak candidates discover it when prompted.
3. **Purge as distribution, not deletion.** Strong candidates describe tree fan-out, tombstone-first semantics, and the partition backstops (queued sync, TTL floor). Weak candidates say "invalidate the key" with no mechanics.
4. **Media handled as chunks.** Strong candidates bring up range requests and 2 MB chunk decomposition unprompted when video enters the requirements.

## Common Red Flags

- A single-tier cache with the origin directly behind it.
- Purge by polling a database on a multi-second interval while claiming the 150 ms SLA.
- No coalescing - or coalescing mentioned without the purge-then-stampede scenario that justifies it.
- TLS at the edge answered with "the CDN handles it" and no key-management story.


## Using This Rubric in Mock Interviews

- Score during the deep dives, not after - the routing and purge answers reveal the candidate faster than the architecture sketch.
- A candidate who volunteers the thundering-herd scenario earns the section-5 strong mark even before failure traces are requested.
- Watch for the purge SLA to drive mechanics: any answer compatible with <150 ms across 10k nodes is push-based and tree-shaped; anything else is a tell.

## Related Content

- [Capacity Estimation](./CAPACITY.md)
- [Simulator Walkthrough](./CODE-WALKTHROUGH.md)
- [Netflix case study](../../case-studies/netflix-streaming/)

## Beginner vs Staff

### Beginner
- Scores 2 on sections 1-2, loses the deep dives and failure traces.
### Staff
- Scores 2 across sections and extends into keyless TLS, cache-key normalization, purge herd rate-limiting, and edge-compute cache-key implications.
