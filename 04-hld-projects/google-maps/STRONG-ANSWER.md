# Google Maps & Navigation - Strong Answer

## Core Philosophy
A strong answer explicitly divides the architecture into two distinct data flows: the massive, cache-friendly read path for map rendering, and the high-throughput, stream-processed write path for real-time telemetry and dynamic routing.

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Requirements + sizing | 0-7 min | Two workloads; 1B DAU, 1M peak telemetry QPS, ~100 TB tiles |
| Map tile serving | 7-15 min | Vector tiles, QuadTree, 21 zoom levels, CDN |
| Telemetry pipeline | 15-25 min | Batching, Kafka, Flink map-matching, segment speeds |
| Routing engine | 25-34 min | Contraction Hierarchies, precomputation, graph cache |
| Rerouting loop | 34-40 min | Active sessions, edge penalties, pushed reroutes |
| Degradation + wrap-up | 40-45 min | Feed outage fallback, versioned graph rollback, variants |

## 1. Requirements & Sizing
> Say: "To design Google Maps at a 1B DAU scale, we must solve for two very different workloads. First, serving map tiles with ultra-low latency (<50ms). Second, ingesting massive amounts of GPS telemetry to compute real-time traffic and update navigation routes. Given 1B users driving roughly 35 minutes a week, batching GPS every 30 seconds results in over 10 billion events a day, or a peak of 1 million QPS. Standard databases will buckle under this write load."

## 2. Map Tile Serving
> Say: "For rendering, we cannot serve static PNGs. We must use Vector Tiles compressed as Protobufs. This reduces payload size from 20KB to 5KB per tile, saving petabytes of bandwidth, and shifts the rendering workload to the client's GPU. The globe is partitioned using a QuadTree. We precompute these tiles across 21 zoom levels, store them in S3, and serve them heavily cached via a global CDN. This ensures our <50ms read latency."

## 3. Telemetry & Live Traffic
> Say: "For the 1M peak QPS telemetry write path, we must decouple the clients from our databases. Mobile clients will batch GPS coordinates and push them to an API Gateway, which dumps them directly into Apache Kafka. From Kafka, a stream processing engine like Apache Flink will read the events. Flink performs 'map matching'—using algorithms like Hidden Markov Models to snap noisy GPS data to actual road graph edges. It then aggregates average speeds per segment and writes these live traffic updates to our In-Memory Route Graph Cache. Raw telemetry is flushed to Cassandra for offline analysis."

## 4. Routing & Precomputation
> Say: "Standard Dijkstra's algorithm is $O(V \log V + E)$, which is too slow to calculate a route from New York to LA on a graph with millions of nodes. Instead, we use hierarchical routing, specifically Contraction Hierarchies (CH). We use a massive offline MapReduce pipeline to precompute 'shortcuts' across major highways. At runtime, the Route Service queries the In-Memory Graph Cache and only needs to traverse local roads until it hits a precomputed highway shortcut, dropping route calculation latency to under 5ms."

## 5. Rerouting (The Loop)
> Say: "Finally, the system is a closed loop. Active navigation sessions are stored in a fast cache like Redis. When Flink detects a severe traffic penalty on an edge, it notifies the Reroute Service. The service checks Redis for any users currently routed over that edge, recalculates their ETA, and if a faster path exists, pushes a new route via WebSocket or Server-Sent Events to the client."

## The Two-Workload Frame

Everything above hangs on one separation: tile delivery is immutable, cacheable, and read-only, while telemetry and routing are mutable and stream-driven. Degraded traffic pipelines must never take down base routing or offline guidance - that sentence, said early, is what distinguishes the answer.

## 6. Degraded Modes

> Say: "Each data flow fails independently. If the traffic pipeline lags or dies, routing falls back to time-of-day historical speeds and static speed limits - tiles and base routing never notice. If a bad tile or graph release ships, we flip the manifest pointer back to the previous immutable version. If a graph-cache node is lost, queries route to healthy regional replicas while a replacement warms from S3 snapshots."

## 7. Offline Navigation

> Say: "For offline use, the client downloads a generalized route graph plus vector tiles for the planned corridor in advance. Deviation while offline triggers simplified local routing on that subset; on reconnect, the client re-syncs against the server route. This is why the routing graph format must be traversable client-side from the start."

## Numbers to Have on Call

- 1B DAU; ~35 min driving/user/week with 30s batching = 10B+ GPS events/day, ~1M peak QPS.
- Vector tile ~5KB vs raster ~20KB; 21 zoom levels; ~100 TB pre-rendered; tile read <50ms via CDN.
- Route calculation <1s SLA; Contraction Hierarchies get queries under 5ms after offline precomputation.
- Telemetry ingest ack <200ms; raw telemetry lands in Cassandra for offline analysis.

## Beginner vs Staff

### Beginner
- Recites the pipeline in order and stops.
### Staff
- Frames the two workloads as separate systems sharing one graph, and closes the loop: detection -> reroute -> degradation -> rollback, each with its owning component.
- Names the CH limitation unprompted - baked-in weights vs live traffic - and offers CRP's static-topology/dynamic-weights split as the resolution.
- Treats the closure-detection threshold as a product decision: a false closure reroutes thousands onto side streets.

