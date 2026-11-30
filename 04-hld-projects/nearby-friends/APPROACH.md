# Design Approach for Nearby Friends

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): WebSocket servers holding client connections -> Redis location cache (10-min TTL) + Redis Pub/Sub user channels for fan-out -> Kafka copy -> Cassandra/S3 history workers.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 5 min | Distance radius, update frequency, online vs offline behavior |
| Capacity estimation | 7 min | Concurrent users, fan-out multiplier, ingest and egress QPS |
| API + data model | 10 min | WebSocket payload schema, Redis location cache schema, Cassandra history schema |
| Architecture | 15 min | WebSocket connection management, Redis Pub/Sub fan-out, worker nodes |
| Deep dives | 5 min | Handling offline users coming online, scaling Redis Pub/Sub |
| Wrap-up | 3 min | Bottlenecks, P2P alternative constraints, Geohash extension |

## Suggested execution order
1. Establish the "online-only fan-out" core assumption to bound the problem.
2. Run the math explicitly to show why fan-out (~1.33M pushes/s) is the primary bottleneck over ingest (~33K/s).
3. Design the stateless WebSocket handler layer mapping users to connections.
4. Introduce Redis Pub/Sub per user channel to solve the fan-out efficiently.
5. Add the persistent location history sink using Cassandra or a stream pipeline.
6. Discuss failure modes (Redis node crash, WebSocket server disconnect).

Note: an earlier version of this file cited "334k/s ingest, 14M/s fan-out" - that assumed 10M CONCURRENT users. PROBLEM and DESIGN fix the scenario at 10M DAU with 1M concurrent, giving ~33K/s ingest and ~1.33M/s fan-out; this document and its siblings use those numbers.

## Framing: Kill P2P in the First Minute

Open with the mobile constraints: P2P is unviable because keeping radios awake destroys battery, and NAT/firewalls block inbound connections anyway. So the design is centralized: clients push every 30 seconds over one persistent WebSocket, and the server fans out ONLY to online friends within 5 miles. That one scoping decision - online-only, friends-only, 5-mile filter at the last hop - is what makes the problem tractable.

## Estimation: Fan-out Is the System

- 10M DAU, 1M concurrent (10% active), updates every 30s: ingest = 1M / 30 = ~33,333 updates/sec. A horizontally scaled API tier handles this easily.
- Average 400 friends/user, 10% online = 40 online friends per update: fan-out = 33,333 x 40 = ~1.33M pushes/sec. This is the bottleneck and the reason for a purpose-built Pub/Sub layer.
- Pub/Sub sizing: at ~100K messages/sec per Redis node, ~14 nodes cover the fan-out.
- Storage: real-time state is tiny (1M x 100B = ~100 MB in Redis); history is the heavy side at ~144 GB/day, ~52 TB/year - hence off the critical path.

## API + Data Model: Three Stores, Three Jobs

- WebSocket payloads: `location_update` (client -> server) and `friend_location` (server -> client) - minimal JSON, because every byte rides the 1.33M/s fan-out.
- Redis location cache: `loc:{user_id} -> {lat, lng, ts}` with a 600s TTL - the 10-minute inactivity drop-off falls out of the TTL for free.
- Pub/Sub channels: `channel:user:{user_id}` (friends subscribe); geohash channels reserved for the strangers variant.
- History: Cassandra `(user_id, timestamp DESC)` written by async workers from a Kafka topic - never on the real-time path.

## Architecture: Walk Both Paths

1. **Online read:** connect -> fetch friend graph -> query Redis cache for friends' latest locations -> filter > 5 miles -> send initial list -> subscribe the connection to each friend's user channel.
2. **Write:** update arrives -> write `loc:{user_id}` (TTL refresh) -> publish to `channel:user:{user_id}` -> Redis routes to subscriber WebSocket servers -> each server distance-filters and pushes to its connected clients -> a copy drops to Kafka for the history workers.
3. The 5-mile filter runs at the LAST hop (subscriber server), so a user's movement between geohash cells never requires re-subscription churn in the user-channel model.

## Deep Dives to Prepare

- **Offline -> online hydration:** the initial-list flow above; TTL means vanished entries are simply absent, matching the drop-off requirement.
- **Celebrity fan-out:** a user with thousands of online friends overloads one channel - threshold-switch them from push to pull (clients poll that user's location).
- **Reconnect storms:** load balancer failure dropping 1M connections - exponential backoff WITH JITTER on clients so auth and friend-graph services survive the stampede.
- **Redis node loss:** channels on the dead node are re-subscribed after failover; occasional dropped packets are explicitly acceptable (eventual consistency, next update heals in <= 30s).

## Wrap-Up

Restate: online-only fan-out bounds the problem, user channels make the 1.33M/s routable, the TTL makes inactivity free, and Kafka + Cassandra keep history off the hot path.

## Beginner vs Staff

### Beginner
- Designs for "everyone sees everyone."
### Staff
- Bounds the problem first (online friends only), then designs the fan-out as the primary system and treats ingest as trivial.
