# Price Tracking Service — HLD

## The problem in one minute

Design a product price tracking platform that separates user-facing product reads, crawl scheduling, price ingestion, and alert delivery so merchant crawl bursts never degrade shopper reads. At scale, the system tracks 100M products, 700M merchant offers, 20M MAU, and 500M active alerts. Peak traffic reaches 30K QPS for product price reads, 5K QPS for alert writes, and 80K/s for crawl fetches, with accepted price events averaging 10K/s and spiking to 100K/s during sale windows. Checkout, merchant onboarding, and full anti-bot policy design are out of scope unless requested.

## Requirements to confirm

- **Product and history reads:** Look up current offers (`GET /products/{id}/price`), freshness, and historical price charts (`GET /products/{id}/price-history`) from rollups plus recent raw events.
- **Idempotent alerts:** Support `POST /alerts` for threshold, drop-percent, and availability alerts, ensuring effectively zero duplicate deliveries per `(user_id, alert_id, price_event_id)`.
- **Crawl controls:** Schedule crawls by merchant budget, `robots_policy`, and freshness targets (top 5% watched offers every 15 minutes; long tail within 24 hours), with per-merchant pause support.
- **Latency and availability:** Keep product read latency under 300 ms p95 (800 ms p99) and alert delay under 1 hour (p95 under 15 minutes). Target 99.9% user API availability; the crawl pipeline can run at 99.5% because stale prices are preferable to broken reads.

## Core design

The Product/Alert API serves reads from a Redis-like cache and relational metadata (`product`, `offer`, `alert_rule`, `alert_delivery`). Separately, the Scheduler emits `crawl_job` tasks governed by `merchant_budget` token rates and freshness priorities. Collectors normalize observed prices and submit them with producer identity to the internal Price Ingestion API. Ingestion appends immutable `price_event` (`PriceObserved`) rows to a time-series or wide-column store, updates the current-offer projection and cache idempotently, and writes `price_rollup` buckets for fast chart queries. When price or availability materially changes, ingestion emits `OfferChanged` and `AlertMatched` events onto Kafka/PubSub so the alert evaluator can enqueue deduplicated `alert_delivery` jobs.

## Key trade-offs

- **Append-only price events plus derived projections vs. overwriting the latest price in place:** Append-only events add write amplification (~690 GB/day raw at 100K events/s), but they provide auditability, accurate historical charts, and safe rebuildability of current offers and rollups.
- **Asynchronous alert evaluation vs. inline evaluation on ingest:** Evaluating alerts asynchronously off `OfferChanged` events protects ingestion throughput during sale spikes, at the cost of seconds-to-minutes alert delay instead of synchronous notification.
- **Pre-aggregated `price_rollup` tables vs. scanning raw `price_event` rows:** Rollups keep 180-day chart queries under 300 ms p95, trading background compaction work for predictable read latency.

## Failure modes and follow-ups

- **Bad merchant crawl or parser rollout:** A broken parser can poison prices or trigger alert spam. Shadow-ingest one merchant first, compare against samples, and pause affected merchants via `merchant_budget.paused_until` while existing prices remain readable.
- **Late or duplicate observations:** Retries or out-of-order crawls can corrupt charts. Deduplicate event writes by `(offer_id, observed_at, event_hash)`, drop stale observations older than the current offer version, and rebuild rollups by `(offer_id, bucket)`.
- **Alert delivery storms:** Price oscillations around a threshold can spam users. Deduplicate `alert_delivery` by `(user_id, alert_id, price_event_id, channel)`, enforce quiet hours, and persist delivery state.

## Go deeper

To view the complete coach answer, see the [Strong Answer](../04-hld-projects/price-tracking-service/STRONG-ANSWER.md).
