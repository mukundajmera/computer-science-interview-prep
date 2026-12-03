# Google Maps & Navigation - Problem Statement

## 1. Problem Statement
Design the backend infrastructure for a global mapping and navigation system similar to Google Maps. The system must support map tile rendering, real-time telemetry ingestion, dynamic traffic-aware routing, and turn-by-turn navigation.

## 2. Core User Value
Provide users with seamless, fast, and accurate map viewing experiences alongside reliable point-to-point navigation that dynamically adapts to real-world traffic conditions.

### Users and scope
- Two distinct workloads share one backend: a static, read-heavy map-tile workload served to every client, and a dynamic read/write workload of telemetry ingestion, traffic aggregation and routing.
- Mobile clients are battery- and radio-constrained partners: they batch GPS locally and render tiles on their own GPUs.

### Constraints
- Raw GPS is noisy (urban canyons, tunnels); speeds are computed only after map matching snaps points to road segments.
- Continental-scale routing cannot run flat Dijkstra at query time; the road graph is preprocessed offline (Contraction Hierarchies) so queries jump across precomputed shortcuts in milliseconds.
- Telemetry (~1M peak QPS) is ingested asynchronously (gateway -> Kafka -> stream processing); the client is acknowledged quickly.

### Example scenarios
1. **Route query**: a cross-country request traverses local roads to the nearest highway, jumps across CH shortcuts, and returns in milliseconds instead of the seconds a flat search would need.
2. **Tunnel GPS noise**: raw points jump between parallel streets; the map-matching stage snaps them to the most probable segment before any speed is computed, so one bad fix cannot corrupt a segment's traffic estimate.
3. **Connection drop mid-trip**: the client already holds the vector tiles and route it needs, so turn-by-turn continues offline until the network returns.

## 3. Functional Requirements
- [ ] **FR1:** Map tile rendering across zoom levels (0 to 21).
- [ ] **FR2:** Route planning (fastest/shortest/avoid tolls).
- [ ] **FR3:** Turn-by-turn navigation with dynamic ETA.
- [ ] **FR4:** GPS location telemetry batching from mobile clients.

## 4. Non-Functional Requirements
| Requirement | Target |
|---|---|
| Latency | $< 50\text{ ms}$ for CDN map tile fetch; $< 1\text{ s}$ for initial route calculation |
| Network | Global low-latency map tile CDN |
| Resilience | Resilient navigation during cellular disconnects |
| Availability | High availability ($99.99\%$) |

## 5. Scale & Math
- **Traffic:**
  - $1\text{B MAU}$, $50\text{M}$ concurrent navigation sessions.
  - Client GPS batched every 15–30s.
- **Storage:**
  - Map tile storage: $\approx 100\text{ TB}$ pre-rendered across 21 zoom levels stored in S3 behind CDN edge POPs.
