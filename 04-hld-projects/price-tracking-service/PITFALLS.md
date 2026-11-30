# Price Tracking Service - Common Pitfalls

Concrete failure modes for this domain, with the signal that exposes each one and the fix [DESIGN.md](./DESIGN.md) builds in. Scenario: 100M products, 700M offers, 10K/s average and 100K/s peak price events.

1. **Fixed-interval crawling of every offer.** Treating 700M offers identically exhausts the crawl budget and gets crawlers blocked.
   - *Signal:* freshness SLA misses on watched offers while long-tail offers are fetched on time; merchant 429/403 rates climb.
   - *Fix:* score offers by watchers, volatility, sale calendar, and SLA; per-merchant token buckets from robots policy and observed error rate; `paused_until` for emergencies.

2. **Overwriting the current price.** One mutable row per offer means a parser bug destroys history.
   - *Signal:* after a bad parser release, charts show garbage and there is nothing to rebuild from.
   - *Fix:* append-only `price_event` as source of truth; current offer is a projection rebuilt by idempotent upserts.

3. **Duplicate alerts for the same drop.** Retry at any stage and the user gets the email twice.
   - *Signal:* delivery success metrics fine, but users report repeated notifications for one price change.
   - *Fix:* unique `dedupe_key=(user_id, alert_id, price_event_id, channel)` enforced by the delivery worker before sending; replay regenerates the same keys.

4. **Stale observations moving the price backwards.** A delayed crawl result overwrites a newer price.
   - *Signal:* current price flaps between old and new values within minutes.
   - *Fix:* compare `observed_at` against the current offer version before projecting; drop stale observations unless explicitly in backfill mode.

5. **Aggressive product auto-merge.** Fuzzy title matching merges two different products.
   - *Signal:* one product page shows two brands' price histories interleaved; merchants and users dispute the chart.
   - *Fix:* deterministic key precedence (SKU/GTIN, then URL hash, then structured IDs, then normalized title/brand/model); below-threshold candidates go to review; every merge is a stored, reversible event.

6. **Synchronous alert sending on the ingest path.** A sale-window spike or a slow email provider stalls ingestion.
   - *Signal:* price-event acceptance lag grows exactly during 100K/s sale bursts; alert delay SLA misses follow.
   - *Fix:* async evaluator partitioned by `product_id`, buffered fanout, per user/channel rate limits to stop notification storms.

7. **Keeping all raw events online forever.** ~690 GB/day compounds into an unmanageable store.
   - *Signal:* history query latency degrades month over month; storage cost grows linearly forever.
   - *Fix:* 90 days of hot raw events, then hourly/daily OHLC rollups (min/max keep the sale lows) for 3 years; rebuild rollups idempotently when late events arrive.

8. **Silent parser death per merchant.** One merchant's page redesign zeros its event flow and nobody notices.
   - *Signal:* sudden price-event drop for a single `merchant_id` while others are normal.
   - *Fix:* classify failures (DNS, timeout, parser mismatch, anti-bot, 5xx) separately, DLQ repeated parser failures with the raw artifact, and alert on per-merchant event-rate drops.

9. **No-op events stored at full rate.** Re-crawling an unchanged price appends an identical event every cycle.
   - *Signal:* event volume tracks crawl volume 1:1, but 90%+ of rows change nothing.
   - *Fix:* dedupe by `(offer_id, observed_at, event_hash)`, suppress no-ops, and keep crawl metadata counters so freshness monitoring still works.

10. **Notification outage handled by re-evaluating everything.** Recovery re-sends alerts for old events.
    - *Signal:* after a channel outage, users receive a flood of stale price alerts.
    - *Fix:* `alert_delivery` rows stay pending with channel-specific retry windows; the evaluator never re-emits an already-keyed delivery.

## Beginner vs Staff

### Beginner
- Designs for the average day; the sale-window spike and the parser incident arrive unplanned.
### Staff
- Treats duplication, staleness, and merchant fairness as first-class requirements with explicit mechanisms.
