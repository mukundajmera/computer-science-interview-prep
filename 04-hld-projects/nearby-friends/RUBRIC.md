# Nearby Friends - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then map to the bands below. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---|---|
| Requirements & Constraints | 15% | Explicitly calls out battery drain, NAT, and the need to limit fan-out to online friends only. |
| Capacity Estimation | 15% | Correctly identifies the egress/fan-out QPS multiplier (~1.33M pushes/s) as the critical system bottleneck. |
| Architecture & Protocols | 20% | Selects WebSockets for low overhead and centralized server state; avoids mobile P2P pitfalls. |
| Fan-out Mechanism | 20% | Uses Redis Pub/Sub (or similar lightweight memory bus) tailored to user-specific channels. |
| State Management | 15% | Separates ephemeral real-time state (Redis TTL) from persistent analytics (Cassandra/Kafka). |
| Edge Cases | 15% | Handles WebSocket reconnect storms, celebrity fan-out limits, and offline-to-online state hydration. |

Note: the scenario is 10M DAU with 10% concurrent (1M concurrent users) - that yields ~33K/s ingest and ~1.33M/s fan-out. An earlier version of this rubric's sibling docs cited 10M concurrent (334K/s, 14M/s); if a candidate derives either consistently, accept it, but the DESIGN's committed numbers are the 1M-concurrent set.

## What Weak vs Strong Looks Like

1. **Requirements & Constraints (15%)**
   - Weak: "show friends on a map."
   - Strong: kills P2P immediately (battery, NAT), fixes the 5-mile radius, 30s updates, 10-minute TTL, and the online-only fan-out bound before drawing anything.

2. **Capacity Estimation (15%)**
   - Weak: one QPS number with no split.
   - Strong: derives ingest (~33K/s from 1M concurrent / 30s) AND fan-out (x 40 online friends = ~1.33M/s), and names fan-out as the system to design for; sizes the Pub/Sub tier (~14 nodes at ~100K msgs/s).

3. **Architecture & Protocols (20%)**
   - Weak: HTTP polling or a P2P mesh.
   - Strong: persistent WebSockets carrying both directions; stateless-tier thinking with the connection registry; centralized fan-out because mobile clients cannot be servers.

4. **Fan-out Mechanism (20%)**
   - Weak: "use a message queue" with no channel model.
   - Strong: user-centric channels (`channel:user:{friend_id}`) with the subscribe-on-connect flow, distance filtering at the last hop, and a celebrity push->pull fallback; can contrast with Geohash channels and say why they fit the strangers variant instead.

5. **State Management (15%)**
   - Weak: one database for everything.
   - Strong: Redis cache with 600s TTL (drop-off falls out of the TTL), Kafka copy, Cassandra history `(user_id, ts DESC)` written by async workers - history never on the critical path.

6. **Edge Cases (15%)**
   - Weak: no failure story.
   - Strong: reconnect storms (backoff WITH jitter), Redis node loss (re-subscribe; 30s self-healing, no replay needed), offline hydration (friend graph + batch cache read), history DB down (Kafka buffers; map unaffected).

## Performance bands

- **Strong Hire:** Quickly dismisses P2P, does the fan-out math accurately, designs a cleanly separated WebSocket/Pub/Sub architecture, and natively addresses the "offline friend comes online" state sync.
- **Hire:** Achieves the core WebSocket + Pub/Sub design but might need hints on separating the persistent storage path or managing the Redis cluster size.
- **Lean No Hire:** Struggles with the fan-out multiplier, attempts to use heavy HTTP polling, or tries to force a Geohash architecture that broadcasts to strangers.
- **No Hire:** Designs a mobile P2P system or fails to establish a working real-time connection model.

## Common Red Flags

- Fanning out to offline users "for completeness."
- Location history written synchronously on the update path.
- No TTL story - inactive friends linger forever.
- Reconnect handling without jitter (a self-inflicted DDoS on recovery).

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [System Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on protocol choice, loses estimation and edge cases.
### Staff
- Scores throughout and volunteers the celebrity bound, the jitter requirement, and the self-healing argument for loss-tolerance without prompting.
