# Web Crawler — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md). Chosen options reproduce the DESIGN's trade-off table.

## Crawl Ordering / Frontier Structure

| Option | Politeness enforcement | Priority handling | Verdict |
|:-------|:-----------------------|:------------------|:--------|
| Pure BFS / FIFO queue | Clumps same-domain fetches; violates politeness | None | Rejected: ignores relevance and rate limits |
| Standard priority queue (RabbitMQ) | Cannot enforce per-host limits across millions of hosts | Yes | Rejected for the frontier role |
| Mercator frontier (chosen) | Per-host back queues + min-heap timing | Front queues biased by priority | Chosen: priority and politeness in one structure; costs memory/CPU, managed by sharding |

## URL Deduplication

| Option | Cost per check | Accuracy | Verdict |
|:-------|:---------------|:---------|:--------|
| Direct DB query per URL | Network I/O millions of times/minute | Exact | Rejected: too slow at 1,389 attempts/s |
| Bloom filter + DB fallback (chosen) | RAM-only for negatives | Probabilistic (false positives possible) | Chosen: revisit if false-positive rate exceeds 5% |

## Content Deduplication

| Option | Handles dynamic pages (timestamps, ads) | Cost | Verdict |
|:-------|:----------------------------------------|:-----|:--------|
| Exact hash (MD5/SHA) | No - any byte change defeats it | Cheapest | Rejected alone |
| SimHash 64-bit fingerprint (chosen) | Yes - similar docs differ by <= 3 bits Hamming | Cheap, indexable | Chosen; MinHash + LSH as the clustering alternative |

## Storage Layout

| Option | Behavior at 1.2 PB/year compressed | Cost | Verdict |
|:-------|:-----------------------------------|:-----|:--------|
| Single relational DB | Degrades badly on 100 KB blobs | High | Rejected |
| NoSQL metadata + object-store content (chosen) | Each scales independently; expiry policies differ | Low per GB | Chosen: decoupling is standard, per the DESIGN |

## DNS Resolution

| Option | Behavior at ~1.4K+ lookups/s | Setup | Verdict |
|:-------|:-----------------------------|:------|:--------|
| Default OS resolver | Synchronous; blocks fetcher threads | Zero | Rejected: bottleneck at scale |
| Dedicated async cluster (c-ares/Unbound) (chosen) | Non-blocking, aggressive caching | Operational overhead | Chosen per Deep Dive C |

## Page Rendering

| Option | JS-heavy SPA coverage | Resource cost | Verdict |
|:-------|:----------------------|:--------------|:--------|
| Raw HTML parsing (chosen) | Misses client-rendered content | Baseline | Chosen for a broad crawl |
| Headless browser pool | Full | 10x+ memory/CPU per page | Deferred: route only flagged pages to a render queue when SPA coverage is required |

## Message Bus for Extracted Links

| Option | Throughput | Routing flexibility | Verdict |
|:-------|:-----------|:--------------------|:--------|
| RabbitMQ | Lower | Complex per-message routing | Rejected for this firehose |
| Kafka (chosen) | High for the link stream back to dedup | Stream-oriented | Chosen per the trade-off table |

## Migration and reuse
- Reuse queue + idempotency + DLQ patterns.
- Reuse alerting/monitoring controls for operations.
- Isolate control-plane and data-plane concerns early.

## Beginner vs Staff

### Beginner
- Compares by what the tools are called.
### Staff
- Compares by the invariant each option protects: per-host politeness, dedup recall, storage economics, or fetcher concurrency - and names the revisit trigger for each choice.
