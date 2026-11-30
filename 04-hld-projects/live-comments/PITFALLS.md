# Live Comments System - Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to [DESIGN.md](./DESIGN.md).

1. No explicit consistency boundary for critical mutations.
2. No idempotency handling for retries.
3. Over-reliance on cache without invalidation/rebuild strategy.
4. Missing hot-key/hot-partition mitigation.
5. No degraded mode when downstream dependencies fail.
6. Fanning out before the write is durable.
7. Letting a marquee stream's full firehose reach every client.
8. Replay that ignores moderation state.
9. No backpressure contract between fanout workers and edge servers.
10. Treating ordering as global when the product only needs per-stream order.

### 1. No explicit consistency boundary for critical mutations
- **Signal:** Nobody can say which operation must be strongly correct; the design is "eventually consistent" everywhere and nowhere.
- **Fix:** Name it: the durable append to the comment log is the strongly correct operation; fanout, replay buffers, and connection registries are derived and rebuildable.

### 2. No idempotency handling for retries
- **Signal:** A client retry after a timeout posts the same comment twice; mobile users on flaky networks spam duplicates.
- **Fix:** Client-generated `Idempotency-Key` stored 24h (`idem:{stream}:{user}:{key}`); a retry returns the original `commentId` and cursor; `409` on key conflict with a different body.

### 3. Over-reliance on cache without invalidation/rebuild strategy
- **Signal:** The replay buffer is the only copy of recent comments; a Redis loss is data loss.
- **Fix:** Redis Streams is a hot buffer ONLY (10 minutes / 2,000 comments); the durable Scylla log is the source of truth and rebuilds the buffer for active streams after a loss.

### 4. Missing hot-key/hot-partition mitigation
- **Signal:** One celebrity stream (1M viewers, 20K comments/sec) melts one partition and one edge shard.
- **Fix:** Shard the stream's comment log (`shard_id = hash(comment_id) % N`), shard the connection registry by `(stream_id, edge_shard)`, and regionalize the WebSocket tier.

### 5. No degraded mode when downstream dependencies fail
- **Signal:** Fanout lag or a Kafka partition outage becomes a full write outage - or worse, silent loss.
- **Fix:** The DESIGN's failure paths: preserve the durable append first, return `503` (retry with the same idempotency key) when append or publish cannot confirm, degrade hot streams to ranked-sample fanout, and DLQ poison events with cursor-range replay after the fix.

### 6. Fanning out before the write is durable
- **Signal:** Viewers see a comment that a crash then erases - the replay contradicts the live feed.
- **Fix:** Append to the durable log, emit the event, then fan out. "Accepted" means durable; visibility follows.

### 7. Letting a marquee stream's full firehose reach every client
- **Signal:** At 20K comments/sec, clients cannot render and edge queues blow up; the product freezes exactly when it matters most.
- **Fix:** Separate durable acceptance from visible fanout: ranked-sample fanout for hot streams with explicit backpressure (drop low-priority visible comments, send `replay_gap`, never block durable writes).

### 8. Replay that ignores moderation state
- **Signal:** A late joiner sees a comment that was redacted an hour ago.
- **Fix:** Replay always filters by LATEST moderation status; redactions emit `moderation_redact` so live clients remove rendered comments too.

### 9. No backpressure contract between fanout workers and edge servers
- **Signal:** A slow region's edge queues grow unboundedly; memory blows and the region falls over mid-event.
- **Fix:** Per-edge cursors with batches capped by bytes/sec and comments/sec; on overflow, send `replay_gap` and let clients repair via the Replay API instead of buffering the world.

### 10. Treating ordering as global when per-stream order suffices
- **Signal:** A single global sequencer becomes the latency and availability bottleneck for zero product benefit.
- **Fix:** Stable ordering per `stream_id` shard with opaque `<partition>:<seq>` cursors; no cross-stream ordering promised.

## Self-check

- Did you define which operation must be strongly correct?
- Did you define replay/backfill behavior for derived state?
- Did you quantify at least one peak bottleneck?

## Beginner vs Staff

### Beginner
- Falls into 6 and 7 - the firehose goes straight from API to sockets.
### Staff
- Establishes durability-before-fanout and the visible-vs-durable split in the first architecture pass, then spends the saved time on backpressure and moderation ordering.
