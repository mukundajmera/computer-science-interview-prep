# Web Crawler — Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to [DESIGN.md](./DESIGN.md).

1. Ignoring `robots.txt` and per-host politeness constraints.
2. Single global queue without host sharding, causing hot-domain starvation.
3. URL dedup based on raw strings without normalization/canonicalization.
4. Infinite retries on transient failures, amplifying load on failing hosts.
5. No content fingerprinting, storing near-duplicate pages repeatedly.
6. Tight coupling of fetch and parse paths, reducing fault isolation.
7. No defense against crawler traps and redirect loops.
8. Treating DNS resolution as free.
9. Storing HTML blobs in the metadata database.
10. Letting the frontier grow without caps or prioritization.

### 1. Ignoring `robots.txt` and per-host politeness constraints
- **Signal:** Target servers return 429s, ban the crawler's IPs, or send abuse complaints.
- **Fix:** Cache robots.txt in Redis (24h TTL), fail closed per host on a missing/stale rule, and enforce token-bucket budgets (`host_budget`) at the frontier - politeness is a correctness requirement, not a nicety.

### 2. Single global queue without host sharding, causing hot-domain starvation
- **Signal:** A burst of links from one massive domain occupies every worker; small hosts never get fetched.
- **Fix:** Mercator back queues - one per host - coordinated by a min-heap on earliest allowed fetch time, so a domain surge cannot starve the global crawl.

### 3. URL dedup based on raw strings without normalization
- **Signal:** The same page is fetched under `?utm_source=...`, trailing-slash, and case variants; the corpus inflates and stats lie.
- **Fix:** Normalize (canonicalize scheme/host case, strip tracking params, resolve relative links) before hashing; the normalized `url_hash` is the single dedup and idempotency key.

### 4. Infinite retries on transient failures, amplifying load on failing hosts
- **Signal:** A down host accumulates retry traffic exactly when it can least afford it; error budgets burn on dead URLs.
- **Fix:** Exponential backoff with retry reason codes; after a bounded attempt count (e.g., 3-5), mark the URL permanently failed. On a 429 spike, lower the host's refill rate instead of retrying harder.

### 5. No content fingerprinting, storing near-duplicate pages repeatedly
- **Signal:** Mirrors and syndicated articles are stored thousands of times; storage and downstream processing balloon.
- **Fix:** SimHash 64-bit fingerprints with Hamming-distance thresholds for near-duplicates; exact hashes alone fail on pages with dynamic timestamps.

### 6. Tight coupling of fetch and parse paths, reducing fault isolation
- **Signal:** A parser backlog stalls fetchers, or a fetch spike overwhelms parsers; both lose data.
- **Fix:** Store the raw content pointer first, then parse asynchronously via a queue; throttle new fetches for affected scopes while parsers catch up - no crawl metadata is lost.

### 7. No defense against crawler traps and redirect loops
- **Signal:** Workers loop infinitely on calendar or session-id URLs; one malicious site consumes the cluster.
- **Fix:** Per-job depth caps, cycle detection, and per-domain crawl budgets that pause the host queue when exhausted - the trap's blast radius is bounded to one host's budget.

### 8. Treating DNS resolution as free
- **Signal:** Fetchers spend more time blocked on lookups than fetching; throughput collapses well below the politeness caps.
- **Fix:** A dedicated asynchronous DNS caching cluster (c-ares/Unbound) with aggressive in-memory caching; the DESIGN sizes ~50ms per uncached lookup.

### 9. Storing HTML blobs in the metadata database
- **Signal:** At 10 TB/day of raw HTML, the metadata store degrades and costs explode.
- **Fix:** The forced split from the DESIGN's estimation: NoSQL for `frontier_item` / `visited_url` / `host_budget`, S3 for content, linked by `s3_pointer`.

### 10. Letting the frontier grow without caps or prioritization
- **Signal:** With ~10-20 links extracted per page, discovery outpaces fetching; the queue becomes the system.
- **Fix:** Priority front queues with biased selection, early filtering of low-value domains and deep dynamic paths, and hard caps on back-queue sizes.

## How to avoid them
- Use a host-aware frontier scheduler and enforce token-bucket limits per host.
- Normalize URLs before dedup and maintain fingerprint indices.
- Track retry reason codes to separate transient from terminal failures.

## Beginner vs Staff

### Beginner
- Discovers politeness, traps, and near-duplicates in production.
### Staff
- Names all three in the first pass and designs the frontier, budgets, and fingerprinting that make them routine.
