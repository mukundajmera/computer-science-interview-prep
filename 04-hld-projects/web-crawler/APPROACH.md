# Design Approach for Web Crawler

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): a Mercator-style URL Frontier (priority front queues -> per-host back queues -> min-heap scheduler) feeding stateless fetchers, with Bloom filter + SimHash dedup, NoSQL metadata, and S3 content storage.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 6 min | Scope boundary, freshness, robots/politeness policy |
| Capacity estimation | 6 min | URLs/day, frontier growth, host skew, storage |
| API + data model | 10 min | Crawl job APIs, frontier, visited, fingerprint model |
| Architecture | 13 min | Frontier scheduler, fetchers, parsers, dedup, storage |
| Deep dives | 7 min | Host-level throttling, retry classification, trap avoidance |
| Wrap-up | 3 min | Incremental recrawl and JS rendering extension |

## Suggested execution order
1. Define crawl scope and compliance constraints first.
2. Model host-aware frontier and dedup strategy.
3. Build fetch/parse/storage path with retries.
4. Add monitoring for crawl quality and failure hotspots.
5. Close with scale-out and focused-crawl variants.

## Framing: Politeness Is Correctness

Open with the constraint that shapes everything: "robots.txt and per-host rate limits are correctness requirements, not niceties - a crawler that violates them is a buggy product even when it is fast." Then the scale frame from PROBLEM/DESIGN: 100M successful fetches/day (~1,157/s average, ~1,389 attempts/s with ~20% failures), 50K fetches/s peak burst, ~2B tracked URLs, and 5% of the corpus recrawled daily.

## Estimation: Storage Split Is the Forced Decision

- Raw HTML: 100M pages x 100 KB = 10 TB/day, ~3.65 PB/year uncompressed (~1.2 PB/year compressed). That volume mandates the split: metadata in NoSQL (Cassandra/DynamoDB), content in object storage (S3) - blobs in a relational DB degrade fast.
- Frontier growth: ~10-20 links extracted per page means discovery outpaces fetching; prioritization and caps are required, not optional.
- Bandwidth is modest (~139 MB/s average, ~5 GB/s peak); the real constraint is per-host politeness, which can cap effective throughput far below cluster capacity when links skew to one domain.
- The system is network I/O bound: ~50ms DNS + ~500ms fetch per page - so fetchers need massive concurrency, not fast CPUs.

## API + Data Model: State Before Scheduling

- Job APIs: create (seed URLs, scope rules, max depth, politeness delay), pause, resume, stats, per-host errors, frontier-lag operator view.
- Four entities carry the design: `crawl_job` (scope + status), `frontier_item` (url_hash, host, priority, next_fetch_at), `visited_url` (url_hash, content_fingerprint, s3_pointer, status, error_count), `host_budget` (tokens, refill_rate).
- URL normalization happens before anything else: the `url_hash` of the normalized URL is the dedup and idempotency key everywhere.

## Architecture: The Mercator Frontier

1. **Front queues** bucket URLs by priority; a selector pulls biased toward high priority.
2. **Back queues** hold URLs for exactly one host each - this is what makes per-host politeness enforceable.
3. **A min-heap** tracks each back queue's earliest allowed fetch time; a worker pop gives one URL from one host and re-inserts the queue with the host's next allowed time.
4. **Fetchers** check robots.txt (Redis-cached, 24h TTL, fail-closed on miss) and the host token budget, resolve via the dedicated async DNS cluster, and stream HTML to S3.
5. **Parsers** extract links; the dedup engine (Bloom filter, then DB confirm) inserts only new URLs back into the frontier.

## Deep Dives to Prepare

- **Mercator vs plain queues:** why a priority queue alone cannot enforce per-host politeness across millions of hosts.
- **Dedup pair:** Bloom filter for exact URL membership (RAM-cheap, DB-confirm on hit), SimHash (64-bit, Hamming distance <= 3) or MinHash+LSH for near-duplicate content that MD5 misses.
- **Failure stories:** fetcher crash (frontier lease expires, another worker retries; idempotent url_hash inserts), robots staleness (fail closed per host), crawler traps (depth caps + per-domain crawl budget bound the blast radius), hot-domain bursts (back queues + min-heap guarantee fairness).

## Wrap-Up

Restate the three load-bearing choices: politeness-as-correctness, the Mercator frontier for priority + fairness, and the metadata/content storage split forced by petabyte-scale HTML.

## Beginner vs Staff

### Beginner
- Designs a queue, a worker pool, and a database.
### Staff
- Designs the scheduling data structure first, because at web scale the frontier IS the crawler - everything else is I/O.
