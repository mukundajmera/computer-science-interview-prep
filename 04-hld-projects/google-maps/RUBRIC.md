# Google Maps & Navigation - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---|---|
| Requirements & Constraints | 15% | Correctly identifies the duality of the problem (static map tiles vs. dynamic routing/telemetry). Sizes storage for tiles and QPS for telemetry accurately. |
| Map Serving Architecture | 20% | Recommends Vector tiles over Raster. Articulates the QuadTree zoom level structure and appropriately places a CDN in front of object storage (S3). |
| Routing Algorithm | 25% | Recognizes Dijkstra is too slow for global routing. Suggests hierarchical routing (e.g., Contraction Hierarchies or A* on partitions) and offline precomputation. |
| Telemetry Ingestion | 20% | Designs a robust write path (Client Batching -> Gateway -> Kafka -> Flink -> Cassandra) capable of handling 1M peak QPS without bottlenecking. |
| Traffic & Rerouting | 10% | Explains map-matching (snapping GPS to edges) and how stream processors aggregate live speeds to update the in-memory route graph, triggering active session reroutes. |
| Trade-offs & Depth | 10% | Deeply understands the client vs. server processing trade-offs (e.g., battery life vs. data freshness, vector rendering). |


## What Weak vs Strong Looks Like per Dimension

1. **Requirements & Constraints (15%)**
   - Weak: "show a map, give directions."
   - Strong: splits the problem into static tile serving (read-heavy, cacheable) and live telemetry/routing (write-heavy, stream-processed) with separate SLAs: <50ms tiles, <1s routes, <200ms telemetry ingest ack.

2. **Map Serving Architecture (20%)**
   - Weak: "serve map images from a server."
   - Strong: vector tiles (~5KB protobufs vs ~20KB raster), QuadTree/Slippy addressing across 21 zoom levels, ~100 TB pre-rendered in object storage behind a global CDN, versioned tile URLs with stale-while-revalidate.

3. **Routing Algorithm (25%)**
   - Weak: "run Dijkstra on the road graph."
   - Strong: kills Dijkstra with the complexity argument, proposes Contraction Hierarchies with offline shortcut precomputation for sub-5ms queries, and knows the live-traffic answer (CRP: static topology, dynamic weights).

4. **Telemetry Ingestion (20%)**
   - Weak: "phones send GPS to the database."
   - Strong: client batching -> gateway -> Kafka -> Flink map-matching (HMM-class snapping to edges) -> per-segment speed aggregation -> in-memory route graph cache, with raw telemetry flushed to Cassandra; sized to 1M peak QPS.

5. **Traffic & Rerouting (10%)**
   - Weak: "update ETAs when traffic changes."
   - Strong: the closed loop - active sessions keyed in Redis, edge-penalty detection triggers the reroute service, faster-path recalculation pushed over WebSocket/SSE only to affected sessions.

6. **Trade-offs & Depth (10%)**
   - Weak: tool name-dropping.
   - Strong: client-vs-server trade-offs argued from battery, bandwidth, and freshness; degraded-mode design (historical speeds when the traffic feed dies; immutable versioned graphs for instant rollback).

## Performance bands

- **1-2 (Weak):** Proposes a monolithic DB for routing and telemetry. Uses Raster PNGs without considering bandwidth. Suggests standard Dijkstra for routing. Fails to decouple ingestion from processing.
- **3 (Okay):** Separates tiles and routing. Mentions CDNs. Uses Kafka for ingestion. Might struggle to explain map-matching or how hierarchical routing speeds up graph traversal.
- **4 (Solid):** Strong architecture. Justifies Vector tiles. Designs a scalable Flink/Kafka pipeline. Explains how live traffic updates the route graph.
- **5 (Strong):** Exceptionally clear on Contraction Hierarchies and offline precomputation. Nuanced understanding of map-matching algorithms (e.g., Hidden Markov Models). Perfectly sizes the system and explicitly discusses client-side batching trade-offs.

## Cross-links
- [PROBLEM.md](./PROBLEM.md)
- [DESIGN.md](./DESIGN.md)

## Common Red Flags

- Raster PNGs proposed with no bandwidth math.
- One database serving both tiles and telemetry.
- Dijkstra at global scale with no precomputation story.
- Live traffic treated as a reason to take routing down when the feed fails.
- No rollback story for a bad routing-graph release.

## Beginner vs Staff

### Beginner
- Scores on the tile path, loses the telemetry pipeline and the rerouting loop.
### Staff
- Scores throughout and volunteers CRP for live weights, the degraded-mode fallbacks, and the manifest-flip rollback unprompted.

