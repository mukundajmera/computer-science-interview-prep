# Ride Sharing — Interview Approach

A time-boxed plan, plus the decision table that frames the deep dives. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 1M active drivers, 250K location-ingest QPS peak, 2M WebSocket connections.)

## 1. Scope and Prioritize

- Lock core user flow: fare estimate -> request -> match -> trip lifecycle.
- State what is below-the-line to preserve time: payments, ratings, and detailed routing/ETAs (an external Maps API is assumed).

## 2. Quantify Load

- Convert location update frequency to write throughput: 1M drivers / 4s = 250K ingest QPS.
- Estimate ride-request bursts in dense zones; expect hotspot skew after large events.

## 3. Define Core Entities and APIs

- Entities: `Ride`, `Driver`, `DriverLocation`, `SurgeZone`.
- APIs for estimate, request, driver actions, and status retrieval.

## 4. Draw Architecture

- Separate location ingestion path from command path.
- Add matching worker and availability index.

## 5. Deep Dives

1. Assignment correctness and idempotency.
2. Geo-index strategy and boundary lookups.
3. Surge and ETA update loops.

## 6. Wrap-Up

- Re-state strong consistency for assignment and eventual consistency for location freshness.

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Scope + sizing | 0-8 min | Core flow, below-the-line list; 250K ingest QPS math |
| Entities + APIs | 8-14 min | Ride/driver/location/surge; request and status contracts |
| Location pipeline | 14-22 min | Fire-and-forget ingest (<50ms), stream to geo index |
| Matching | 22-31 min | Geo-index query, assignment transaction, idempotency |
| Surge + status | 31-38 min | Supply/demand loops, 2M WebSocket fanout |
| Deep dives + wrap | 38-45 min | Hot zones, cancellations, degraded mode |

## Decision table

| Decision | Chosen | Alternative | Trade-off accepted |
|:---------|:-------|:------------|:-------------------|
| Location ingest | Fire-and-forget stream (gRPC -> Kafka -> Flink -> Redis), <50ms write | Synchronous DB write per ping | A location can be a few seconds stale; ingest never blocks |
| Geo index | In-memory spatial index (Redis geo / H3-class cells) | RDBMS spatial queries | Boundary cells need neighbor lookups; index is rebuildable from the stream |
| Assignment | Strong: one driver, one atomic match transaction | Best-effort matching with cleanup | Matching is slower than pure fanout; double-dispatch never happens |
| Location freshness | Eventual consistency | Strong consistency per ping | Riders see slightly stale driver positions; the system survives 250K QPS |
| Surge computation | Async zone-level supply/demand loop | Per-request pricing computation | Prices lag demand by a loop interval; request path stays fast |

## Numbers to Have on Call

- 1M active drivers sending GPS every 4s = 250K ingest QPS (375K peak offered).
- 128-byte updates = ~32 MB/s average ingest bandwidth; Redis geo state ~100 MB total - the pipeline is CPU/network-bound, not RAM-bound.
- ~3.7K ride-state updates/sec; 2M concurrent WebSocket connections (1M drivers + 1M riders).
- SLAs: <50ms location write, <500ms status/pricing reads, 99.99% on matching and ingest.

## Beginner vs Staff

### Beginner
- Starts drawing the matching algorithm.
### Staff
- Starts with the two-consistency split (strong for assignment, eventual for location) and the 250K QPS ingest constraint - everything else follows from those.
