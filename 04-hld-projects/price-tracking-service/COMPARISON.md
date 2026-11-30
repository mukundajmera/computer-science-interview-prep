# Price Tracking Service - Design Option Comparison

Compares the options [DESIGN.md](./DESIGN.md) already names for each contested decision, with the trade-off that settled it. Scenario: 100M products, 700M offers, 500M active alerts, ~690 GB/day of raw price events before compression.

## Crawl freshness model

| Option | How it works | Cost | Verdict |
|:-------|:-------------|:-----|:--------|
| Adaptive crawl by watcher and volatility | Each offer scored by watcher count, volatility, sale calendar, and freshness SLA; intervals shrink for hot offers, stretch for stable ones | Scheduler complexity; needs per-merchant token buckets | Chosen - meets "top 5% every 15 min, long tail within 24h" at feasible cost |
| Fixed interval for every offer | Every offer re-fetched on the same cadence | 700M offers at 15-minute cadence is ~800K fetches/s - 10x the 80K/s peak budget, and merchants block the traffic | Rejected - cost and merchant fairness both fail |

## Price source of truth

| Choice | Mechanism | Downside | Outcome |
|--------|-----------|----------|---------|
| Append-only events + current projection | `price_event` log is truth; current offer is an idempotent projection | Two things to keep consistent; replay tooling required | Chosen - auditability, chart rebuilds, parser-bug recovery |
| Overwrite current price only | One row per offer, updated in place | A bad parser permanently corrupts history; no chart, no audit, no rollback | Rejected - history is the product |

## Alert delivery

| Alternative | Approach | Weakness | Decision |
|:------------|:---------|:---------|:---------|
| Async fanout with dedupe keys | Evaluator matches alerts; workers enforce `dedupe_key=(user_id, alert_id, price_event_id, channel)` before sending | Delivery lag must stay under the 15-minute p95 | Chosen - duplicate alerts are effectively zero and ingestion never blocks on email |
| Synchronous notification on ingestion | Send in the ingest request | A sale-window spike (100K events/s) or a slow provider stalls ingestion; retries double-send | Rejected - couples the pipeline's two most spiky workloads |

## Product matching

| Candidate | Behavior | Liability | Result |
|:----------|:---------|:----------|:-------|
| Conservative merge with rollback log | Deterministic keys in order (merchant SKU/GTIN, URL hash, structured IDs, normalized title/brand/model); below threshold goes to review; merges stored as reversible events | Some legit matches wait for review | Chosen - wrong histories are far worse than slow merges |
| Aggressive automatic merge | Merge on fuzzy title similarity | Brand/model conflicts silently mix two products' price histories | Rejected - user-visible wrong data with no undo |

## History retention

| Path | Description | Drawback | Resolution |
|:-----|:------------|:---------|:-----------|
| Hot raw events + compressed rollups | Raw events 90 days hot; hourly/daily OHLC rollups (min/max preserve sale lows) for 3 years | Rollup rebuild logic for late events | Chosen - keeps chart fidelity at sustainable cost |
| All raw events online forever | Never downsample | ~690 GB/day compounds to hundreds of TB online | Rejected - cost grows without bound, query latency degrades |

## Beginner vs Staff

### Beginner
- Optimizes one row of this table and never notices the others interact.
### Staff
- Sees the chain: adaptive crawl bounds cost, append-only events make every downstream mistake recoverable, dedupe keys make retries safe.
