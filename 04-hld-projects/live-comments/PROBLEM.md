
# Live Comments System

## Problem Statement

Design a large-scale live comment stream for broadcasts with low-latency fanout and replay for late joiners.

---

## Requirements and Constraints

### Functional Requirements

1. Post comments on a live stream
2. Broadcast comments to active viewers in near real time
3. Replay recent comments for reconnecting users

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Comment fanout latency | < 250 ms P99 |
| Availability | 99.99% |
| Scale | Millions of concurrent viewers |
| Consistency | Eventual ordering by stream partition |

### Out of Scope

- Full recommendation/ads internals.
- Back-office analytics tooling.
- Third-party billing and compliance details.

---

### Users and scope
- Viewers post and read comments on a live broadcast; reconnecting and late-joining viewers replay the recent tail; the streamer and moderation tooling are consumers of the same stream.
- The unit covers the comment path only: posting, near-real-time fanout, and replay. Recommendations, ads, and billing stay out.

### Constraints
- Fanout latency is < 250 ms P99 end to end, so the poster's write returns after the durable store accepts it; the push to viewers happens on the async pipeline, not in the request path.
- Ordering is eventual and scoped to the stream's partition: comments on one stream have a defined order, and no global ordering across streams is promised.

### Example scenarios
1. **Reconnect**: a viewer drops for a minute, pages the recent tail with `GET .../comments?cursor=...`, then attaches to the live event stream - no gap and no duplicate window.
2. **Viral stream**: one broadcast's comment rate spikes far above the fleet average. Because partitioning and ordering are per stream, the hotspot is isolated to that stream's partition and other streams keep their latency.
3. **Slow viewer**: a client on a weak connection falls behind; the replay cursor lets it catch up in order instead of the connection backpressuring the fanout tier.

## High-Level Design Outline

- API Gateway + stateless app tier
- Domain service layer
- Cache + durable primary store
- Async pipeline for fanout/indexing/notifications
- Monitoring, alerting, and replay controls

### Sample APIs

```http
POST /api/v1/live/{streamId}/comments
GET /api/v1/live/{streamId}/comments?cursor=...
GET /api/v1/live/{streamId}/events/stream
POST /api/v1/live/{streamId}/acks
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
- [03-hld-concepts/real-time-updates](../../03-hld-concepts/real-time-updates/)
- [03-hld-concepts/message-queues](../../03-hld-concepts/message-queues/)
- [03-hld-concepts/read-scaling](../../03-hld-concepts/read-scaling/)
- [solutions/hld-live-comments.md](../../solutions/hld-live-comments.md)
