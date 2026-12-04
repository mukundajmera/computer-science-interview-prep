
# Social Post Search System

## Problem Statement

Design a post search platform that indexes social content and serves keyword queries with freshness and ranking controls.

---

## Requirements and Constraints

### Functional Requirements

1. Ingest posts and engagement signals
2. Search posts by keywords
3. Sort by recency or popularity

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Search latency | < 500 ms P95 |
| Ingestion to searchable | < 1 minute |
| Availability | 99.95% |
| Scale | Hundreds of millions of posts |

### Out of Scope

- Full recommendation/ads internals.
- Back-office analytics tooling.
- Third-party billing and compliance details.

---

### Users and scope
- Users search posts by keyword and sort by recency or popularity; publishers' posts and engagement signals (likes) feed the index.
- Scope is the search loop: ingest, index, query, rank. Recommendations, ads, and analytics stay out.

### Constraints
- Freshness is bounded, not instant: a new post must be searchable within 1 minute, so indexing runs on an async pipeline off the write path.
- Search reads answer in < 500 ms P95 across hundreds of millions of posts, which forces an inverted-index search engine rather than database scans.

### Example scenarios
1. **Fresh post**: a user posts and searches for its distinctive phrase 45 seconds later; the async indexing pipeline has already made it searchable, inside the 1-minute freshness bound.
2. **Popularity sort**: a post's likes accumulate; engagement signals flow through the same async pipeline and re-rank results without blocking the posting path.
3. **Viral ingest spike**: a news event floods post ingestion; the buffer absorbs the burst so search latency stays inside the P95 target while indexing lags briefly within its bound.

## High-Level Design Outline

- API Gateway + stateless app tier
- Domain service layer
- Cache + durable primary store
- Async pipeline for fanout/indexing/notifications
- Monitoring, alerting, and replay controls

### Sample APIs

```http
POST /api/v1/posts
POST /api/v1/posts/{postId}/likes
GET /api/v1/search/posts?q=...&sort=...
GET /api/v1/search/posts/suggest?q=...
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
- [03-hld-concepts/elasticsearch](../../03-hld-concepts/elasticsearch/)
- [03-hld-concepts/read-scaling](../../03-hld-concepts/read-scaling/)
- [03-hld-concepts/write-scaling](../../03-hld-concepts/write-scaling/)
- [solutions/hld-social-post-search.md](../../solutions/hld-social-post-search.md)
