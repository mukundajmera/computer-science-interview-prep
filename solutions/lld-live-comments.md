# Live Comments Interview Solution

## The problem in one minute
Design a single-process, in-memory live comments service for streaming sessions. Authors publish comments to a stream, viewers receive them in real time, and joining or reconnecting sessions catch up from a bounded window of recent comments. In the reference examples, a newly joined viewer receives the last 50 stored comments, Python `v1` applies a sliding-window rate limit of 5 comments per 1.0 second per user, and `v3` rejects repeated idempotency keys within 60 seconds. External WebSocket transports, brokers such as Redis, and durable storage are out of scope.

## Requirements to confirm
- **Functional:** Ingest comments per stream, run moderation before fanout, deliver comments to all sessions registered on that stream, support `register`/`unregister` session tracking, and replay recent comments by sequence cursor.
- **Functional (v3):** Enforce idempotency claims before moderation and storage so retried publishes within 60 seconds are refused.
- **Non-functional:** Thread-safe concurrent reads and writes, bounded replay memory per stream via ring buffer capacity, and isolated fanout so a slow or disconnected subscriber never blocks other viewers.

## Core design
`CommentThread` acts as the aggregate root for a post's nested comment tree, backed by a `Comment` N-ary tree (Composite pattern) and a Factory for text, GIF, or image attachments. A `ConcurrentHashMap` maps `CommentID` to `Comment` for O(1) lookup, while a `ConcurrentSkipListMap` sorted by timestamp supports logarithmic recent-comment queries. For live streams, `CommentIngressService` coordinates `LiveSessionRegistry`, `BasicModerationPipeline`, `CircularRingBufferReplayStore`, and `CommentFanoutService` (`WebSocketSessionPubSub`). On `publishComment`, `v3` claims the idempotency key first, checks blocked words in moderation, writes to the bounded ring buffer with a monotonic per-stream sequence number, and fans out to active session connections.

## Key trade-offs
- **Bounded ring buffer vs. unbounded history:** `CircularRingBufferReplayStore` caps per-stream memory by overwriting old slots and emitting a `[GAP]` marker when a client's cursor falls behind `oldestAvailable - 1`, trading full history retention for predictable memory.
- **ReadWriteLock + fine-grained parent locks vs. global post lock:** `ReentrantReadWriteLock` on `CommentThread` lets many readers view comments concurrently while locking only the target parent node for replies, trading slightly more lock management for higher write concurrency.
- **Best-effort fanout loop vs. synchronous delivery:** Skipping failed `conn.send` calls keeps one broken subscriber from stalling the stream, at the cost of relying on cursor replay for reconnect recovery.

## Failure modes and follow-ups
- **Client reconnect after buffer overflow:** If a viewer reconnects with cursor `1` after newer comments overwrote that slot, `replay` prepends `[GAP] Sequence gap detected on overflow` and resumes from `oldestAvailable`.
- **Subscriber disconnect during fanout:** Catching send exceptions per session prevents one dead socket from blocking unrelated subscribers on the same stream.
- **Moderation and duplicate retries:** Testing with `FakeTransport` (instead of live WebSockets) verifies that blocked-word comments are neither broadcast nor stored, and that `v3` idempotency keys block duplicate submissions within 60 seconds.

## Go deeper
[Strong Answer: Live Comments](../02-lld-projects/live-comments/STRONG-ANSWER.md)
