# Search Autocomplete - Approach

## 1. System Overview
The system involves a read-heavy path for serving autocomplete suggestions and a write-heavy path for logging query analytics. A batch pipeline periodically aggregates data to build a new Trie snapshot for fast lookups.

The end-to-end shape from [DESIGN.md](./DESIGN.md): Client -> CDN -> API Gateway -> stateless Query Service -> Distributed Trie Cache (Redis) -> Trie Server cluster, with an async pipeline (Analytics Log -> Kafka -> Flink/Spark aggregator -> frequency DB -> Trie Builder) feeding it.

## 2. Interview Flow (45 Minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 5 min | Top-k, latency target, ranking by popularity, scope exclusions |
| Estimation | 7 min | QPS from DAU and keystrokes; Trie memory footprint |
| API + data model | 8 min | Suggest endpoint, analytics log, frequency table, Trie snapshot |
| Read path | 10 min | CDN/cache/Trie-server lookup chain and degraded mode |
| Write path | 8 min | Append-only log, aggregation, Trie rebuild and swap |
| Deep dive + wrap | 7 min | Node-level top-k caching, sharding, trending searches |

## 3. Framing: Read and Write Never Touch

Open with the separating insight: "Every keystroke is a read; popularity changes are a batch job." The read path must never wait on the write path, so suggestions come from an immutable, periodically rebuilt Trie snapshot. State the worked scenario the DESIGN uses: 10M DAU x 40 requests/day = 400M requests/day, ~4,630 QPS average, ~48,000 peak, with a <100ms P99 budget (PROBLEM states a larger 5B-searches/day scenario; same architecture either way).

## 4. Core Trade-offs
### 4.1. Real-time Trie Updates vs. Offline Batch Aggregation
**Approach:** Offline Batch Aggregation
- **Why:** Updating Trie nodes synchronously on every keystroke introduces lock contention and cache thrashing. The design employs an append-only analytics log + weekly/hourly aggregation job (MapReduce/Spark) to build immutable Trie snapshots loaded into memory.
- **Cost accepted:** suggestions lag real popularity; trending queries need a fast-path extension (see FOLLOW-UPS).

### 4.2. On-the-fly Traversal vs. Node-level Top-k Caching
**Approach:** Node-level Top-k Caching
- **Why:** Standard Trie traversal takes O(p + m log k) (p=prefix length, m=nodes in subtree). Storing pre-sorted top-5 queries at each Trie node reduces lookup to O(p) = O(1) (since prefix length is capped at 50 chars).
- **Cost accepted:** higher memory footprint, since every node carries its top-5 list.

## 5. Estimation: Memory Is the Constraint

- 48,000 peak QPS at <100ms is achievable with stateless services; the binding constraint is holding a ~100 GB Trie in RAM and serving from it.
- New query volume is small (~0.4 GB/day at 20 bytes/query), so the analytics pipeline is a throughput afterthought next to the read path.
- The uncertain assumption is popularity distribution (Zipf's law), which drives cache hit rates at CDN and Redis layers.

## 6. Read Path Detail

1. Client debounces keystrokes (~50ms per the DESIGN trade-off) and calls `GET /api/v1/search/autocomplete?q=prefix`.
2. CDN edge serves popular prefixes; misses go to the API Gateway (rate limited at 100 req/min per user/IP) and the stateless Query Service.
3. Query Service checks the Redis prefix->top-5 cache; on miss it hits the Trie Server cluster (sharded by consistent hashing on the prefix) and back-fills the cache.
4. Degraded mode: fast ~50ms timeouts on Trie/Cache, empty suggestions or browser-local cache rather than blocking the UI - stale beats down.

## 7. Write Path Detail

1. Executed searches append to the Analytics Log (append-only; idempotent reads make client retries safe).
2. Kafka ingests the log; a Flink/Spark streaming aggregator updates the query-frequency DB (`(query_string, frequency_count)` with time-based rollups).
3. The Trie Builder periodically rebuilds the snapshot from the DB and swaps it into the Trie Server cluster; if the job fails, the current Trie keeps serving (eventual consistency, stale acceptable).

## 8. Storage Strategy
- **Analytics Log:** Append-only distributed log (e.g., Kafka or raw logs to object storage).
- **Aggregated Data:** SQL or NoSQL database to store query frequencies.
- **Trie Store/Cache:** In-memory key-value store (e.g., Redis) or specialized Trie server to hold the compiled Trie with node-level top-k cache.

## 9. Wrap-Up Pattern

Restate the latency target and peak QPS, the read/write separation, the offline-batch trade-off accepted, and the first scale move (prefix sharding plus a streaming fast path for trends).

## Beginner vs Staff

### Beginner
- Designs one service that stores queries and searches them.
### Staff
- Separates read and write paths first, prices the Trie in RAM, and treats consistency as a dial deliberately set to "stale but up."
