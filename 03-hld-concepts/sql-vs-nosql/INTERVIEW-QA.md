# Interview Q&A: SQL vs NoSQL

## 1) Is SQL better than NoSQL?
Neither is universally better. Choose based on consistency, query complexity, and scale profile.

## 2) When is SQL mandatory?
When strict transactional correctness across related entities is non-negotiable.

## 3) When is NoSQL clearly better?
When high-scale partitioned workloads with simple access paths dominate.

## 4) What is polyglot persistence?
Using multiple data stores in one system based on bounded context and workload.

## 5) How do you migrate from SQL to NoSQL safely?
Use dual-writes, backfill, consistency checks, and gradual traffic cutover.

## 6) How do read/write ratio and query predictability drive the choice?

If reads dominate and the access paths are known in advance, a NoSQL store modeled around those paths serves them at predictable latency under horizontal scale. If queries are ad-hoc or span many relationships, the relational query engine and secondary indexes answer questions you did not plan for. Write-heavy append workloads with simple key-based reads favor wide-column or key-value stores, since there is no read-before-write on the hot path. A useful interview move is to name the top three queries before naming any database. The store follows the access patterns, never the reverse.

## 7) What operational costs hide behind "NoSQL scales"?

Partition-key design becomes a permanent schema decision, and a skewed key creates a hot partition that no amount of added nodes fixes. Invariants the database does not enforce move into application code, where every writer must get them right. Each new access pattern may require a new table or index plus a backfill, so schema evolution is operational work, not a query change. Repairs, compaction tuning and consistency-level choices become ongoing operations. "It scales" is true only after those costs are staffed.

## 8) When does denormalization win? A worked example.

Take an order and its line items: if 99 out of 100 reads fetch the order with its items, embedding the items in one document turns every read into a single key lookup instead of a two-table join. The price shows up when an item description changes: the update must touch every order copy that embeds it, or readers see stale data until a repair pass runs. So the win is real only when the read pattern is that dominant and the embedded data changes rarely. That is the general rule: denormalize what is read together and written rarely.

## 9) Which projects show this trade-off?
- [Chat Service](../../04-hld-projects/chat-service/)
- [News Feed](../../04-hld-projects/news-feed/)
- [Ecommerce Backend](../../04-hld-projects/ecommerce-backend/)

## 7) Does choosing NoSQL automatically solve scale or availability?
No. Partition-key skew, hot keys, replication settings, consistency mode, and operational limits still determine behavior; validate the specific engine and topology.

## 8) What should a first capacity estimate include?
Convert daily volume to average and peak QPS, estimate retained raw bytes, then account for indexes, replicas, compaction, hot-key skew, and recovery headroom before comparing candidate designs.
