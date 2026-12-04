# Price Tracking Service - Follow-Up Questions

## Follow-up questions
1. How would you deduplicate repeated price events without suppressing legitimate changes?
2. What should happen if alert dispatch fails after the price history was recorded?
3. How would you query the latest price and a bounded history window efficiently?
4. How would threshold subscriptions handle price drops, price rises, and unchanged values?
5. What changes when collectors write to a distributed repository by region?

### Strong-answer outlines

**1. Deduplicating without suppressing real changes.** Outline: Java v3's ring buffer keys each tick on `timestamp:priceCents`; a 1024-bit bloom filter with three MD5-derived hashes short-circuits the common miss, and an exact scan of the window confirms before dropping. Python v3's ring buffer dedups only against the immediately previous tick, so a non-adjacent exact duplicate is accepted there and rejected in Java. Trade-off: a re-tick of the same price at the same timestamp is indistinguishable from a duplicate and gets dropped.

**2. Dispatch failure after the history write.** Outline: record the outcome and retry with an idempotent notification key, or move dispatch behind an outbox. Trade-off: at-least-once delivery can double-notify; exactly-once state can lose alerts. Note that today, in Java v2 and Python v2/v3 (Java v3 has no alert code), `checkAlerts`/`_check_alerts` marks the alert state true right after calling `dispatch` without reading its boolean result, so a rate-limited dispatch is never retried.

**3. Latest price and bounded history queries.** Outline: v3's ring buffer (window 1000 per product/merchant, both languages) gives O(1) current price, moving average from a running sum, and all-time low; the store additionally purges by injected retention seconds on each add. Trade-off: windowed statistics are cheap but the moving average covers only the retained window, not all history.

**4. Drops, rises, and unchanged values.** Outline: Java v2 and Python v2/v3 support a fixed threshold (price below `thresholdPrice`) and a percentage drop measured against the latest record at least 24 hours old. For a fixed threshold, an unchanged price below it keeps the condition true, so the alert state stays set and no repeat notification fires; for the percentage-drop type, an unchanged price keeps the condition false and the state resets, arming the next crossing. Trade-off: a price-rise condition is a new subscription type, not a parameter of the existing checks.

**5. Distributed collectors by region.** Outline: product/merchant keys partition cleanly, so each region can own its shard. Trade-off: the out-of-order drop rule assumes one timeline per pair; with collectors in several regions, clock skew can make a legitimate newer price look old, so region-tagged or server-assigned timestamps become necessary.

## Variants and extensions
1. Percent-change and absolute-threshold subscriptions.
2. Multiple marketplaces or regions per product.
3. Alert delivery retries with idempotent notification keys.
4. Compacted history retention for old price events.

## Interviewer probes to prepare
- "What is the canonical record for a price event?"
- "When is an alert safe to dispatch?"
- "Where does v3 idempotency sit in the write path?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
