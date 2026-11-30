# Nearby Friends - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Numbers use the DESIGN scenario: 10M DAU, 1M concurrent, ~33K/s ingest, ~1.33M/s fan-out.)

## Mid level

1. **Why WebSockets and Redis Pub/Sub instead of HTTP polling or Kafka?**
   - **Expected direction:** Polling at 30s cadence from 1M concurrent users multiplies handshake overhead for mostly-empty responses; one persistent full-duplex WebSocket carries both update directions. For fan-out, Redis Pub/Sub is a lightweight in-memory bus with sub-millisecond routing and no retention - exactly right for loss-tolerant, 30-second-refresh location pings. Kafka is the wrong tool on the hot path (built for durable streams, heavier per-message cost), though the DESIGN does use it for the async history copy.
   - **Probe:** "Why did you choose Redis over Kafka for the fan-out?" (Same answer, framed as delivery semantics: ephemeral fire-and-forget vs durable log.)

2. **Offline to Online Transition: a user opens the app after hours away - how exactly do they get the initial state?**
   - **Expected direction:** They missed every Pub/Sub message, so the server rebuilds state from the Redis location cache: fetch friend list from the Friend Graph Service, batch-read `loc:{friend_id}` for all friends, filter to within 5 miles, send the initial list, then subscribe the connection to each friend's channel for live updates. Friends whose TTL expired simply do not appear - which is the 10-minute drop-off requirement working as designed.

3. **If the Cassandra history database goes down, does the real-time map still work?**
   - **Expected direction:** Yes - history is deliberately off the critical path. Location events buffer in the Kafka topic while Cassandra is down, and workers catch up on recovery. The live map reads only the Redis cache and Pub/Sub channels.

## Senior level

1. **Redis Pub/Sub Scaling: at ~1.33M messages/sec, how do we partition the cluster, and what happens if a node holding a popular user's channel goes down?**
   - **Expected direction:** Shard channels by `user_id` hash across ~14 nodes (at ~100K msgs/sec each). Node loss: clients' WebSocket servers detect the broken subscription and re-subscribe after failover; because updates are loss-tolerant and refresh every 30 seconds, the map heals itself within one update interval - no replay is needed or wanted.

2. **The Celebrity Problem: a user with 5,000 friends and 500 online causes massive localized fan-out. Throttle or degrade?**
   - **Expected direction:** Bound it per-user: above a threshold of online friends (e.g., >1,000), switch that user's updates from push to pull - interested clients poll the Redis cache for that user instead of the system publishing to 500 channels. The alternative (sharding the celebrity's channel) spreads load but keeps the write amplification; pull collapses it.
   - **Probe:** "Why not just use Geohash channels for everyone?" (Geohash channels broadcast to a grid - right for strangers, wrong for a friends-only graph; user channels express exactly the friend subscription set.)

3. **WebSocket Reconnect Storms: a load balancer drops 1 million connections at once. How do we survive the reconnect stampede?**
   - **Expected direction:** Client-side exponential backoff with jitter (spread over tens of seconds), so auth and friend-graph services see a ramp, not a wall. Server-side: shed load on non-critical calls (skip initial-list hydration for a moment, serve cache-only), and size the connection tier with headroom above steady state.

## Staff level

1. **"Discover Strangers" Variant: show ANYONE within 1 mile - what changes architecturally?**
   - **Expected direction:** User-centric channels break - you cannot subscribe to millions of potential strangers. Move to Geohash grid channels: publishers post to `channel:geohash:{cell}`, subscribers listen to their own + adjacent cells, with cell size tuned to the radius. New problems: crossing a cell boundary means re-subscribing, and dense urban cells become hot - sub-divide cells adaptively.

2. **Battery Optimization Variant: replace the fixed 30-second interval - how does the client decide when to update?**
   - **Expected direction:** Event-driven cadence: local motion sensors (accelerometer/gyroscope) gate updates - stationary users drop to minutes-long intervals or silence; significant-change location APIs trigger on movement. Server-side TTL and fan-out logic are unchanged; only the ingest rate falls.

3. **Privacy Controls: some friend groups should see only the city, not exact coordinates. Where does fuzzing live?**
   - **Expected direction:** At the publish boundary, per (sharer, viewer-group) policy - the server resolves the viewer's privacy tier before pushing and degrades precision (snap to city centroid/grid) for restricted groups. Doing it server-side keeps exact coordinates off restricted clients entirely; doing it client-side would leak raw data over the socket.

4. **What breaks first at 10x - 10M concurrent users?**
   - **Expected direction:** Fan-out again: ~13.3M pushes/sec needs ~10x the Pub/Sub tier, and per-connection subscription state (each client subscribed to ~40 channels) strains WebSocket servers - move subscription bookkeeping into the routing layer and consider Geohash hybrids for dense regions. Ingest (~333K/s) remains comfortably handled by scaling the connection tier.

## Variants and extensions

- **"Discover Strangers" Variant:** Modify the design so users can see *anyone* within 1 mile. How does the architecture change from user-centric channels to Geohash grid channels?
- **Battery Optimization Variant:** Instead of a fixed 30-second interval, implement a dynamic interval. How does the client decide to update? (e.g., using local accelerometer/gyroscope to detect movement, or expanding the radius if battery is low).
- **Privacy Controls:** Users want to be "fuzzy" to certain groups of friends (e.g., showing only the city they are in, not exact coordinates). Where in the pipeline is this fuzzing logic applied?

## Interviewer probes to prepare

- "Why did you choose Redis over Kafka for the fan-out?"
- "Walk me through the exact network hops when User A's phone moves 100 feet and User B (a friend) is looking at the map."
- "If the Cassandra history database goes down, does the real-time map still work?"

## Beginner vs Staff

### Beginner
- Answers each question by adding infrastructure.
### Staff
- Answers by finding the bound the question tests - online-only, per-user, per-cell, loss-tolerant - and showing where the design already enforces it.
