# Price Tracking Service - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong); weight, sum, and map to the bands. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements | 10% | Critical correctness and scope boundaries are explicit |
| Estimation | 10% | Numbers influence architecture choices |
| API Design | 15% | Contracts include pagination/idempotency/error semantics |
| Data Model | 15% | Entities and access patterns are coherent |
| Architecture | 20% | Read/write/async paths are clear |
| Deep Dives | 20% | Addresses bottlenecks and failure modes precisely |
| Trade-offs | 10% | Choices tied to measurable goals |

## What Weak vs Strong Looks Like

1. **Requirements (10%)**
   - Weak: "check prices, email users when they drop."
   - Strong: separates the four workloads (crawl control, ingestion, alert evaluation, read serving) with distinct SLAs - p95 < 300ms reads, p95 < 15-minute alert delay, top 5% watched offers refreshed every 15 minutes - and near-zero duplicate alerts.

2. **Estimation (10%)**
   - Weak: one QPS guess.
   - Strong: derives the spike asymmetry - 10K/s average vs 100K/s peak price events during sale windows, ~690 GB/day raw - and concludes ingestion must be decoupled from reads and notifications before it concludes anything else.

3. **API Design (15%)**
   - Weak: CRUD endpoints with no retry story.
   - Strong: idempotency keys on track/alert creation, the internal crawl-observation contract with `content_hash` and `crawl_run_id`, and an error table that encodes policy (`crawl_observation_stale` dropped, `merchant_rate_limited` rescheduled, `duplicate_idempotency_key` replayed).

4. **Data Model (15%)**
   - Weak: a `products` table with a `price` column.
   - Strong: `offer` distinct from `product` (many merchants per product), append-only `price_event` partitioned by day and offer hash with the dedupe key, `price_rollup` OHLC buckets, `alert` indexed `(product_id, state)` for evaluation, and `alert_delivery` with the unique delivery dedupe key.

5. **Architecture (20%)**
   - Weak: one pipeline box doing everything.
   - Strong: four decoupled paths - scheduler leasing work under merchant token buckets, ingestion validating/deduping/appending events, projector updating current-offer cache idempotently, evaluator matching alerts and emitting deduped deliveries - with the read path served from cache and rollups, degrading to current-price-plus-partial-chart when history is down.

6. **Deep Dives (20%)**
   - Weak: "crawl more carefully" and "retry alerts."
   - Strong: crawl scheduling (per-merchant priority queues + global fair scheduler), product matching (deterministic key precedence, conservative merge with rollback log), history compression (raw hot, OHLC rollups, no-op suppression), alert fanout recovery (replay from committed offsets regenerates identical delivery keys).

7. **Trade-offs (10%)**
   - Weak: tool comparisons with no criteria.
   - Strong: adaptive vs fixed crawl tied to cost and merchant fairness, append-only vs overwrite tied to recovery, async deduped delivery vs synchronous tied to spike isolation, conservative merge tied to user-visible correctness.

## Common Red Flags

- A mutable `current_price` as the only price record.
- Alert emails sent inside the ingestion request.
- One global crawl rate for all merchants, ignoring robots and error budgets.
- Fuzzy auto-merge of products with no rollback.
- Raw events kept forever at full resolution.

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [System Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on requirements and API, loses the spike math and the alert-dedupe story.
### Staff
- Scores throughout and volunteers the four-way workload split, the dedupe-key replay argument, and merchant fairness without prompting.
