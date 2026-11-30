# Ad Click Aggregator — Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the 35-point band scale below. Calibrated to [DESIGN.md](./DESIGN.md).

| Dimension | Weight | Strong signal |
|---|---|---|
| Requirement framing | 10% | Distinguishes ingestion, attribution windows, and reporting latency |
| Estimation | 15% | Calculates events/sec, skewed keys, and retention tiering |
| API/contract design | 10% | Defines event schema, idempotency key, and late-event policy |
| Data model | 15% | Event log + aggregate tables align with query dimensions |
| Processing architecture | 20% | Stream ingestion, dedup, windowed aggregation, and serving path are coherent |
| Correctness depth | 20% | Handles duplicate clicks, out-of-order events, and backfill replay |
| Communication | 10% | Trade-offs on exactness vs timeliness are explicit |

## What Weak vs Strong Looks Like

1. **Requirement framing (10%)**
   - Weak: "count clicks and show them on a dashboard."
   - Strong: separates dashboard freshness (< 60s hot windows) from billing exactness (dedupe + correction audit trail); names the adversarial input model (at-least-once client retries make duplicates normal traffic).

2. **Estimation (15%)**
   - Weak: no numbers, or one QPS number with no consequence.
   - Strong: works the DESIGN's scenario - 10B impressions vs 100M clicks per day, 10K peak clicks/s at 8.64x burst, ~20% duplicate/bot share - and lands the consequence: impressions roll up in-stream, clicks archive raw, dedup state is sized by the lateness window.

3. **API/contract design (10%)**
   - Weak: events posted without identity; "the database dedupes."
   - Strong: `event_id` required at the boundary as the idempotency key; IP hashed before persistence; explicit watermark, lateness budget, and what happens to events past it.

4. **Data model (15%)**
   - Weak: one table serving both ingest and reads.
   - Strong: immutable raw log/archive versus pre-aggregated window buckets; aggregate schema keyed by the exact query dimensions (advertiser, campaign, ad group, publisher, window).

5. **Processing architecture (20%)**
   - Weak: synchronous request-path aggregation.
   - Strong: log-decoupled ingestion, stream processor owning dedup + windowing + fraud stages, checkpoint-aligned commits, idempotent serving-store upserts, and a cache-fronted query path that never scans raw events.

6. **Correctness depth (20%)**
   - Weak: "exactly-once" as a slogan; late events dropped or double-counted.
   - Strong: states processing-vs-end-to-end exactly-once precisely; exact dedup for billing with probabilistic structures only as prefilters; DLQ + batch correction for extreme lateness; replay-to-new-table + alias swap for backfills.

7. **Communication (10%)**
   - Weak: lists tools.
   - Strong: narrates trade-offs - watermark tightness (freshness vs completeness), 2PC latency vs billing accuracy, salting vs key affinity.

## Score bands (0-35)
- **30-35:** Strong hire; strong event-time reasoning and replay safety.
- **22-29:** Hire; mostly complete with minor edge-case gaps.
- **15-21:** Lean no-hire; unclear on dedup/window correctness.
- **<15:** No-hire; misses core stream-aggregation fundamentals.

## Common Red Flags

- Duplicate handling that depends on clients behaving.
- A single store asked to be both the immutable log and the dashboard backend.
- No answer for "your aggregation logic had a bug last week - fix history."
- Fraud filtering applied after aggregates are already computed.

## Related content
- [Stream Processing](../../03-hld-concepts/stream-processing/THEORY.md)
- [Duplicate Handling and Idempotent Consumers](../../03-hld-concepts/message-queues/INTERVIEW-QA.md)
- [LLD Ad Click Aggregator](../../02-lld-projects/ad-click-aggregator/)

## Beginner vs Staff

### Beginner
- Scores 2 on framing and estimation, loses correctness depth.
### Staff
- Scores 2 throughout and volunteers the audit story: who can see which numbers changed, when, and why.
