# Google Maps & Navigation - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 1B DAU, ~1M peak telemetry QPS, ~100 TB of vector tiles across 21 zoom levels.)

## Mid level

1. **Why vector tiles over raster PNGs?**
   - **Expected direction:** Raster tiles (~20KB each) are pre-rendered images: they blur on rotation, cannot re-style client-side, and cost 4x the bandwidth. Vector tiles (~5KB protobufs) ship geometry and let the client GPU render - 75% bandwidth savings, smooth 3D rotation, and offline-friendly caching. The price is client CPU/battery, which modern phones absorb easily.
   - **Probe:** "When would raster still win?" (Very weak clients, or thumbnails/static map embeds where rendering once server-side is cheaper.)

2. **Why is plain Dijkstra not enough, and what replaces it?**
   - **Expected direction:** Dijkstra is O(V log V + E) over millions of road-graph nodes - far above the <1s route budget for a cross-country query. Contraction Hierarchies precompute shortcut edges offline so runtime search only climbs from local roads to highways and descends again, dropping queries to sub-5ms. A* on partitions is the acceptable middle answer; CH is the strong one.

3. **Walk me through one GPS ping's journey from phone to traffic layer.**
   - **Expected direction:** Client batches coordinates (battery + bandwidth) and posts to the gateway; events land in Kafka; Flink map-matches noisy points onto road edges (Hidden-Markov-model class algorithms), aggregates per-segment speeds, and updates the in-memory route graph cache; raw telemetry is flushed to Cassandra for offline analysis. Dynamic ETAs and reroutes consume the updated edge weights.

## Senior level

1. **How do you handle routing when a user goes entirely offline?**
   - **Expected direction:** The client preemptively downloads a generalized route graph plus the vector tiles for the planned corridor. Deviation while offline triggers local, simplified routing on that subset; when connectivity returns, the client re-syncs with the server route. Key design consequence: the routing engine must expose a graph format the client can traverse without the service.

2. **How do you detect road closures based purely on user telemetry?**
   - **Expected direction:** Anomaly detection on the stream: historically busy segments with sudden zero traversal (while nearby users stay active), or systematic reroute-away behavior, raise a closure candidate. A confidence threshold must be met before the live graph cache marks the edge "closed" - a single GPS gap must never close a road.

3. **How does the system scale to support hyper-local, sudden traffic spikes (e.g., a stadium emptying)?**
   - **Expected direction:** Kafka absorbs the burst; the stream processor scales task slots on the hot partitions; map-matching aggressively aggregates the dense signals into a single severe-congestion penalty on the affected edges; the reroute service then pushes alternatives to active sessions routed through the area - without recomputing routes for users who are nowhere near it.

4. **If Contraction Hierarchies require massive offline precomputation, how do you handle a sudden road closure that changes the graph?**
   - **Expected direction:** Standard CH bakes weights into the shortcuts, so live updates fight the precomputation. The production answer is Customizable Route Planning (CRP)-class variants that separate static topology from dynamic edge weights: the metric layer updates in seconds from the traffic pipeline while the topology shortcuts stay untouched. Full CH rebuilds remain an offline batch.

## Staff level

1. **The traffic feed (Kafka/Flink) goes down globally. What do users experience?**
   - **Expected direction:** Degrade, never fail: routing weights fall back to time-of-day historical speeds and static `speed_limit`; tiles and base routing are unaffected because they are separate data flows. Live rerouting stalls and clients show "traffic data stale." Watch consumer lag and stale-edge age; recovery replays the buffered stream.

2. **A bad routing-graph release ships. Walk the rollback.**
   - **Expected direction:** Tile bundles and CH graphs are immutable, versioned artifacts (`v{N}`) behind a manifest pointer; rollback is flipping the pointer to `v{N-1}` after canary route-error rates, ETA drift alerts, or client decode failures fire. Because artifacts are immutable, rollback is safe and instant; the fleet never runs a half-deployed graph.

3. **Ride-sharing variant: what changes architecturally?**
   - **Expected direction:** A-to-B routing stays, but the hot path becomes matching: precise pickup ETAs and spatial indexing (H3/S2 cells) to pair drivers and riders within a radius in milliseconds. Telemetry density per driver is far higher, and dispatch adds a stateful assignment problem that plain navigation never has.
   - **Probe:** "And for logistics?" (TSP/VRP sequencing over dozens of stops - an offline batch optimization problem, not a sub-second query problem.)

## Variants and extensions

- **Ride-Sharing (Uber/Lyft):** While similar, ride-sharing requires precise ETA calculation for pick-ups and spatial indexing (e.g., H3 or S2) to rapidly pair drivers and riders within a radius, rather than just A-to-B routing.
- **Logistics & Delivery:** Extends routing to the Traveling Salesman Problem (TSP) or Vehicle Routing Problem (VRP). The backend must compute optimal order sequences for dozens of stops, often relying heavily on offline batch processing rather than sub-second real-time queries.
- **Fleet Management:** Heavy focus on bulk routing and precise vehicle telemetry.

## Interviewer probes to prepare

- "If Contraction Hierarchies require massive offline precomputation, how do you handle a sudden road closure that changes the graph?"
  - *Probe response:* Standard CH struggles with dynamic weights. To handle live traffic, we often use variants like *Customizable Route Planning (CRP)*, which separates the static topology from the dynamic edge weights, allowing metric updates in real-time without full recomputation.

## Closure Confidence

A staff answer on telemetry-detected closures also names the false-positive cost: closing a road that is actually open reroutes thousands of drivers onto side streets, so the confidence threshold is a product decision with a blast radius, not just a model parameter.

## Beginner vs Staff

### Beginner
- Draws one pipeline and applies it to both workloads.
### Staff
- Opens by splitting static tiles from live telemetry, and has a degradation answer for each flow independently.
