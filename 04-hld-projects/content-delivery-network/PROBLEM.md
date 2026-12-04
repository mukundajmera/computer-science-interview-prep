# Content Delivery Network (CDN) System

## Problem Statement

Design a Content Delivery Network (CDN) that accelerates web content delivery, particularly focusing on Edge Caching and Media Delivery (such as large videos). The system needs to efficiently route users to the nearest Edge Point of Presence (PoP), cache static and dynamic content, minimize origin fetches through coalescing, and support near-realtime global cache purging.

---

## Requirements and Constraints

### Functional Requirements

1. Route users to the nearest/optimal Edge PoP.
2. Cache static media (images, large videos) and dynamic assets using standard headers (`Cache-Control`, `ETag`).
3. Support range request caching for large videos.
4. Support fast global cache purge fan-out.
5. Provide a 2-tier caching hierarchy (Edge PoP -> Regional Origin Shield -> Customer Origin Server) to protect origin servers.

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Latency (Cache Hit) | < 50 ms P99 |
| Cache Purge Latency | < 150 ms to 10,000 edge nodes globally |
| Availability | 99.99% |
| Durability | Caches are transient; authoritative data remains at the Origin |
| Cache Hit Ratio | > 90% at Edge |
| Origin Coalescing | Collapse 100 concurrent requests for the same asset into 1 origin fetch |

### Capacity Assumptions

- 1 Billion DAU.
- Average asset size: 1 MB (mixed workload: 10KB images to 500MB videos).
- Users request 50 assets per day on average.
- Network bandwidth peak: 100 Tbps globally.
- Total Edge PoPs: 500.
- Nodes per PoP: 20 (Total Edge nodes: 10,000).

### Constraints
- Must handle temporary network partitions without crashing.
- Purge must propagate securely and reliably.

### Users and scope
- End users read through the edge; content owners publish and purge; origin operators depend on the shield tier for protection.

### Example scenarios
1. **Viral premiere**: 100 concurrent requests for the same uncached video segment hit one PoP. Request coalescing collapses them into a single origin fetch; the other 99 wait on the in-flight fetch, which is how the origin survives a cold cache on a hot asset.
2. **Breaking-news purge**: a publisher purges an image; the purge fans out to all 10,000 edge nodes within the 150 ms target.
3. **Average load check**: 1B DAU at 50 assets each is 50B requests/day, about 579K per second (50,000,000,000 / 86,400). At a 90% edge hit ratio, origin-side traffic is about 58K requests per second - the shield and coalescing exist for the rest.

### Out of Scope

- Detailed DNS infrastructure design beyond the routing mechanisms (Anycast/GeoDNS).
- Detailed edge compute platform logic (serverless functions at edge).
- Analytics and billing pipelines.

---
