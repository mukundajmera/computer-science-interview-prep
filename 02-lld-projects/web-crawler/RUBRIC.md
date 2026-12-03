# Web Crawler - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies seed handling, depth/frontier bounds, metadata persistence, retries, and host politeness |
| Frontier design | 25% | Separates deterministic queue behavior, visited tracking, URL canonicalization, and partitioning |
| Correctness and deduplication | 25% | Normalizes URLs before scheduling and records fetch metadata/content hashes consistently |
| Concurrency and politeness | 20% | Keeps fetch, parse, retry, and host-budget decisions safe under concurrent frontier processing |
| Extensibility and communication | 15% | Explains v1 to v3 evolution through pluggable policies, recovery hooks, and no-live-network tests |

### What weak, solid and strong look like per criterion
- **Requirements clarity.** Weak: "fetch pages and follow links". Solid: asks about seed handling, depth and frontier bounds, retries, politeness and metadata. Strong: also pins determinism (same seeds, same outcome) and the no-live-network constraint.
- **Frontier design.** Weak: one raw list of strings. Solid: FIFO queue plus a visited set with normalization (trim, lowercase, strip trailing slash) and guards - HTTP prefix, dedupe, the 10,000-entry cap, as v1 implements in both languages. Strong: explains v3's per-host `ShardQueue` with synchronized/locked enqueue and dequeue by host.
- **Correctness and deduplication.** Weak: compares raw URL strings. Solid: canonicalizes before scheduling and records `status`, `content_hash` (SHA-256 in v1) and `fetched_at` per fetch. Strong: describes v3's `FingerprintStore` - short-hash bucket plus exact set so a bucket collision cannot silently drop a page.
- **Concurrency and politeness.** Weak: "add threads". Solid: names v2's `ConcurrentCrawler` with per-host `HostRateLimiter` acquire/release and `PolitenessPolicy.waitForHost`. Strong: scopes claims per version - v3 adds backpressure (`BackpressureController`), cancellation via a running flag, and swallows fetch errors while still listing the URL as completed.
- **Extensibility and communication.** Weak: a monolith that fetches, parses and queues in one method. Solid: separate fetcher, parser, canonicalizer, robots, politeness and dedup contracts, with tests injecting an offline graph. Strong: also covers checkpoint/recovery hooks and is honest that the listed retry budget is not implemented in any version.

## Performance bands
- `1/5`: raw URL queue with direct network calls and no dedup or politeness boundary.
- `3/5`: working crawler with basic visited set and retries but weak frontier recovery or host controls.
- `5/5`: deterministic frontier design with canonicalization, metadata capture, bounded retries, and concurrent-safe host policy.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Rate Limiter rubric](../rate-limiter/RUBRIC.md)
