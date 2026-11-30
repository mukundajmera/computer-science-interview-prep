# Real-Time Metrics Platform — Comparison

## Platform tiers

| Dimension | Metrics Monitoring | Real-Time Metrics Platform |
|---|---|---|
| Typical scale | Moderate-to-high | Very high ingest and bursty loads |
| Stream complexity | Optional/minimal | Core design component |
| Replay strategy | Basic retry | Dedicated replay/backfill controls |
| Cardinality policy | Basic guardrails | Strict tenant budgets + enforcement |
| Interview focus | Breadth | Depth and failure semantics |

## Design options the DESIGN weighs

| Decision | This platform | Simpler neighbor | What separates them |
|:---------|:--------------|:-----------------|:--------------------|
| Ack point | Durable queue append (p99 < 2s), materialize async | Synchronous write to the store | Queue-ack survives TSDB outages via replay; sync-write couples ingest availability to the store |
| Time semantics | Event-time windows + watermarks + bounded lateness | Arrival-time buckets | Event-time is correct under out-of-order delivery; arrival-time silently miscounts late points |
| Alert corrections | `corrected` transitions deduped by `(rule_id, window_start, severity)` | Fire once, never revisit | Late data can reverse a breach; users need exactly one notification per real state |
| Tenant isolation | Quotas, cardinality budgets, label allow/deny, burst controls | Shared nothing enforced globally | One tenant's 10x cardinality explosion cannot take down the TSDB for everyone |
| Degraded reads | `partial=true` with stale cached data | Hard failure on shard loss | Dashboards degrade visibly instead of erroring during partial outages |

## Related systems
- [Metrics Monitoring](../metrics-monitoring/)
- [Ad Click Aggregator](../ad-click-aggregator/)

## YouTube Top-K Comparison Notes
- The YouTube Top-K variant prioritizes ranked window queries over arbitrary ad hoc metric exploration.
- It tolerates some bounded approximation in exchange for faster heavy-hitter detection and lower memory pressure.
- Replay correctness is evaluated by rank stability and window finalization behavior, not only aggregate accuracy.

## Approximation budget

| Surface | Approximation allowed? | Reason |
|:--------|:-----------------------|:-------|
| Long-range historical charts | Yes - 5m/1h rollups after 30d | Human eyes cannot read raw resolution at 13-month ranges |
| Heavy-hitter / Top-K views | Yes - bounded-error sketches | Rank stability matters more than exact counts at the tail |
| Billing-adjacent or SLO-critical aggregates | No - exact replay required | These feed money and contractual commitments |
| Alert windows | No - event-time exactness with corrected transitions | A missed or doubled page has a human cost |

## What makes this harder than plain monitoring

Three requirements collide: 3M points/sec peak ingest, p95 < 300ms dashboards, and alerts that must stay correct under replay and late data. You can have any two cheaply; the third is where the design work lives. The resolution is the ack-at-queue choice (durability without coupling), event-time semantics (correctness under disorder), and tiered rollups (query latency without unbounded cost) - each one explicitly trading a small, visible weakness for a large, hidden one avoided.

## Reuse boundary

Reuse from neighbors: Kafka partitioning and DLQ patterns from ad-click aggregation, cache-first dashboard reads from baseline monitoring, per-tenant quota plumbing from any multi-tenant API platform. Do NOT reuse: arrival-time windowing (breaks event-time correctness) or fire-and-forget notification fanout (alerts need deduped corrected transitions).

## Beginner vs Staff

### Beginner
- Compares TSDB products.
### Staff
- Compares semantics: where acknowledgement happens, whose clock windows use, and what a corrected alert means to a user.
- Names the three-way collision (ingest peak, dashboard latency, alert correctness) and shows which trade-off resolves each pair.
