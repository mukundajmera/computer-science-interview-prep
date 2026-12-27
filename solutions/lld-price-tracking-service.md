# Price Tracking Service — LLD

## The problem in one minute
Design an in-memory price tracking service that ingests merchant price ticks (stored as integer `priceCents` in `v2`/`v3`), maintains bounded price history, and dispatches alerts when a product's price crosses a subscriber's threshold. In `v3`, each product-merchant pair uses a 1000-tick ring buffer to serve O(1) current price, moving average, and all-time low queries. Real merchant HTTP calls, durable storage, and multi-process distribution are out of scope; tests use injected clocks and fake transports.

## Requirements to confirm
- **Functional:** Record price ticks from `PriceCollector`, query latest price and interval min/max or history from `PriceHistoryStore`, manage user thresholds in `SubscriptionService`, and notify subscribers via `PriceAlertDispatcher`.
- **Non-functional:** O(1) read queries in `v3` over the 1000-tick window, thread-safe concurrent writes (`ReentrantLock` in Java `v3`, `RLock` in Python `v3`), deterministic testing with an injected clock, and idempotent alert/tick handling.

## Core design
The architecture separates ingestion, storage, subscription management, and dispatch. A Singleton `PriceCollector` coordinates polling and feeds `PriceHistoryStore`, which tracks live prices in a `ConcurrentHashMap` and historical ticks in a time-series `Deque` or 1000-tick ring buffer (with a Segment Tree for interval min/max queries and `CopyOnWriteArrayList` for read-heavy logs). `SubscriptionService` stores `AlertRule`s linking a `User` threshold to a `Product`. Using the Observer pattern, price updates notify `PriceAlertDispatcher`, which fires an alert only on threshold crossings (for example, dropping from 6000 to 4900 cents against a 5000-cent rule) and resets only when the price rises back above the threshold (such as 5500 cents).

## Key trade-offs
- **Bounded ring buffer / downsampling vs. full tick retention:** Keeping a 1000-tick ring buffer in `v3` (or rolling up minute-by-minute data into daily averages after one week) bounds memory for millions of items, trading fine-grained historical precision for O(1) reads and predictable space.
- **`CopyOnWriteArrayList` vs. read-write locks for history logs:** Gives lock-free reads when user queries vastly outnumber price updates, at the cost of array copies on each write.
- **In-memory DLQ vs. synchronous alert delivery:** Queueing failed notifications into a Dead Letter Queue decouples ingestion from downstream notification outages, though alerts arrive delayed.

## Failure modes and follow-ups
- **Out-of-order or duplicate ticks:** `onPriceUpdate` drops ticks older than the maximum stored timestamp (e.g., timestamp 900 after 1000), and `v3` suppresses exact duplicates (`timestamp:priceCents` via bloom pre-check + exact scan in Java `v3`, or adjacent tick check in Python `v3`).
- **Alert storms on repeated drops:** Threshold state fires once per crossing (4900 alerts, 4800 does not), and the dispatcher's rate-limit window suppresses rapid re-alerts.
- **Scraper or notification failure:** Failed scrapes retain the last known price flagged as stale, while failed downstream notifications are routed to a DLQ.

## Go deeper
[Strong Answer](../02-lld-projects/price-tracking-service/STRONG-ANSWER.md)
