# Approach for Price Tracking Service

## Overview and Core Strategy
The Price Tracking Service evaluates product prices across multiple merchants, maintaining history and alerting users when prices cross configured thresholds. Our approach uses an in-memory execution model to evaluate these rules reliably and efficiently without relying on distributed systems overhead.

## Implementation Versions

### v1-basic: Fundamental Tracking
The `v1-basic` implementation introduces basic price observation and aggregation. It accepts incoming price ticks via a simple `recordPrice` interface and calculates summaries like minimum, maximum, and current price per product.

### v2-extended: Event-Driven Subscriptions and Contracts
The `v2-extended` version separates the concern of fetching prices from evaluating them.
- A `PriceCollector` runs on a poll interval, requesting prices from an injected `Transport`.
- A `SubscriptionService` (Java) or `PriceService` (Python) evaluates active `PriceAlertSubscription` records when new prices arrive.
- The `PriceHistoryStore` maintains history, automatically purging data older than the retention window based on an injected clock.

**Key Invariants:**
- Exact price-unit histories maintain configured retention and trigger one alert per threshold crossing, not every poll.
- Out-of-order timestamps (events older than the current max) are dropped to maintain timeline integrity.
- Repeated merchant events, out-of-order timestamps, missing product, failed polling, and unsubscribe are tested deterministically using an injected `Transport` and `Clock`. This allows full simulation without real network I/O or waiting for real time to pass.

### v3-optimized: Ring Buffer Store
The `v3-optimized` version builds upon `v2-extended` by introducing a custom `RingBuffer` implementation for the `PriceHistoryStore`. This optimization bounds memory usage strictly by count rather than just a time-based retention sweep, ensuring stable heap usage under high-throughput conditions.

## Key Design Decisions

| Decision | Rationale | Alternative Rejected |
|---|---|---|
| Injected `Transport` for fetching | Deterministic tests; no real network in unit tests | Direct HTTP calls inside the collector |
| Injected `Clock` for retention | Retention and crossing logic testable without sleeping | Wall-clock reads scattered through the store |
| One alert per crossing | Prevents alert storms while a price stays past a threshold | Alert on every poll |
| Drop out-of-order ticks | Keeps min/max history coherent without reordering cost | Buffer-and-reorder pipeline |
| Ring buffer in v3 | Count-bounded memory under high tick volume | Time-only retention sweep |

## Step-by-Step Plan

1. v1: accept ticks via `recordPrice`, keep per-product summaries (min, max, current).
2. v2: split collection from evaluation; add `PriceAlertSubscription` records, retention purge, and crossing detection.
3. v3: swap the history store to the custom `RingBuffer` without changing the evaluation contract.
4. Keep Java and Python behavior identical at every step; differences are naming only.

## Risks and Mitigations

- **Poll failures**: a merchant transport can fail; the collector treats failure as no tick, and tests simulate it deterministically via the injected transport.
- **Subscription churn mid-tick**: evaluate subscriptions against a stable snapshot so an unsubscribe during evaluation cannot corrupt the pass.
- **Threshold edge cases**: define crossing at the boundary exactly (crossing means moving from one side of the threshold to the other) and test both directions.
- **Unbounded history**: v2 purges by retention window; v3 bounds by count; choose per deployment memory budget.

## Test Strategy

- Crossing fires exactly once, including the price hovering around the threshold across polls.
- Out-of-order tick is dropped; max timestamp is unchanged.
- Failed poll leaves state untouched; next successful poll resumes normally.
- Unknown product tick is handled without corrupting known products.
- Unsubscribe stops future alerts; existing history is unaffected.
