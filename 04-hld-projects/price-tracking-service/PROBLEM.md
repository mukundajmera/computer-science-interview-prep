
# Price Tracking Service

## Problem Statement

Design a product price tracking platform that ingests observed prices, stores history, and triggers threshold alerts.

---

## Requirements and Constraints

### Functional Requirements

1. Store historical price points for tracked products
2. Subscribe for price-drop alerts
3. Serve low-latency price history

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Query latency | < 500 ms P95 |
| Alert delay | < 1 hour |
| Availability | 99.9% |
| Scale | Hundreds of millions of products |

### Out of Scope

- Full recommendation/ads internals.
- Back-office analytics tooling.
- Third-party billing and compliance details.

---

### Users and scope
- Shoppers subscribe to price-drop alerts on specific products and read price-history charts; collectors (crawlers/partner feeds) continuously post observed prices.
- The product boundary is tracking and alerting: ingestion, history storage, and threshold alerts. Recommendations and ads are out.

### Constraints
- History reads answer in < 500 ms P95 even across hundreds of millions of products, so price points live in a time-series-optimized store, not the alert pipeline.
- Alerts are near-real-time but not instant: detection to notification must stay under 1 hour, which lets alert evaluation run on the async pipeline instead of the ingest path.

### Example scenarios
1. **Price drop**: a collector posts a new low price; the async pipeline evaluates subscriptions for that product and notifies matching subscribers within the 1-hour budget, while ingestion of the next products continues unaffected.
2. **Chart request**: a shopper opens a product page; the 90-day price history renders from the time-series store inside the 500 ms P95 budget.
3. **Collector burst**: a partner feed replays a day of backlog; the ingest buffer absorbs the burst so live prices and history queries are not starved.

## High-Level Design Outline

- API Gateway + stateless app tier
- Domain service layer
- Cache + durable primary store
- Async pipeline for fanout/indexing/notifications
- Monitoring, alerting, and replay controls

### Sample APIs

```http
POST /api/v1/subscriptions
GET /api/v1/products/{productId}/prices
POST /api/v1/collectors/price-events
GET /api/v1/subscriptions/{subscriptionId}
```

---

## Scoring Rubric

- Requirement framing and boundary definition
- Capacity assumptions tied to architecture
- Correct consistency model on critical operations
- Clear failure handling and degraded mode

See [RUBRIC](./RUBRIC.md).

## Common Pitfalls

See [PITFALLS](./PITFALLS.md).

## Follow-Up Questions

See [FOLLOW-UPS](./FOLLOW-UPS.md).

## Variants and Extensions

- Global multi-region rollout.
- Cost-optimized variant with relaxed freshness.
- Compliance-first variant with stricter audit rules.

## Related Links

- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [STRONG-ANSWER](./STRONG-ANSWER.md)
- [03-hld-concepts/write-scaling](../../03-hld-concepts/write-scaling/)
- [03-hld-concepts/workflow-orchestration](../../03-hld-concepts/workflow-orchestration/)
- [03-hld-concepts/time-series-databases](../../03-hld-concepts/time-series-databases/)
- [solutions/hld-price-tracking-service.md](../../solutions/hld-price-tracking-service.md)
