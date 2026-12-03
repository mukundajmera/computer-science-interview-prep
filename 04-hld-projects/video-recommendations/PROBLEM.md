# Video Recommendations

## Problem Statement

Design an “up next” video recommendation system that ranks candidate videos for each viewing session to maximize long-term user satisfaction and engagement under strict latency and scale constraints.

---

## Requirements and Constraints

### Functional Requirements

1. Generate personalized recommendation candidates for an active viewing session.
2. Rank candidates using engagement/value objectives.
3. Serve top-k recommendations within tight latency budget.
4. Support exploration safeguards for cold users/videos.
5. Continuously evaluate and update ranking quality.

### Non-Functional Requirements

| Requirement | Target |
|---|---|
| Recommendation response latency | < 250 ms P95 |
| Availability | 99.9% |
| Scale | 1B DAU class, 1B+ catalog class |
| Result count | top 5 (configurable) |
| Consistency | eventual acceptable for model features |

### Capacity Assumptions

- Candidate universe is too large for full online scoring.
- Multi-stage retrieval/ranking is required.
- Session context shifts quickly and must influence ranking.

### Out of Scope

- Video upload/transcoding/media delivery internals.
- Ads auction system internals.
- Creator payout policy implementation.

### Scope Guardrail

This project is ranking/recommendation architecture only, not streaming delivery architecture.

### Worked Scale Anchor

- Requests: 1B DAU x 20 recommendation requests/day = 20B requests/day, about 231,000 average QPS and roughly 700,000 peak QPS at a 3x burst factor.
- Catalog: 1B videos with 512-dimension float32 embeddings is about 2 TB of vector data, so scoring the full catalog per request is impossible and retrieval must be multi-stage.

### Example Scenarios

1. **Cold user, first session:** no history exists, so the system falls back to trending and exploration candidates instead of personalizing from nothing, and the feedback endpoint starts collecting signal from the very first served list.
2. **Cold video, fresh upload:** a new video has no interactions; an exploration budget gives it controlled impressions so it can gather signal without tanking session quality.
3. **Viral event burst:** traffic triples average QPS; cached rankings for common contexts and graceful degradation keep p95 inside 250 ms while the heavy ranker sheds load.

---

## API / System Interface

```http
POST /api/v1/recommendations/up-next
GET  /api/v1/recommendations/model-metadata
POST /api/v1/recommendations/feedback
GET  /api/v1/recommendations/health
```

---

## Key Design Challenges

1. Multi-stage retrieval/ranking at internet scale.
2. Objective alignment: short-term clicks vs long-term satisfaction.
3. Exploration/exploitation and cold start.
4. Feedback loops and metric lag.

---

## Related Links

- [DESIGN](./DESIGN.md)
- [APPROACH](./APPROACH.md)
- [RUBRIC](./RUBRIC.md)
- [PITFALLS](./PITFALLS.md)
- [FOLLOW-UPS](./FOLLOW-UPS.md)
- [COMPARISON](./COMPARISON.md)
- [STRONG-ANSWER](./STRONG-ANSWER.md)
- [News Feed](../news-feed/)
- [Video Streaming](../video-streaming/)
- [Read Scaling](../../03-hld-concepts/read-scaling/)
- [Monitoring & Observability](../../03-hld-concepts/monitoring-observability/)
