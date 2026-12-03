# Price Tracking Service - Common Pitfalls

## Common pitfalls
1. Storing only the latest price and losing the history retrieval requirement.
2. Dispatching alerts before the accepted price mutation is recorded.
3. Treating duplicate price events as new changes when v3 requires idempotency.
4. Mixing subscription ownership, threshold evaluation, and notification delivery into one class.
5. Leaving history reads unbounded or dependent on full scans for every query.

6. **Alerting on every poll while the price stays low.** What goes wrong: the user gets one notification per tick instead of one per crossing. Java v2's `SubscriptionService` and Python v2/v3's `PriceService` keep an `alertState` map keyed by subscription and merchant: dispatch only when the condition turns true, and reset the flag when it turns false. (Java v3 ships no alert code at all - only the ring-buffer store.) Notice it by walking three consecutive below-threshold ticks.
7. **Marking an alert sent without checking delivery.** In Java v2's `checkAlerts` and Python v2/v3's `_check_alerts`, the code calls `dispatcher.dispatch` and then sets the alert state true regardless of the returned boolean; the rate-limited dispatcher returns false inside its window (Python default 60 seconds), and that alert is never retried. Fix: set the state only on a true result, or queue a retry.
8. **Treating a bloom-filter hit as proof of a duplicate.** Java v3's ring buffer uses the bloom filter only as a fast pre-check: a hit triggers an exact scan of the window for the same `timestamp:priceCents`, and only an exact match is dropped, so no legitimate tick is lost to a false positive. Fix: keep the confirm step; never drop on the filter alone.
9. **Leaving history unbounded.** What goes wrong: memory grows with every tick forever. v2's store purges records older than the injected retention window on every add (both languages), and v3 caps statistics at a 1000-tick ring per product/merchant. Notice it by asking what happens at tick one million.
10. **Mixing price representations.** Java v1 stores a `double` price; every other version in both languages stores integer cents (`priceCents` / `price_cents`). A design that silently mixes the two invites rounding bugs. Fix: pick integer cents, as v2/v3 do, and say which version you are describing.

## Why these fail interviews
- They break the stated event processing, history, and alert responsibilities.
- They make retries capable of duplicate notifications.
- They hide the storage and query tradeoffs behind one procedural collector.

## Mitigations
- Define the price event identity, product key, timestamp, and value before choosing storage.
- Persist the accepted mutation, then evaluate subscriptions and dispatch alerts.
- Keep collector, history store, subscription service, and dispatcher roles separate.
- Bound history queries by product and window so complexity can be explained.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
