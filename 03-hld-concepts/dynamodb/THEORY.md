# DynamoDB: Deep Dive and Architecture

**Deep dive**: See [NoSQL Databases](../nosql-databases/THEORY.md) for canonical theory.

## What is it?
Amazon DynamoDB is a fully managed, serverless NoSQL database service that provides fast and predictable performance with seamless scalability. It is key-value and document shaped, it scales horizontally without the operator provisioning nodes, and its data model descends from the original Dynamo paper: partition by key, replicate for availability, and keep the access patterns simple enough to stay fast at any scale.

## 1. Data Model: Tables, Keys, and Indexes

A table is a collection of items; each item is a set of attributes. The primary key has two optional parts, and they do different jobs:

- **Partition key (hash attribute)** decides which internal partition stores the item. DynamoDB hashes it and routes by the result, so the partition key controls both data distribution and which items a `Query` can reach together.
- **Sort key (range attribute, optional)** orders items that share a partition key. All items with the same partition key form an **item collection**, stored together and queryable with range conditions (`begins_with`, `BETWEEN`, comparisons) along the sort key.

Two index types extend access patterns:

- **Global Secondary Index (GSI):** a different partition and optional sort key over the same items. GSIs have their own provisioned throughput (or share on-demand) and are updated asynchronously, so reads from a GSI are eventually consistent only.
- **Local Secondary Index (LSI):** same partition key, different sort key; must be created with the table, and item collections with an LSI are capped in size.

The modeling rule mirrors Cassandra's: design the table and its GSIs around the known access patterns. There is no join and no ad-hoc relational querying; a new access pattern usually means a new GSI or a redesigned key.

## 2. Write and Read Path

**Writes:** a `PutItem`/`UpdateItem` targets exactly one item, routed by partition key. Writes are acknowledged after the write reaches enough replicas for durability within the region; the managed layer handles the replication. Conditional writes (`ConditionExpression`) provide optimistic concurrency: the write fails unless a predicate on the current item holds, which is how idempotent updates and compare-and-set patterns are built. Transactions (`TransactWriteItems`) group all-or-nothing writes across items at higher latency and throughput cost.

**Reads:** `GetItem` fetches one item by full primary key - the cheapest and most predictable operation. `Query` reads one item collection (partition key equality plus optional sort-key conditions). `Scan` reads everything, filtering afterwards; it is the expensive escape hatch, not an access pattern. Reads are **eventually consistent** by default and can be requested as **strongly consistent** at higher latency and twice the read cost - and only against the base table, never a GSI.

## 3. Capacity Modes and Scaling

- **On-demand:** DynamoDB scales throughput automatically and bills per request; the right default when traffic is spiky or unknown. Instant throughput is bounded by recent peaks - a table that idles and then receives a sudden, much larger burst can throttle until the allocation catches up.
- **Provisioned:** you declare read/write capacity units and pay for the reservation; auto scaling adjusts within bounds. Cheaper at steady, predictable load.

Throttling is per-partition as well as per-table: a hot partition key can throttle while the table as a whole has headroom, which is why high-cardinality, evenly accessed partition keys matter more than average load.

## 4. Consistency and Failure Behavior

Every partition is replicated across multiple Availability Zones within the region, so single-AZ loss is invisible to clients. The failure behavior worth designing for:

- **Throttling under skew:** a viral key concentrates traffic on one partition. Mitigate with write sharding (suffix the partition key and aggregate on read) or DAX caching for hot reads.
- **GSI lag:** GSIs update asynchronously; a read-your-own-write flow through a GSI can miss the just-written item. Design flows to read the base table when recency matters.
- **Regional failure:** base tables are regional. **Global tables** add multi-region, multi-active replication with last-writer-wins reconciliation between regions - concurrent writes to the same item in two regions resolve by timestamp, which is simple but can silently discard one of them.

DynamoDB Streams records every item change as an ordered, 24-hour log per shard, the standard hook for derived indexes, notifications, and cross-region fan-out.

## 5. When to Choose DynamoDB

Choose it when access patterns are known and key-shaped (session stores, user profiles, shopping carts, leaderboards, IoT state, metadata lookups), when you want operations off your plate entirely, and when load swings between quiet and very large - on-demand absorbs spikes that would need an over-provisioned cluster elsewhere. Avoid it when you need joins, ad-hoc analytical queries, or multi-item transactional workflows as the common case rather than the exception.

## 6. Trade-offs

1. **Predictable key-based speed vs. query flexibility.** Single-digit-millisecond `GetItem`/`Query` at any scale is real, but only for access patterns you designed keys for. Anything relational becomes a Scan, a GSI, or an export to another system.
2. **Managed scaling vs. cost shape.** On-demand removes capacity planning but bills per request, so a workload with a large, steady baseline can cost more than provisioned capacity or a self-managed store; provisioned flips the operational burden back onto you.
3. **Simple operations vs. consistency limits.** Default eventual consistency and GSI-only-eventual reads keep the system fast and available, but read-your-write guarantees need deliberate design: strong reads on the base table, conditional writes for correctness, and care around global tables' last-writer-wins.

## 7. Sizing Example (Labeled Estimates)

Suppose a session store holds 100 million sessions of ~2 KB each (estimate): ~200 GB of data (estimate: 100M x 2 KB). If 10% of sessions are touched per day with one write and two reads each (estimate), that is 10M writes and 20M reads daily, averaging ~115 writes/second and ~230 reads/second but peaking several times higher - provisioned capacity is sized for the peak, on-demand absorbs it. A 4 KB item read strongly costs one full read unit; the same item read eventually consistently costs half. The point is the arithmetic shape - item size, request mix, and peak-to-average ratio - not the specific numbers.

## 8. Failure Modes to Handle

1. **Hot partition key:** throttling despite table headroom; detect via CloudWatch contributor insights, fix with key sharding or caching.
2. **Scan in the serving path:** full-table scans eat capacity and latency budgets as data grows.
3. **GSI backpressure:** an under-provisioned GSI in provisioned mode throttles writes to the base table.
4. **Item-collection growth:** an unbounded sort-key collection under one partition key recreates the hot-partition problem inside one key.
5. **Stream consumer lag:** a slow Streams consumer ages records toward the 24-hour expiry and loses changes.

## Code and Tests
This directory (`dynamodb/`) is the canonical location for implementation examples and tests.

## 📊 Diagrams

- [Key routing and replication](./diagrams/key-routing-and-replication.mmd) - shows a request routed by hashing the partition key to a partition, a write acknowledged by a quorum of the partition's three replicas across availability zones, and a global secondary index updated asynchronously.
