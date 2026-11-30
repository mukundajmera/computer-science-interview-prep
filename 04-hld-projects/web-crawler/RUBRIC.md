# Web Crawler — Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the 35-point bands below. Calibrated to [DESIGN.md](./DESIGN.md).

| Dimension | Weight | Strong signal |
|---|---|---|
| Scope control | 10% | Defines crawl boundary, robots policy, and freshness targets |
| Throughput sizing | 15% | Estimates URLs/sec, frontier growth, and storage footprint |
| API and contracts | 10% | Clear seed, pause, resume, and crawl-status interfaces |
| Data model | 15% | Frontier, visited fingerprint, fetch result, and index-ready document models |
| Architecture | 20% | Frontier scheduler, fetchers, parser, dedup, and storage are separated cleanly |
| Reliability + politeness | 20% | Per-host rate limit, retry budget, and content dedup strategy are explicit |
| Communication | 10% | Trade-offs between freshness, coverage, and cost are defended |

## What Weak vs Strong Looks Like

1. **Scope control (10%)**
   - Weak: "crawl the web."
   - Strong: per-job scope rules (allowed domains, max depth, MIME types), robots.txt as a hard contract, and a recrawl SLA split by priority (high-priority pages recrawled inside their window).

2. **Throughput sizing (15%)**
   - Weak: "millions of pages."
   - Strong: derives the DESIGN's numbers - 100M successful fetches/day (~1,157/s), ~120M attempts with ~20% failures, 50K/s peak burst, ~10 TB/day raw HTML, ~3.65 PB/year - and identifies politeness caps, not hardware, as the real throughput limiter under domain skew.

3. **API and contracts (10%)**
   - Weak: a single "start crawl" endpoint.
   - Strong: job lifecycle (create/pause/resume/stats), per-host error views, and frontier-lag operator endpoints - the observability FRs are treated as product surface.

4. **Data model (15%)**
   - Weak: one URLs table.
   - Strong: the four-entity split - `crawl_job`, `frontier_item` (priority + next_fetch_at), `visited_url` (fingerprint + s3_pointer), `host_budget` (token bucket) - with url_hash as the idempotency key.

5. **Architecture (20%)**
   - Weak: queue -> workers -> database.
   - Strong: the Mercator frontier (priority front queues, per-host back queues, min-heap scheduler), async DNS cluster, Bloom filter + SimHash dedup, and the NoSQL-metadata / S3-content storage split.

6. **Reliability + politeness (20%)**
   - Weak: "retry on failure."
   - Strong: named failure stories - fetcher crash (lease expiry + idempotent reinsert), robots staleness (fail closed per host), 429 spike (lower refill rate), crawler traps (depth caps + domain budgets bounding blast radius), parser backlog (pointer-first storage + fetch throttling).

7. **Communication (10%)**
   - Weak: tool recital.
   - Strong: defends freshness-vs-politeness and coverage-vs-cost explicitly, with revisit triggers (e.g., Bloom filter false-positive rate above 5%, SPA coverage requiring a render pool).

## Score bands (0-35)
- **30-35:** Strong hire; correctness and web politeness constraints are handled.
- **22-29:** Hire; mostly solid with minor crawl-control gaps.
- **15-21:** Lean no-hire; crawler works conceptually but risks abuse or low quality.
- **<15:** No-hire; lacks frontier or dedup fundamentals.

## Common Red Flags

- robots.txt or rate limits treated as optional.
- One global queue with no per-host fairness story.
- No URL normalization before dedup.
- HTML stored in the primary database at petabyte scale.

## Related content
- [Caching](../../03-hld-concepts/caching/THEORY.md)
- [Rate Limiting](../../03-hld-concepts/rate-limiting/THEORY.md)
- [LLD Web Crawler](../../02-lld-projects/web-crawler/)

## Beginner vs Staff

### Beginner
- Scores on APIs and basic architecture, loses politeness and reliability depth.
### Staff
- Scores throughout and volunteers the Mercator structure, the trap-bounding budget, and the storage-split economics without prompting.
