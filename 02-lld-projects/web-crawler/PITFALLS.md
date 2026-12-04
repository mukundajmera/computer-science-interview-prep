# Web Crawler - Common Pitfalls

## Common pitfalls
1. Treating raw URL strings as unique identifiers.
2. Scheduling before URL normalization and visited-set checks.
3. Ignoring host-level politeness and crawling too aggressively.
4. Mixing fetch, parse, retry, and frontier responsibilities in one class.
5. Leaving crawl depth, retry budget, or frontier size unbounded.
6. Marking a URL visited before the fetch succeeds. v1 and v2 mark at enqueue; v3's `store.add` runs before the fetch (Java v3 `Crawler`, Python v3 `crawler.py`). A failed fetch is never retried - and no version implements the per-URL retry budget the requirements list.
7. Trusting the Bloom-style bucket alone. v3's `FingerprintStore` keeps an exact set beside the short-hash bucket (Java `hashCode`, Python `md5(...)[:4]`) and confirms bucket hits against it; dropping the exact check silently loses pages to false positives.
8. Assuming threads make crawl semantics safe. Java v3's `Crawler` swallows fetch exceptions and still counts the request as completed; `ShardQueue` and `BackpressureController` synchronize the queue, not your correctness. A "completed" list entry does not mean a successful fetch.
9. Unbounded worker loops. v3 workers run `numTasks / numThreads` tasks each; on an empty queue Java v3 sleeps 10 ms and spins, with the loop bounded only by the task count and the running flag, while Python v3 breaks out after 10 idle tries. For Java v3, bounding comes from the shard queue, backpressure and `cancel()`, not from the loop.
10. Saying v3 adds concurrency. `ConcurrentCrawler` already exists in v2 in both languages (Java `ExecutorService` plus `HostRateLimiter`; Python threads with a lock). v3's real delta is sharding, fingerprint dedupe, backpressure, checkpointing and recrawl scheduling.

## Why these fail interviews
- They cause duplicate crawling and nondeterministic outcomes from the same seed set.
- They hide external-service pressure behind a local queue abstraction.
- They make restart, recovery, and metadata correctness hard to reason about.

## Mitigations
- Canonicalize and deduplicate before enqueueing work.
- Keep fetcher, parser, retry policy, host limiter, and frontier state as separate contracts.
- Persist fetch result metadata such as status, content hash, and fetch time.
- Encode retry reason categories and enforce max frontier guards.
- Mark a URL visited only after a successful fetch, or track attempted-vs-fetched explicitly.
- Keep an exact set next to any Bloom-style bucket and confirm collisions against it.
- Name the version that actually contains a concurrency feature before claiming it.
- Persist status, content hash and fetch time for every attempt, not only successful ones.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Rate limiting concept](../../03-hld-concepts/rate-limiting/THEORY.md)
