# Ride Sharing — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 1M active drivers, 250K ingest QPS, 2M WebSocket connections.)

## Mid level

1. **Why can't the location stream go straight into a database?**
   - **Expected direction:** 250K writes/sec (375K peak offered) rules out synchronous durable writes without massive sharding spend. Fire-and-forget into a stream (gRPC -> Kafka -> Flink -> Redis geo index) keeps the ack under 50ms; the index is transient and rebuildable, so losing a ping is harmless.
   - **Probe:** "What breaks if one ping is dropped?" (Nothing - the next ping arrives 4 seconds later. This is why the path can be loss-tolerant.)

2. **How does matching avoid giving one rider to two drivers?**
   - **Expected direction:** Assignment is the strong-consistency island: the match worker runs an atomic transaction that transitions the ride to `matched` and the driver to `on_trip` together, conditional on both still being eligible. A second matcher racing for the same ride or driver loses the conditional write and picks the next candidate.

3. **How do we improve ETA accuracy?**
   - **Expected direction:** Use road-network routing plus live segment speeds and periodic model recalibration. The platform assumes an external Maps API for base routing; the system's own contribution is fresh driver locations and trip telemetry feeding the speed estimates.

## Senior level

1. **How do we add pooled rides?**
   - **Expected direction:** Add seat-capacity constraints, detour thresholds, and multi-passenger route optimization. The hard change is matching: the assignment transaction now checks remaining capacity and projected detour, and the geo query must find drivers whose ROUTE (not just position) passes near the rider.

2. **How do we support multi-city expansion?**
   - **Expected direction:** Partition operational control by city/region while sharing identity and billing primitives. Matching, surge, and geo indexes are city-local (a driver never matches across cities), which conveniently matches how the data is already sharded; only account and payment state needs global reach.

3. **How do we handle peak demand supply gaps?**
   - **Expected direction:** Blend surge multipliers, wait queues, and proactive driver incentives. Surge is a zone-level async loop over supply/demand ratios; when it cannot clear the queue, explicit wait states (with honest ETAs) beat silent matching timeouts.

4. **How do we detect fraud/safety anomalies?**
   - **Expected direction:** Stream trip telemetry into rules + ML scoring for GPS spoofing and route anomalies. This consumes the same telemetry pipeline as traffic/surge - one ingest path, several stream consumers.

## Staff level

1. **How do we support multi-region outages?**
   - **Expected direction:** Introduce region-local failover modes with degraded feature flags. Trips in progress must complete locally even when cross-region control is down; matching can degrade to smaller zones, surge can freeze at last-known multipliers, and new account/billing operations are what actually fails closed.

2. **A stadium empties: 50K riders request in minutes from one cell. Walk the system.**
   - **Expected direction:** The geo index's hotspot problem made real. Finer-grained dynamic partitioning for the hot cell, matching workers scaled onto the hot partition, surge ramping to pull supply, and wait queues once supply is exhausted. The WebSocket fanout tier absorbs the status updates; ingest is unaffected because riders, not drivers, are the burst.
   - **Probe:** "What about the driver side of the same event?" (Drivers converge on the surge zone - the location pipeline sees a spatial skew of writes, which is exactly the hot-shard case the dynamic partitioning exists for.)

3. **Where can this design relax consistency, and where can it never relax?**
   - **Expected direction:** Never relax: the assignment transaction and trip state transitions (money and safety ride on them). Safe to relax: driver location freshness, surge multiplier lag, ETA precision during degradation, and presence/status fanout ordering.

## Variants and extensions

- **Pooled rides:** seat capacity + detour budgets turn matching into a route-overlap problem (see Senior #1).
- **Delivery/Eats:** same dispatch skeleton, but the "driver" carries goods - adding pickup prep time and multi-order batching to the assignment objective.
- **Scheduled rides:** moves matching from realtime to a reservation problem with a dispatch deadline, which relaxes latency but adds a commitment book.

## Interviewer probes to prepare

- "Driver accepts a ride at the exact moment the rider cancels. Who wins?" (The cancel is a conditional transition on ride state; if matching committed first, cancellation becomes a post-match cancel with its own policy - never a silently double-committed state.)
- "Your geo index node holding downtown dies. What happens in the next 30 seconds?" (Failover/rebuild from the location stream; matching in that zone degrades briefly or routes to a replica; no driver state is lost because the stream is the source.)
- "Why WebSockets instead of polling for status?" (2M clients polling at even 10s intervals is 200K extra QPS with worse freshness; persistent connections make status push nearly free per update.)

## Beginner vs Staff

### Beginner
- Answers each question with a new service.
### Staff
- Answers from the consistency split and the hotspot model, and knows which component absorbs each failure.
