# ZooKeeper: Deep Dive and Architecture

**Deep dive**: See [Distributed Coordination](../distributed-coordination/THEORY.md) for canonical theory.

## What is it?

ZooKeeper is a distributed coordination service used to manage cluster metadata, leader election, service membership, configuration state, and distributed locks. It is deliberately small in scope: not a database, not a message queue, but a highly available place to keep a little bit of state that an entire cluster must agree on, and to learn immediately when that state changes.

## 1. Data Model: The Znode Tree

ZooKeeper exposes a hierarchical namespace like a filesystem: **znodes** at paths such as `/app/servers/node-7`, each holding a small blob of data (kept to kilobytes by design; the whole tree is held in memory for fast reads). Four znode types matter:

- **Persistent:** survives the session that created it.
- **Ephemeral:** deleted automatically when the creating session ends - the primitive for membership ("which workers are alive right now").
- **Sequential:** the service appends a monotonically increasing counter to the path name - the primitive for ordering and queues.
- **Persistent sequential / ephemeral sequential:** the combinations, which is what recipes like leader election and locks actually use.

**Watches** complete the model: a client registers a one-shot watch on a znode and gets notified when it changes. One-shot is the common mistake - after a notification fires you must re-register, and an event that lands between the read and the re-registration can be missed unless you re-read state when setting the new watch.

## 2. Write and Read Path

An **ensemble** is an odd number of servers (3 or 5 are typical) with one elected **leader** and the rest **followers**:

- **Writes** always go through the leader. The leader proposes the change, and the write commits once a **quorum** of servers acknowledges it (Zab, the ZooKeeper atomic broadcast protocol). Committed writes survive leader failure because a quorum always overlaps any future quorum.
- **Reads** are served by whichever server the client is connected to, straight from memory - no quorum, no leader hop. That is what makes reads fast and horizontally scalable, and it is why reads are not linearizable by default: a follower can be slightly behind. A client that needs the latest state issues `sync` first, or relies on session ordering plus watches.

Every write carries a monotonic transaction id (zxid), so all servers apply changes in the same order - this total order is what makes the recipes in section 4 safe.

## 3. Consistency and Failure Behavior

ZooKeeper is CP under the CAP framing: during a network partition, only the partition holding a quorum keeps serving writes; the minority side rejects them rather than risk divergence. Failure behaviors to design for:

- **Leader loss:** followers detect it, elect a new leader from the quorum, and the ensemble is briefly unavailable for writes during election (typically on the order of seconds, deployment-dependent - an estimate, not a guarantee).
- **Session expiry:** a client that loses contact longer than its session timeout has its session closed and its **ephemeral znodes deleted** - which is the desired behavior (a dead worker drops out of membership and releases its locks) but also the classic false-positive: a long GC pause can make a healthy client look dead.
- **Quorum loss:** with a 3-server ensemble, losing 2 servers stops all writes until one returns; reads on the surviving server also stop being trustworthy once it knows it has no quorum.

## 4. The Standard Recipes

The patterns ZooKeeper is actually deployed for, all built from ephemeral + sequential znodes and watches:

- **Leader election:** each candidate creates an ephemeral sequential znode under `/election`; the lowest sequence number leads; everyone else watches the znode just before theirs, so a failure wakes exactly one successor instead of the whole herd.
- **Group membership:** one ephemeral znode per live worker under `/members`; watchers on the parent learn of joins and leaves.
- **Distributed locks:** same shape as election - the lowest sequencer holds the lock; watch-your-predecessor avoids the herd effect where every waiter storms the service on each release.
- **Configuration:** a persistent znode holding config; watchers reload on change.

## 5. When to Choose ZooKeeper

Choose it when a cluster needs a small amount of strongly consistent, totally ordered, watchable state: coordination for distributed systems (Kafka historically, HBase, many Hadoop-era systems), leader election, membership, and locks. Do not use it as a general data store (data belongs in memory and stays small) or a high-rate event bus (watches are notifications, not a stream). Newer systems often pick etcd or Consul instead - same family of primitives (etcd uses Raft, adds a gRPC/HTTP API and leases; Consul bundles service discovery and health checks) - but the znode model and its recipes remain the reference design interviews expect you to reason about.

## 6. Trade-offs

1. **Strong coordination vs. availability during partitions.** Quorum writes give you a single ordered story of the world, but the minority side of a partition simply stops accepting writes; systems that must keep accepting writes during partitions need an AP design instead.
2. **Fast local reads vs. recency.** Serving reads from any follower's memory scales reads beautifully, but a follower can lag; correctness-sensitive flows need `sync` or must route through the leader.
3. **Simple primitives vs. recipe discipline.** Ephemeral sequential znodes plus watches can build almost any coordination pattern, but every recipe has a known pitfall (one-shot watch gaps, herd effects, session-expiry false positives from GC pauses) that you inherit the moment you hand-roll it.

## 7. Sizing Example (Labeled Estimates)

Suppose a 500-node cluster tracks membership: 500 ephemeral znodes of ~100 bytes each (estimate) is ~50 KB of state (estimate) - trivially small, which is the point: ZooKeeper fits when the shared state is metadata-sized. If each of 5,000 clients (estimate) watches the membership parent, a single node failure fans out 5,000 notifications at once (estimate); flattening that storm is why the watch-your-predecessor pattern exists. The arithmetic to carry: ensemble read capacity scales with servers, write capacity does not - every write still costs a quorum round trip.

## 8. Failure Modes to Handle

1. **Herd effects:** thousands of watchers firing on one znode change; use sequential watching so each event wakes one waiter.
2. **Session-expiry false positives:** long GC pauses or network stalls close healthy sessions; tune timeouts to the application's pause budget.
3. **Watch gaps:** events missed between a one-shot watch firing and re-registration; always re-read state when re-registering.
4. **Write-storm through the leader:** all writes funnel through one leader; high write rates degrade the whole ensemble.
5. **Data growth:** using znodes as a data store blows the in-memory model and slows snapshots and recovery.

## Code and Tests
This directory (`zookeeper/`) is the canonical location for implementation examples and tests.

## 📊 Diagrams

- [Ensemble write and watch](./diagrams/ensemble-write-and-watch.mmd) - shows a client write forwarded to the ensemble leader, committed by a quorum of followers, reads served locally, and a watch notifying a client when a znode changes.
