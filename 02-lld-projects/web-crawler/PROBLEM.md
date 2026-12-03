# Web Crawler

## Problem Statement
Design interview-focused low-level components for a web crawler with progressive implementations (`v1-basic`, `v2-extended`, `v3-optimized`) in Java and Python.

## Requirements and constraints

### Functional requirements
1. Manage crawl frontier from seed URLs with deterministic dequeue order.
2. Normalize and deduplicate URLs before scheduling fetches.
3. Persist fetch result metadata (`status`, `content_hash`, `fetched_at`).
4. Support host-level politeness policy and retry budget per URL.

### Non-functional requirements
- No live network dependency in tests; use fetcher abstraction.
- Deterministic crawl outcomes under fixed seed set.
- Thread-safe frontier processing in `v3`.
- Standard-library-only implementation.

### Users and scope
- Audience: an interviewer evaluating machine-coding primitives, not a production crawl fleet.
- Users: a single operator seeding the crawler; downstream consumers read fetch metadata (`status`, `content_hash`, `fetched_at`).
- Both Java and Python implement the same components; Python v2/v3 reuse v1's `CrawlRequest`, `CrawlResult`, `UrlFetcher` and `HtmlParser` modules via a path insert.

### Example scenarios
1. **Cycle in the graph**: start links to cycle1, cycle1 links back to start. Each normalized URL is visited exactly once because the visited set (v1/v2) or fingerprint store (v3) rejects the second scheduling; the crawl terminates instead of looping.
2. **Malformed link**: a page contains `bad://url`. In v1 and v2 the HTTP-prefix guard drops it before any fetch is attempted, so malformed input costs no fetch budget. v3 has no such guard: the URL is enqueued, fetched, fails, and the error is swallowed while the request is still listed as completed.
3. **Depth bound**: with `maxDepth = 1`, a seed (depth 0) is fetched and its links (depth 1) are fetched, but depth-1 pages enqueue nothing - children are added only when the parent's depth is below the bound. With a 100 ms politeness delay (Python's default; Java takes the delay as a constructor argument), three pages on one host take about 200 ms of enforced waiting, serialized: the first fetch to a host is unthrottled in both languages, so only the second and third fetches sleep.

### Constraints
- Standard library only in both languages; Java is 11+ and Python is 3.8+.
- Deterministic outcomes under a fixed seed set: the same offline graph always yields the same completed set.
- Frontier size is capped (10,000 entries in v1/v2); per-host politeness before fetches exists from v2 onward, since v1 has no politeness policy in either language.
- Depth and host budgets are inputs, not afterthoughts.

### Out of scope
- Real outbound HTTP, JavaScript rendering, and robots.txt fetching (rules are injected).
- Distributed deployment: queues, dedup and checkpoints are in-memory.
- Persistent storage: `CheckpointManager` state lives in memory and dies with the process.

## Version roadmap
- **v1-basic:** single-thread frontier + visited set.
- **v2-extended:** pluggable URL normalizer, retry policy, and host limiter.
- **v3-optimized:** concurrent fetch pipeline, partitioned frontier, recovery hooks.

## Related content
- [HLD Web Crawler](../../04-hld-projects/web-crawler/)
- [Rate Limiting Concept](../../03-hld-concepts/rate-limiting/THEORY.md)
