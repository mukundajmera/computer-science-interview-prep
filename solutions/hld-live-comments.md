# Live Comments — HLD

## The problem in one minute
A live comments system delivers real-time viewer chat for broadcasts where millions watch concurrently. At peak, the platform handles 5M concurrent viewers globally (up to 1M on a single marquee stream), 150K comment writes/sec globally (20K/sec on one stream), and 5M fanout deliveries/sec. The core challenge is fanout pressure on hot streams rather than raw storage: accepted comments must be durable before fanout, regional delivery must stay fast, and slow WebSocket clients must never stall writes.

## Requirements to confirm
- **Functional:** Post comments with `Idempotency-Key`, receive live comments over WebSocket, replay recent history (last 5–10 minutes or 2,000 comments) via cursor, support moderation precheck and live redaction, and enforce slow-mode or per-stream controls.
- **Non-functional:** p95 post latency under 100 ms; p99 same-region fanout under 250 ms; 99.99% availability for reads/fanout and 99.95% for writes; per-stream partition ordering (no global total order); zero loss of acknowledged comments.

## Core design
The write path starts at the API Gateway, which authenticates users, verifies stream membership, and applies per-user and per-stream rate limits. The Comment API validates the payload, checks the `idempotency` store to deduplicate mobile reconnect retries, applies `stream_controls` (such as slow mode), and runs a moderation precheck. Accepted comments are written to a durable `comment_log` (Scylla/Cassandra partitioned by `stream_id`, time bucket, and `shard_id`) with a sortable cursor (`<partition>:<monotonic_seq>`) and published to Kafka/Pulsar.

On the read path, viewers connect to regional WebSocket edge servers with a `resumeCursor`. Replay writers continuously populate a hot `replay_buffer` (Redis Streams) from the durable log so reconnecting clients immediately receive missed messages. Fanout workers consume from Kafka/Pulsar and push comments to WebSocket edge servers tracked in a connection registry.

## Key trade-offs
- **Per-stream ordering vs. global total order:** Partitioning by `(stream_id, shard_id)` keeps write throughput high without cross-stream coordination.
- **Append-first, async fanout vs. synchronous delivery:** Acknowledging writes right after durable log append isolates write latency (< 100 ms) from slow viewers.
- **Explicit `replay_gap` signals vs. blocking slow clients:** Dropping low-priority visible frames for overloaded clients and emitting `replay_gap` lets them catch up via `GET /comments?cursor=...` instead of stalling the edge tier.

## Failure modes and follow-ups
- **Backpressure on marquee streams:** Shed low-priority fanout on overloaded WebSocket connections, emit `replay_gap` cursors, and let clients repair gaps from `replay_buffer` or `comment_log`.
- **Post-fanout moderation:** Publish `moderation_redact` events over the same fanout channel so connected clients remove already-rendered comments immediately.
- **Regional outage or hot-stream shard overload:** Shift viewers via DNS to healthy regions, rebuild hot `replay_buffer` state from the replicated log, and split hot streams across more `shard_id` partitions.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/live-comments/STRONG-ANSWER.md).
