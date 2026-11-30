# Nearby Friends - Strong Answer

## Summary of a Strong Interview Performance

A strong answer for "Nearby Friends" immediately recognizes the tension between mobile constraints and massive fan-out requirements.

This outline expands each segment with the specific moves that separate a strong performance. Numbers use the committed [DESIGN.md](./DESIGN.md) scenario: 10M DAU, 10% concurrent (1M concurrent users). (An earlier version of this document computed with 10M concurrent, arriving at 334K/s ingest and 14M/s fan-out; the DESIGN fixes concurrency at 1M.)

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---|---|---|
| Scoping + constraints | 0-6 min | Kill P2P; online-only, friends-only, 5-mile bound |
| Estimation | 6-13 min | Ingest vs fan-out; Pub/Sub node count |
| API + data model | 13-21 min | WebSocket payloads, Redis cache + TTL, Cassandra schema |
| Architecture | 21-33 min | Both paths: initial hydration and live update fan-out |
| Edge cases | 33-41 min | Storms, celebrity, node loss, history outage |
| Wrap-up + extensions | 41-45 min | Numbers recap; Geohash and battery variants |

**1. Scoping and Constraints:**
**Say:** "This feature is battery and network intensive. We cannot use a peer-to-peer model because keeping radio antennas awake constantly will destroy mobile battery life. Furthermore, we must strictly limit data transfer. Therefore, I will design a centralized system where clients send updates every 30 seconds, and the server pushes updates *only* for friends who are currently online and within a 5-mile radius."

**2. Identifying the Bottleneck:**
**Say:** "Let's look at the math. With 1M concurrent users updating every 30 seconds, we have an ingest rate of about 33,000 QPS. That's high, but easily handled by a horizontally scaled API tier. The real bottleneck is the fan-out. If an average user has 400 friends and 10% are online, every incoming update needs to be pushed to 40 other users. That means our internal routing system must handle 33,000 x 40 = roughly 1.33 Million messages per second. At about 100K messages per second per Redis node, that is about a 14-node Pub/Sub cluster. I need to design for that specific choke point."

**3. Architecture & Protocols:**
**Say:** "I'll use WebSockets for the client-server connection. It's full-duplex, meaning clients can push their 30s updates and receive friend updates over the same low-overhead TCP connection. 

Behind the WebSocket servers, I'll use a Redis Pub/Sub cluster. When User A comes online, their WebSocket server subscribes them to the channels of all their friends (e.g., `channel:user:{friend_id}`). When a friend sends a location update, their connected WebSocket server publishes the coordinate to that friend's channel. The Redis cluster routes it to User A's server, which calculates the distance, confirms it is under 5 miles, and pushes it down the socket to User A."

**4. State Management:**
**Say:** "We need to separate real-time state from historical analytics. 
For real-time, I'll use a Redis Key-Value cache storing `{lat, lng, timestamp}` with a 10-minute TTL. This handles the 'inactive friend drop-off' requirement automatically. When a user first opens the app, we query this cache to get the initial map state.
For historical analytics, I will not put that on the critical real-time path. Instead, the WebSocket server will drop a copy of the incoming location event onto a Kafka topic. Asynchronous workers will consume this topic and batch-write to a Cassandra wide-column store partitioned by `user_id` and clustered by `timestamp`."

**5. Handling Edge Cases:**
**Say:** "To handle connection storms—like if a load balancer drops 1 million users at once—I will implement exponential backoff and jitter on the mobile clients. To prevent a celebrity user with 10,000 friends from crashing their localized Pub/Sub node, we can implement a threshold; if a user has >1,000 online friends, we switch them from a 'push' model to a 'pull' model, requiring clients to poll for that specific user's location."

**6. Extending the Answer (if time remains):**
**Say:** "Two natural extensions: a 'discover strangers' mode would replace user channels with Geohash grid channels, since you cannot subscribe to unknown people - at the cost of cell-boundary re-subscription and hot urban cells. And a battery-optimized mode would replace the fixed 30s cadence with motion-triggered updates, cutting ingest without touching the fan-out design."

## Numbers to Have on Call

- 10M DAU, 1M concurrent, 30s cadence = ~33K updates/sec ingest.
- 400 friends x 10% online = 40 recipients per update = ~1.33M pushes/sec fan-out.
- ~14 Redis Pub/Sub nodes at ~100K msgs/sec each; 600s location TTL; ~144 GB/day history.
- Initial state: friend list + batch cache read on connect; live state: subscribe to friend channels, filter at the last hop.

Saying which number forced which component - fan-out forced Pub/Sub, TTL made drop-off free, Kafka kept history off the hot path - is what makes the design sound derived.

## Beginner vs Staff

### Beginner
- Walks through the happy path and stops.
### Staff
- Bounds the problem (online-only), quantifies the choke point (fan-out), and has a failure story for every component on the hot path.
