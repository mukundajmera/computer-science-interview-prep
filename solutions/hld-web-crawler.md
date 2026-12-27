# Web Crawler — HLD

## The problem in one minute

Design a distributed web crawler that starts from seed URLs, treats `robots.txt` and per-host politeness as strict correctness constraints, extracts outbound links, and stores fetched content and metadata for downstream systems. Search ranking and index serving are out of scope. At scale, the crawler tracks 2B URLs with a 5% daily recrawl (100M successful fetches/day, ~120M attempts/day), averaging ~1,157 successful fetches/s and bursting to 50K fetches/s peak, generating ~10 TB/day of raw HTML at ~100 KB per page.

## Requirements to confirm

- **Job control and scope:** Support create, pause, resume, status, and per-host error APIs with configurable seed URLs, domain/path scope, crawl depth, and recrawl freshness targets.
- **Politeness and compliance:** Strictly enforce `robots.txt` rules and per-host rate limits so no domain exceeds its configured requests/s.
- **Deduplication:** Normalize and deduplicate URLs before fetching, and detect near-duplicate content to avoid storing or recrawling redundant pages.
- **Scale and durability:** Target 99.9% availability for scheduling and metadata APIs, p99 < 50 ms internal queue reads, p99 < 100 ms frontier insertions, and fairness so large domains never starve smaller hosts.

## Core design

The Crawl API writes `crawl_job` configurations into the metadata database. The Frontier Manager schedules `frontier_item` records partitioned by due time (`next_fetch_at`) and host hash so one domain cannot monopolize workers. Before any fetch, a Host Rate Limiter checks cached `robots.txt` policies and grants `host_budget` token-bucket tokens. Fetcher workers download pages, write raw HTML payloads to object storage, and record content object pointers and `visited_url` timestamps in the metadata store. Parsers extract outbound links, compute URL hashes and content fingerprints for deduplication, and feed new or due URLs back into the frontier, routing JavaScript-heavy pages to a separate render queue only when flagged.

## Key trade-offs

- **Object storage for HTML vs. storing blobs in the metadata database:** Separating ~10 TB/day of raw HTML into object storage keeps the 2B-URL metadata and frontier stores fast and independently scalable, trading an extra pointer lookup on content reads.
- **Host-sharded frontier with token buckets vs. a single global priority queue:** Sharding by host hash and gating with per-host token buckets prevents retry storms and domain starvation, at the cost of more complex queue scheduling.
- **Separate render queue for flagged pages vs. headless browser rendering for all pages:** Rendering only flagged JS-heavy pages avoids massive CPU and memory cost on static HTML, though unflagged dynamic pages may be under-extracted.

## Failure modes and follow-ups

- **Fetcher crashes and `robots.txt` unavailability:** Use time-bounded leases on `frontier_item` rows so crashed workers automatically release work on lease expiry, and fail closed when `robots.txt` cannot be fetched so politeness is never violated.
- **Crawler traps and infinite URL spaces:** Calendar or faceted pages can flood the frontier; enforce per-job max depth, URL normalization, path-scope rules, and content fingerprinting to drop junk early.
- **Host overload and retry storms:** Classify transient timeouts and 5xx responses separately from 4xx errors, apply per-host backoff inside `host_budget`, and throttle failing domains without stalling healthy hosts.

## Go deeper

To view the complete coach answer, see the [Strong Answer](../04-hld-projects/web-crawler/STRONG-ANSWER.md).
