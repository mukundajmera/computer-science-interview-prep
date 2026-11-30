# Elasticsearch

**Deep dive**: See [Search Systems](../search-systems/THEORY.md) for canonical theory.

## What is it?
Elasticsearch is a distributed search and analytics engine optimized for full-text retrieval, filtering, and aggregations on document data.

## 1. Data Model: Documents, Indexes, and Shards

The unit of data is a JSON **document**; documents live in an **index**, the logical namespace a query targets. Every index is split into **shards**: a document is routed to one shard by hashing its id, and each shard is an independent Lucene index - the real engine underneath. **Replica shards** copy each primary for availability and read capacity, so an index's read throughput scales with replicas while its write capacity is fixed by the number of primaries (chosen at index creation, expensive to change later).

The structure that makes full-text search fast is the **inverted index**: for every analyzed term, a posting list of the documents containing it. Text fields are run through **analyzers** (tokenize, lowercase, stem, strip stop words) at index time, so the mapping - which fields are text, keyword, numeric, or geo - is the schema decision that determines what queries are possible.

## 2. Write Path: Buffer, Translog, Refresh

A document write is routed to its primary shard, which applies it and forwards it to the replicas; the write is acknowledged after the replica quorum responds. On each shard the document goes into an in-memory buffer and is appended to the **translog** for durability. A periodic **refresh** (about once per second by default) turns the buffered documents into a new searchable Lucene segment. That refresh interval is the reason Elasticsearch is **near real-time**: a just-indexed document is durable but not yet searchable until the next refresh. Segments accumulate and are merged in the background; deletes are tombstones in the same LSM style as Cassandra until a merge drops them.

## 3. Read Path: Scatter-Gather

A search request hits a **coordinating node**, which scatters the query to one copy of every shard of the index. Each shard runs the query locally against its Lucene segments and returns its top hits; the coordinator merges those partial results into one ranked list and, in a second fetch phase, retrieves the full documents for the final page. This scatter-gather is why the number of shards a query touches dominates latency - searching one index of 50 shards costs a fan-out of 50, and time-series layouts (one index per day) exist partly to keep that fan-out scoped to the queried time range.

Filters and aggregations ride the same path: filters are cached per segment and skip scoring entirely, which is why filtering is much cheaper than relevance scoring, and aggregations are computed shard-locally and merged at the coordinator.

## 4. Consistency and Failure Behavior

Elasticsearch is built for availability of search, not for being a system of record:

- **Write acknowledgment** waits for the primary plus enough replicas (quorum of the shard's copies), so an acknowledged write survives a node loss.
- **Node loss:** the cluster promotes a replica of each affected shard to primary and reallocates copies; searches keep running with the surviving copies.
- **Near-real-time visibility:** readers can miss documents indexed in the last refresh interval even though the writes were acknowledged - durability and visibility are separate.
- **Not a source of truth:** inverted-index storage, asynchronous segment merging, and refresh semantics make Elasticsearch the wrong place for the only copy of anything important. The standard pattern is a transactional database as the source of truth, with Elasticsearch kept in sync as a derived search view (via CDC, a stream, or reindexing) that can always be rebuilt.

## 5. When to Choose Elasticsearch

Choose it when the workload is search: full-text retrieval with relevance ranking, log and event analytics, filtering plus aggregations over large document sets, geo search, autocomplete, and faceted navigation. Its SQL-index counterpart answers "rows equal to X"; Elasticsearch answers "documents most relevant to this text, grouped and counted this way, in milliseconds". Avoid it as a primary transactional store, for workloads that are all point lookups (a key-value store is simpler), or when the team cannot operate its memory and shard-management discipline.

## 6. Trade-offs

1. **Search power vs. being a derived store.** You get relevance, analyzers, and aggregations no relational index matches, but the price is keeping Elasticsearch in sync with the real database and accepting that it can always lag or be rebuilt.
2. **Near real-time vs. immediate visibility.** The refresh interval keeps indexing cheap and throughput high; anything needing read-your-write search must force refreshes (expensive) or read from the source of truth.
3. **Scale-out vs. shard discipline.** Shards make horizontal scale possible, but too many small shards waste heap and slow every query's fan-out, while too few large ones limit parallelism - and the primary count is fixed at creation, so the choice is reindexed, not edited, when it is wrong.

## 7. Sizing Example (Labeled Estimates)

Suppose a logging workload indexes 20,000 documents/second at ~1 KB each (estimate): ~1.7 TB/day of raw documents (estimate: 20,000 x 1 KB x 86,400 s), before the inverted-index overhead and one replica. With daily indexes and 7 days of hot retention (estimate), the cluster holds on the order of tens of TB including replicas (estimate). Splitting each daily index into a handful of primaries keeps each shard in the commonly recommended tens-of-GB range (rule of thumb, vendor-tunable), which keeps merges and recovery times manageable. The arithmetic that matters: documents/day x size x index overhead x (1 + replicas) x retention days.

## 8. Failure Modes to Handle

1. **Shard explosion:** thousands of tiny shards exhaust heap and slow the cluster manager; consolidate indexes.
2. **Hot shards:** routing or time-series layouts that concentrate writes on one shard throttle indexing while others idle.
3. **Refresh pressure:** forced refreshes or very short intervals create segment churn and merge storms.
4. **Mapping explosions:** unbounded unique field names (for example ids used as field names) bloat cluster state.
5. **Split-brain without quorum:** misconfigured discovery on old versions could elect two primaries; modern versions require quorum-based voting - keep it intact.

## Code and Tests
This directory (`elasticsearch/`) is the canonical location for implementation examples and tests.

## 📊 Diagrams

- [Indexing write path](./diagrams/indexing-write-path.mmd): how a document write is routed to its primary shard, buffered and appended to the translog for durability, made searchable by the periodic refresh, and acknowledged after replica quorum.
- [Search scatter-gather](./diagrams/search-scatter-gather.mmd): how the coordinating node broadcasts a query to all shards and merges each shard's top hits into one ranked result set across the query and fetch phases.
