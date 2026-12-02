# Distributed Social Graph Engine - High-Level Design

## Requirements and Constraints

The full requirements are in [PROBLEM.md](./PROBLEM.md). The targets that shape this design:

| Requirement | Design target |
|---|---|
| Read path | `10M` read QPS with `P99 < 5 ms`, served mostly from Follower caches |
| Write path | `500,000` write QPS with `P99 < 50 ms` |
| Availability | `99.999%` for reads, including during a regional failover |
| Consistency | Eventual across replicas, read-your-writes for the user who wrote |
| Traversal | Point lookups and local `2`-hop traversals, not global graph analytics |

Out of scope: authentication, offline graph analytics such as PageRank, and media storage.

---

## 1. System Architecture

The system is built on a Two-Tier Cache architecture backed by a horizontally sharded relational database, deeply integrated with an asynchronous replication and invalidation bus.

### Core Components

1. **Web Tier / API Gateway:** Handles client requests, authentication, and routing.
2. **Follower Caches (L1):** 
   - Deployed alongside web servers.
   - Serve 99% of read requests directly from RAM.
   - Do not connect to databases.
   - Route cache misses and all writes to the Leader Cache.
3. **Leader Caches (L2):** 
   - One Leader cluster per database shard per region.
   - Acts as a reverse proxy for the DB.
   - Collapses concurrent cache misses (solves Thundering Herd).
   - Coordinates writes to the DB.
4. **Persistent Storage (DB Tier):**
   - Horizontally sharded MySQL (or similar RDBMS).
   - Sharded primarily by `id1` (the origin node of an edge).
5. **Asynchronous Invalidation Bus (Wormhole):**
   - Tails the DB binary logs (binlogs).
   - Publishes state changes to a message broker (e.g., Kafka).
   - Follower caches subscribe to these streams to invalidate or update stale data.

## 2. Data Model

The data model strictly abstracts everything into Objects and Associations.

### Objects (Nodes)
Represent entities (Users, Posts, Comments, Pages).
- `id`: 64-bit globally unique integer.
- `otype`: Object type (e.g., USER, POST).
- `data`: Key-value payload (usually JSON).

### Associations (Directed Edges)
Represent relationships (Friendships, Likes, Authorship).
- `id1`: Origin Object ID.
- `atype`: Association type (e.g., LIKES, FRIEND_OF).
- `id2`: Destination Object ID.
- `time`: 32-bit timestamp (used for ordering edge lists).
- `data`: Optional edge payload.

*Note: Bidirectional relationships (like Friendship) are modeled as two separate directed edges: `(A, FRIEND, B)` and `(B, FRIEND, A)`.*

## 3. Storage Schema & Sharding

We use a relational database for persistent storage due to its durability, secondary index capabilities, and mature replication tools (binlog).

**Objects Table:**
```sql
CREATE TABLE objects (
    id BIGINT PRIMARY KEY,
    otype INT NOT NULL,
    data BLOB
);
```

**Associations Table:**
```sql
CREATE TABLE associations (
    id1 BIGINT,
    atype INT,
    id2 BIGINT,
    time INT,
    data BLOB,
    PRIMARY KEY (id1, atype, id2),
    INDEX (id1, atype, time DESC) -- Crucial for fetching recent edges
);
```

### Sharding Strategy
- The primary sharding key is `id1`.
- All objects and their outgoing associations reside on the same logical shard.
- `Shard_ID = hash(id) % Total_Shards`.
- This ensures that fetching an object and its immediate outgoing edges is a single-shard operation.

## 4. The Two-Tier Cache & Request Flow

### Read Flow (Cache Hit)
1. Web server queries Follower Cache for `(id1, atype)`.
2. Follower returns the cached association list (usually just the top N most recent edges).

### Read Flow (Cache Miss)
1. Web server queries Follower. Miss.
2. Follower forwards query to the designated Leader Cache for `id1`'s shard.
3. If Leader has it, it returns to Follower.
4. If Leader misses, Leader queries the DB.
   - *Optimization:* If 10,000 followers ask the leader for the same edge simultaneously, the Leader collapses these into a *single* DB query (Request Collapsing).
5. DB returns to Leader. Leader caches it. Leader returns to Follower. Follower caches it.

### Write Flow (e.g., User A likes Post B)
1. Web server sends `add_association(UserA, LIKES, PostB)` to Follower Cache.
2. Follower forwards to Leader Cache.
3. Leader writes synchronously to the DB shard.
4. DB confirms write.
5. Leader updates its own cache and returns success to the Follower.
6. Follower updates its local cache (Read-Your-Writes consistency for User A).
7. Background: DB Binlog is tailed. An invalidation message `(UserA, LIKES, PostB)` is broadcast.
8. Other Followers holding stale lists for `UserA` process the message and update/invalidate their caches.

## 5. Handling Supernodes (The Celebrity Problem)

When `id1` is a celebrity (e.g., 100 million followers), storing the `(id1, FOLLOWER, *)` edge list on a single shard creates a severe hotspot.

### Solution: Edge Sharding / Virtual Buckets
Instead of sharding purely by `id1`, we partition the association list itself for massive nodes.
- **Normal nodes:** `Shard_ID = hash(id1) % K`.
- **Supernodes:** The association list is split across $M$ virtual buckets.
  - Bucket placement: `hash(id1, id2) % M`.
- **Writes:** To add a follower, we hash `(CelebrityID, FollowerID)` to find the correct bucket, and write to that specific shard.
- **Reads (Point Lookup):** "Does UserX follow Celebrity?" -> Hash `(CelebrityID, UserX)` -> Query specific shard. $O(1)$.
- **Reads (Scatter-Gather):** "Get 50 random followers of Celebrity" -> The Leader sends parallel queries to all $M$ shards, merges the results, and returns them.

## 6. Back-of-the-Envelope Calculations

### Throughput
- Read QPS: 10,000,000
- Write QPS: 500,000

### Storage (Graph Metadata only)
- Objects: 3 Billion users * ~1KB data = 3 TB.
- Associations: 10 Trillion edges.
  - Each edge row is roughly 40 bytes (`id1`(8), `atype`(4), `id2`(8), `time`(4), overhead).
  - Total Edge Storage = 10 Trillion * 40 bytes = 400 TB.
- **Total DB Storage needed:** ~400 TB (pre-replication).

### Network Bandwidth
- Assuming average read response is 1KB (fetching top 10 edges).
- 10M QPS * 1KB = 10 GB/sec = 80 Gbps. (Easily handled by a distributed Follower tier).

## 7. API Design

### Internal Graph API
Used by web tier to communicate with Follower caches.

```protobuf
// Objects
Object obj_get(int64 id);
Object obj_add(int otype, bytes data);
void obj_update(int64 id, bytes data);
void obj_delete(int64 id);

// Associations
void assoc_add(int64 id1, int atype, int64 id2, int32 time, bytes data);
void assoc_delete(int64 id1, int atype, int64 id2);

// Traversals
// Returns up to 'limit' associations of 'atype' originating from 'id1'
AssociationList assoc_get(int64 id1, int atype, int high_time, int low_time, int limit);

// Counts
int assoc_count(int64 id1, int atype);
```

## 8. Cross-Region Replication

For global availability:
1. **Primary Region:** Holds the DB Masters.
2. **Replica Regions:** Hold DB Read Replicas, plus their own complete tier of Followers and Leaders.
3. **Writes in Replica Regions:** Followers in Region B forward writes to the Leader in Region B. The Leader in Region B *forwards the write cross-region* to the DB Master in Region A.
4. **Replication:** DB Master (Region A) asynchronously replicates to DB Replicas (Region B).
5. **Invalidation:** The Invalidation Bus (Wormhole) handles propagating cache updates from the local DB replicas to the local Follower caches.

## Deep Dives

### Deep Dive A: Where the Database Load Really Comes From
- **Bottleneck:** `10M` read QPS looks like a database problem, but caches absorb most of it.
- **Sizing:** If Followers serve `99%` of reads, `100,000` reads/s reach the Leaders. Assume the Leaders hit `90%` of those, which sends about `10,000` reads/s to the database. Request collapsing lowers that further for hot keys.
- **Reading:** Writes dominate the database: all `500,000` write QPS reach it, against about `10,000` reads/s. Shard count and replication are sized for writes, and the cache tiers exist to protect the write path from read storms.
- **Trade-off accepted:** The Follower hit ratio is the lever. Dropping from `99%` to `98%` doubles the Leader load, so a cold Follower fleet after a deploy is the main risk.

### Deep Dive B: Supernode Bucket Sizing
- **Bottleneck:** One account with `100 million` followers has an edge list of about `4 GB` (`100M x 40 B`), too large for a single shard to serve and cache.
- **Chosen pattern:** Split the list over `M` buckets by `hash(id1, id2) % M`. With `M = 64`, each bucket holds about `1.6 million` edges, roughly `62 MB`.
- **Tail effect:** A scatter-gather over all `64` buckets is slow more often than one query. If each shard is slow `1%` of the time, at least one of `64` is slow in `1 - 0.99^64`, about `47%` of requests.
- **Optimization (not in the baseline):** "Get `50` random followers" does not need every bucket. Sampling `8` buckets cuts that chance to about `8%` (`1 - 0.99^8`) and still returns `50` edges.
- **Trade-off accepted:** Point lookups stay `O(1)`. Counting all followers needs a maintained counter, not a scatter-gather.

### Deep Dive C: Cross-Region Writes and the Write Target
- **Bottleneck:** In a replica region, a write is forwarded to the primary region's database master before it returns.
- **Effect:** The `P99 < 50 ms` write target holds in the primary region. In a replica region it grows by the cross-region round trip, which is a scenario assumption of `40-150 ms`, so the target is out of reach there unless the round trip is under about `40 ms`.
- **Chosen pattern:** The local Follower updates its cache on commit, which keeps read-your-writes for the writer. Other users see the edge after replication and invalidation.
- **Trade-off accepted:** Replica-region writers wait longer than the target in exchange for a single write master and no cross-region conflict resolution.

---

## 9. Cross-Links
- [PROBLEM.md](./PROBLEM.md)
- [APPROACH.md](./APPROACH.md)
- [diagrams/architecture.mmd](./diagrams/architecture.mmd)

## 10. Bottlenecks and Failure Modes

The two-tier Follower/Leader cache isolates MySQL shards from 10M QPS read storms, so failure handling focuses on preserving read-your-writes, preventing out-of-order cache invalidation, and recovering cleanly from tier or shard outages.

### Failure Modes

| Failure | Impact | Detection | Mitigation |
|---|---|---|---|
| Cache invalidation race | Stale edge lists persist in Followers when a slow DB fill overtakes a newer write | Version-skew counters, cache-vs-DB audit sampling, and stale-read reports | Stamp objects and edges with monotonic timestamps/versions; drop older fills or invalidations; serialize writes at Leader |
| Follower (L1) node failure | Local cache miss spike for web servers mapped to the failed Follower | Web-tier timeout/error spikes and Follower health-check failures | Re-route reads to peer Followers via consistent hashing; Leader collapses resulting concurrent misses |
| Leader (L2) node failure | Writes stall for the shard and Follower misses lose request collapsing | Leader heartbeat loss, write-path 5xx spikes, and DB connection surges | Fail over shard ownership to a standby Leader; rate-limit temporary direct DB fallback reads |
| Cross-region replication and Wormhole lag | Remote regions serve stale associations; writers may miss their own recent edits | MySQL replica lag metrics and Wormhole binlog-to-invalidation latency alarms | Update originating Follower synchronously for read-your-writes; pin recent writers to primary/Leader reads during high lag |
| Primary DB shard outage | Graph writes fail for `id1` keys owned by that shard; uncached reads time out | Shard write-error rate, MySQL health checks, and Leader DB pool exhaustion | Serve cached reads in degraded read-only mode from Followers/Leaders; fail over to promoted MySQL replica |

### Recovery and Rollback
- **Leader/Follower failover:** Stateless Followers fail over by remapping web-tier consistent hashing to healthy peers in the same datacenter while the Leader collapses cold-start misses; Leader failover promotes a standby Leader so one coordinator owns shard writes.
- **Read-your-writes under lag:** The originating Follower updates its local cache synchronously upon DB commit confirmation; if a user's next read hits a lagging Follower or remote region, session-pinned routing or a short-lived write-version token directs the read to the Leader or primary region.
- **Degraded read availability:** During a MySQL shard outage or cross-region network partition, Followers continue serving cached objects and recent edge lists while rejecting or shedding non-critical mutations until primary health returns.
- **Supernode and config rollback:** Changes to supernode virtual-bucket counts (`M`) or edge-list eviction thresholds roll out behind dual-read/dual-write feature flags so routing can roll back immediately without losing edges.

### Retry and Replay
- **Idempotent edge retries:** `assoc_add` and `assoc_delete` are idempotent on `(id1, atype, id2)` with client timestamps, enabling bounded retries with backoff on transient Leader-to-DB timeouts.
- **Bidirectional edge repair:** For mutual friendships (`(A, FRIEND, B)` and `(B, FRIEND, A)`), if the second shard write fails after the first commits, an asynchronous retry queue and periodic reconciliation backfill repair the asymmetry without distributed 2PC locks.
- **Binlog invalidation replay:** If Wormhole consumers drop or lag, they replay from durable MySQL binlog positions; if lag exceeds binlog retention, affected Followers run targeted key invalidation or a controlled cache flush.
- **Dead-letter isolation:** Unparseable or repeatedly failing invalidation events are routed to a dead-letter queue (DLQ) with alerting so one bad shard event cannot stall binlog tailing for healthy shards.

---
**Real-world reference**: See how LinkedIn solved this in the [LinkedIn case study](../../case-studies/linkedin-feed/)
