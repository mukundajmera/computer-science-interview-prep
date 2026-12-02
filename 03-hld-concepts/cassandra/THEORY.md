# Cassandra: Deep Dive and Architecture

**Deep dive**: See [NoSQL Databases](../nosql-databases/THEORY.md) for canonical theory.

## What is it?
Cassandra is a distributed wide-column NoSQL database optimized for high write throughput, horizontal scalability, and high availability. It is masterless: every node can accept any read or write, so there is no primary to fail over and no single point of failure. CQL looks like SQL, which hides how different the engine underneath is; the sections below are the model behind the syntax.

## 1. Data Model: Partitions and Clustering

A table's primary key has two parts, and they do different jobs:

- **Partition key** decides which nodes hold the row. Cassandra hashes the partition key (by default with Murmur3) onto a token ring shared by the cluster. All rows with the same partition key live together on the same replicas.
- **Clustering columns** sort rows *within* a partition on disk. Range queries (`WHERE ts > ...`) only work along clustering columns inside one partition.

This is why Cassandra data modeling is query-driven: you design one table per query pattern, often duplicating data across tables, because a query that cannot be answered from a single partition forces the coordinator to scatter-gather across the cluster. `ALLOW FILTERING` exists but means "scan everything" and does not belong in a serving path.

A partition is the unit of distribution, so unbounded partitions (an ever-growing time-series bucket, a celebrity's followers) become hot spots and operational hazards. Bucket time-series data (for example one partition per device per day) to keep partition sizes bounded.

## 2. Write Path: Commit Log, Memtable, SSTable

A write lands in two places on the replica: appended to the on-disk **commit log** (durability) and inserted into the in-memory **memtable** (the sorted write buffer). There is no read-before-write and no random I/O on the write path, which is why Cassandra sustains very high write throughput.

When a memtable fills, it is flushed to an immutable **SSTable** on disk and the corresponding commit-log segment is retired. SSTables are never updated in place; over time a table accumulates many of them, and **compaction** merges them in the background, discarding overwritten values and expired tombstones. The common strategies are Size-Tiered (default, good for write-heavy workloads), Leveled (better read amplification, more write I/O), and Time-Window (for time-series data). See the [write-path and compaction diagram](./diagrams/write-path-compaction.mmd).

Deletes are **tombstones**: marker writes that hide the old value until compaction removes it. A delete is therefore a write, and heavy delete workloads accumulate tombstones that reads must skip until compaction catches up.

## 3. Read Path: Coordinator and Reconciliation

The node receiving a query acts as the **coordinator**: it hashes the partition key, finds the replicas, and forwards the request. Each replica merges the row's fragments from its memtable and the relevant SSTables, reconciling multiple versions of a cell by **last write wins** on the write timestamp. The coordinator then reconciles the replicas' answers the same way and returns the winner.

Last write wins is simple and fast, but it means a concurrent or delayed write with a lower timestamp silently loses, and clock skew between nodes can make the "wrong" write win. Timestamps are wall-clock by default, so keep replica clocks synchronized.

## 4. Replication and Tunable Consistency

Every partition is stored on **replication factor (RF)** nodes. Each request chooses a **consistency level**: `ONE`, `QUORUM`, `LOCAL_QUORUM`, `EACH_QUORUM`, `ALL`, and others. The standard mental model:

- Strong consistency needs `W + R > RF`. With RF=3, `QUORUM` writes plus `QUORUM` reads (2 + 2 > 3) guarantee a read sees the latest acknowledged write.
- `ONE`/`ANY` favor latency and availability over recency.
- `ALL` gives the strongest recency but fails the request when any replica is down, trading away Cassandra's main selling point.

Multi-datacenter setups replicate per keyspace across DCs; `LOCAL_QUORUM` keeps the quorum inside the caller's DC to avoid cross-region latency on every request.

## 5. Failure Behavior

- **Node loss:** because any node can serve any request, losing a replica is invisible to clients as long as the consistency level can still be met. Writes destined for a down replica are stored by a live node as **hints** (hinted handoff) and replayed when it returns, within a bounded hint window.
- **Read repair and anti-entropy repair:** replicas converge lazily on reads (read repair) and proactively via scheduled **repairs** that compare and sync replicas (merkle trees make the comparison cheap). Repairs are not optional maintenance: without them, deleted data can resurrect and replicas drift.
- **No split-brain by design:** with no leader, there is no failover election to partition. The failure mode shifts from "who is primary" to "can I still reach a quorum" - an `RF=3` cluster that loses two nodes can serve `ONE` but not `QUORUM`.

## 6. When to Choose Cassandra

Choose Cassandra when the workload is write-heavy and append-shaped, the access patterns are known in advance (so tables can be modeled per query), the dataset is large enough to need horizontal scale-out, and availability across nodes, racks, or regions matters more than immediate consistency. Time-series telemetry, event logs, messaging history, and multi-region session or activity stores are the canonical fits.

Avoid it when you need ad-hoc queries or joins, multi-row ACID transactions, or flexible read patterns over a small dataset - a relational database answers those directly, and Cassandra will fight you.

## 7. Trade-offs

1. **Write availability vs. query flexibility.** The same query-driven modeling that keeps writes and point reads fast makes ad-hoc questions expensive or impossible. Every new access pattern is a new table (and a backfill), not a new index.
2. **Consistency vs. latency and availability.** `QUORUM` buys recency at the price of waiting for multiple replicas, and cross-DC quorums add wide-area latency. Dropping to `ONE` restores speed but accepts stale reads; last-write-wins reconciliation can also silently discard a concurrent write, which some domains (counters without a special type, inventory) cannot tolerate.
3. **Masterless simplicity vs. background discipline.** No leader means no failover ceremony and no primary bottleneck, but the cluster only stays healthy if operators run repairs, watch tombstone buildup, keep clocks in sync, and give compaction headroom. The availability is real only if the housekeeping is.

## 8. Sizing Example (Labeled Estimates)

Suppose a telemetry workload writes 50,000 events/second at ~1 KB each (estimate). That is ~50 MB/s of ingest, or ~4.3 TB/day before replication (estimate: 50,000 x 1 KB x 86,400 s). At RF=3 the cluster stores ~13 TB/day of new data (estimate), so retention drives node count: 30 days of retention is ~390 TB replicated (estimate), spread across enough nodes that no node holds more than a few TB for manageable repair and compaction times. The point of the exercise is the shape of the arithmetic - ingest rate times retention times replication factor - not the specific numbers.

## 9. Failure Modes to Handle

1. **Hot partitions:** one partition key taking a disproportionate share of traffic or storage; fix by re-keying or splitting (salting, finer buckets).
2. **Tombstone buildup:** reads scanning thousands of tombstones get slow and can fail queries; comes from heavy deletes or TTL churn.
3. **Compaction falling behind:** SSTable count grows, read amplification rises, latency degrades - a capacity signal, not a bug.
4. **Repair backlog:** skipped repairs let replicas drift and deleted data resurface.
5. **Clock skew:** last-write-wins picks by timestamp, so skewed clocks lose or resurrect writes.
6. **Oversized partitions:** very large partitions stress heap during reads and compaction; bucket them by design.

## Code and Tests
This directory (`cassandra/`) is the canonical location for implementation examples and tests.

## 📊 Diagrams

- [Write path and compaction](./diagrams/write-path-compaction.mmd) - commit log, memtable, SSTable flush and background compaction.
