# Web Crawler - Follow-Up Questions

## Follow-up questions
1. How would you add focused crawl scoring for topical relevance without breaking deterministic tests?
2. What is your strategy for JavaScript-rendered pages when the current tests avoid live network dependencies?
3. How do you make crawl state resumable after restart?
4. Which boundaries should become remote services at 10x scale?
5. How would you add robots-policy caching with expiry?

### Strong-answer outlines
1. **Focused crawl scoring**: add scoring at enqueue time (a priority field beside the depth in the shard queues), computed from the link and its source page. Deterministic tests survive because scoring never touches the network - the injected offline fetcher stays the only source of pages. Trade-off: a priority frontier breaks strict FIFO determinism, so tests must pin the scoring function.
2. **JavaScript-rendered pages**: the fetcher abstraction is the seam. `UrlFetcher` reads an injected offline graph today; a renderer-backed fetcher (headless browser) implements the same `fetch` contract, and tests keep injecting pre-rendered HTML. Trade-off: rendering fidelity versus hermetic, fast tests.
3. **Resumable crawl state**: v3's `CheckpointManager` saves and loads queue state in both languages, but a restart-safe crawler must persist three things: the frontier (with per-URL depth), the visited/dedup set (`FingerprintStore`), and the fetch metadata. Trade-off: checkpoint frequency versus lost work on crash.
4. **Boundaries to remote services at 10x**: the frontier (`ShardQueue` -> distributed queue), deduplication (`FingerprintStore` -> shared store), and the fetch fleet - already stateless behind the fetcher interface. Trade-off: every new network hop adds latency and a failure mode the offline tests never see.
5. **Robots-policy caching with expiry**: `RobotsPolicy` today is a manual `addRule(host, path)` table. A cache keyed by host with a fetch timestamp and TTL refreshes rules on expiry; a hard failure refetches instead of assuming allowed. Trade-off: stale rules during the TTL versus a robots fetch before every crawl request.

Each outline names the seam to change and the trade-off to say out loud; both matter more than the pattern name.

## Variants and extensions
1. Priority frontier based on freshness, depth, or page score.
2. Per-host and global crawl budgets with backpressure.
3. Content fingerprinting for near-duplicate pages.
4. Recrawl scheduler with checkpointed frontier snapshots.

## Interviewer probes to prepare
- "When is a URL considered visited?"
- "Where do host politeness and retry budgets live?"
- "What state must survive a crawler restart?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
