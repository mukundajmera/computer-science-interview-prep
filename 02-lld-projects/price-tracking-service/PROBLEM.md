
# Price Tracking Service LLD

## Problem Statement

Product price event processing, history retrieval, and alert threshold dispatch.

---

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

## Core Types

- `PriceCollector`
- `PriceHistoryStore`
- `SubscriptionService`
- `PriceAlertDispatcher`

### Users, scope, and constraints

The users are subscriber-facing services: a collector polls merchants for price ticks, subscribers register thresholds per product, and a dispatcher notifies them. The shipped code is in-memory in both languages, with injected clocks and fake transports for determinism. Prices are integer cents (`priceCents` / `price_cents`) in v2/v3 of both languages; Java v1 uses a `double` price and keys history by "retailer", while Python v1 keys by "merchant" and uses integer cents. Out of scope in code: real merchant HTTP calls, durable storage, and multi-process distribution.

### Non-functional targets

Reads stay cheap as history grows: v3 targets O(1) current price, moving average, and all-time low per product/merchant from a 1000-tick ring buffer, while v2 bounds storage with a configurable retention window. Writes must be safe under concurrent collectors - Java v3 guards each ring buffer with a `ReentrantLock`, and Python v3 mirrors that with an `RLock` in its ring buffer, while the Python service classes and Python v1 keep plain dicts. Every timer depends on an injected clock so tests never sleep.

### Concrete example scenarios

1. **One alert per crossing (Java v2, Python v2/v3).** A subscription sets `thresholdPrice` 5000 cents for product P at merchant M. Ticks arrive at 6000, then 4900: the condition becomes true and one alert dispatches. A further tick at 4800 keeps the condition true, so no second alert. When the price returns to 5500 the alert state resets, and a later drop to 4500 alerts again (assuming the injected clock has moved past the dispatcher's rate-limit window; inside the window `dispatch` returns false while the alert state is still set, so that crossing is not retried).
2. **Out-of-order tick dropped (Java v2, Python v2/v3).** After a tick with timestamp 1000 is recorded for (P, M), a tick with timestamp 900 arrives; `onPriceUpdate` compares it with the maximum stored timestamp and returns without recording or evaluating alerts.
3. **Exact duplicate suppressed (v3).** Two identical ticks in a row (same timestamp and price): the second returns false from `add` in both languages and never enters the statistics window. Java v3 goes further, keying each tick on `timestamp:priceCents` with a bloom pre-check plus an exact scan, so even a non-adjacent duplicate is rejected; Python v3 dedups only against the immediately previous tick. In both languages, the same price at a later timestamp is accepted as a real new tick.

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
