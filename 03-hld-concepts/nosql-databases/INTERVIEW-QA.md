# NoSQL Databases — Interview Q&A

## 1) When would you choose NoSQL over SQL?

Choose NoSQL for high-scale distributed workloads where horizontal scalability, flexible schema, and partition-tolerant designs are more important than rich relational querying.

## 2) How does data modeling differ from relational systems?

NoSQL models are query/access-pattern first. You often denormalize data and design around partition keys to avoid expensive cross-partition operations.

## 3) What is tunable consistency?

Some NoSQL systems allow per-request consistency choices (for example, stronger reads for critical paths and eventual reads for lower-latency/cost paths).

## 4) What causes hot partitions and how do you avoid them?

Skewed partition keys funnel disproportionate traffic to a subset of nodes. Mitigations include better key design, bucketing, and adaptive routing.

## 5) What are common interview trade-offs?

- Consistency vs availability/latency
- Denormalization speed vs update complexity
- Managed service simplicity vs vendor coupling

## 6) What are the four NoSQL data models, and when does each fit?

Document stores keep JSON-like documents and fit content, profiles and catalogs whose attributes vary; the key design decision is embedding related data for read speed versus referencing it to avoid unbounded documents. Key-value stores are distributed hash tables with sub-millisecond point lookups, ideal for sessions, caches and counters, but they cannot query inside the value. Wide-column stores distribute rows by partition key and sort within a partition by clustering key, built for massive write volume like telemetry and event logs. Graph databases store nodes and edges with direct pointers, so traversals stay cheap as data grows, which suits social graphs, fraud rings and recommendations.

## 7) What does denormalization actually cost?

It buys read speed by copying data, and the bill arrives on writes: one logical change must be applied to every copy, so update code fans out and inconsistency windows open between copies. Every new access pattern can demand a new table or index plus a backfill, not just a query change. The interview point is that denormalization is a deliberate exchange, not a free optimization: you accept update complexity and storage growth where the read pattern justifies it, and you keep a source of truth to rebuild derived copies from.

## 8) How do you use CAP correctly in an interview?

CAP only bites during a network partition: you must choose between refusing writes to stay consistent or accepting writes and serving potentially stale or conflicting data. Outside a partition, the real dial is consistency versus latency on every request, which is what tunable consistency levels expose. Strong answers name the system's behavior per operation rather than labeling the whole database CP or AP. They also note that "eventual" needs a convergence mechanism, such as read repair or anti-entropy sync, to be more than a hope.

## Deep Dives

- [Cassandra Interview Q&A](../cassandra/INTERVIEW-QA.md)
- [DynamoDB Interview Q&A](../dynamodb/INTERVIEW-QA.md)
