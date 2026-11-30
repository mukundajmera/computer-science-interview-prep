# Live Comments System - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the bands below. Calibrated to [DESIGN.md](./DESIGN.md).

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements | 10% | Critical correctness and scope boundaries are explicit |
| Estimation | 10% | Numbers influence architecture choices |
| API Design | 15% | Contracts include pagination/idempotency/error semantics |
| Data Model | 15% | Entities and access patterns are coherent |
| Architecture | 20% | Read/write/async paths are clear |
| Deep Dives | 20% | Addresses bottlenecks and failure modes precisely |
| Trade-offs | 10% | Choices tied to measurable goals |

## What Weak vs Strong Looks Like

1. **Requirements (10%)**
   - Weak: "a chat for livestreams."
   - Strong: states the targets - fanout p99 < 250ms regional, write p95 < 100ms, 99.99% read availability, per-stream ordering only, replay of last 5-10 min / 2,000 comments - and names durable-before-fanout as the correctness boundary.

2. **Estimation (10%)**
   - Weak: "millions of viewers."
   - Strong: uses the DESIGN's shape - 5M peak concurrent viewers, 1M on one stream, 150K comments/sec peak global, 20K/sec on one stream, ~300B + 500B per comment - and ties each to a mechanism (shard count, ranked-sample threshold, hot retention size).

3. **API Design (15%)**
   - Weak: post and get comments.
   - Strong: idempotency-keyed POST with cursor response, cursor-paginated reads, a WebSocket contract with typed server events (`comment`, `moderation_redact`, `slow_mode`, `replay_gap`), resume cursors, and a full error model (409 duplicate, 429 slow-mode, 503 write-path down).

4. **Data Model (15%)**
   - Weak: a comments table.
   - Strong: the six-store split with reasons - durable log partitioned by `(stream_id, bucket_minute, shard_id)`, 24h idempotency store, Redis Streams hot replay buffer, connection registry with heartbeat TTL, moderation/audit store, stream controls.

5. **Architecture (20%)**
   - Weak: WebSocket server + database.
   - Strong: write path (auth -> rate limit -> moderation precheck -> durable append -> event -> fanout), live read path (registry + resume + push + gap repair), replay path (hot buffer -> durable scan, moderation-filtered), and the fanout tier with per-edge cursors.

6. **Deep Dives (20%)**
   - Weak: "shard it and cache it."
   - Strong: the hot-stream fanout design (durable acceptance vs visible fanout, ranked sampling, byte/comment caps, replay_gap backpressure) and moderation ordering (sync precheck, held status excluded from fanout, redact events, replay filtered by latest status).

7. **Trade-offs (10%)**
   - Weak: tool recital.
   - Strong: the DESIGN's choices with revisit triggers - shard ordering vs global, WebSocket vs polling, adaptive fanout vs firehose, durable log + hot buffer vs cache-only, precheck vs manual review.

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Common Red Flags

- Comments pushed to viewers before the write is durable.
- One global sequence number for all streams.
- Replay serving redacted comments.
- No answer for a 20K comments/sec marquee stream beyond "add more sockets."

## Beginner vs Staff

### Beginner
- Scores on API and basic architecture, loses hot-stream and failure depth.
### Staff
- Scores throughout and volunteers the visible-vs-durable fanout split, the backpressure contract, and the rollback plan (cursor version prefixes) without prompting.
