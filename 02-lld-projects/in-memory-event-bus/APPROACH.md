# In-Memory Event Bus - Approach

We will design a thread-safe in-memory event bus supporting pub-sub, partitioning, consumer groups, offset tracking, retries, and dead-letter queues.

## Step 1: Nail the Delivery Contract First
- At-least-once delivery, assuming idempotent consumer callbacks.
- Deterministic ordering and offsets per partition; replay must be deterministic.
- Bounded subscriber queues with an explicit full-queue policy.

## Step 2: Lay Out the Object Model
- **EventBus**: routes topics and holds consumer-group state (`createTopic`, `publish`, `subscribe`, `unsubscribe`, `poll`).
- **Topic**: owns one or more `Partition` objects; `publish(event, partitionKey)` picks a partition deterministically (modulo on the key).
- **Partition**: thread-safe append-only store; `append(event)` returns the assigned offset, `read(offset)` retrieves by index.
- **ConsumerGroup**: tracks the last committed offset per partition.
- **Subscriber** (v3): a bounded queue plus a handler, created with a capacity and a `QueuePolicy`.

## Bounded Lifecycle and Backpressure
- Subscriber queues will be explicitly bounded. The system will define clear behaviors (block, drop, reject) when a queue is full.
- The v3 `QueuePolicy` enum makes the three behaviors first-class: `BLOCK` waits, `DROP` silently discards, `REJECT` signals failure to the caller.
- The system will ensure that concurrent subscribe/unsubscribe, handler failures, and shutdowns cleanly release resources and do not leak threads or silently lose promised deliveries.

## Deterministic Ordering and Replay
- Event sequences and offsets will be deterministically ordered per partition.
- `commitOffset(group, topic, partition, offset)` must move offsets monotonically; a stale commit must never rewind a group.
- While delivery guarantees are 'at-least-once', the approach clarifies that handler replay does not magically provide 'exactly-once' external side effects; external idempotency is required.

## Retry and Dead-Letter Flow
- `failEvent(group, topic, event)` requeues the event for the group up to a max-retry count.
- After the retry budget is exhausted, the event is routed to a dead-letter collection (`getDlq()`), keyed by group.
- Poll checks the retry queue first, so redeliveries are attempted before fresh events.

## Phased Implementation
- **v1-basic**: Basic topic and pub-sub mechanics, simple threading.
- **v2-extended**: Adds partitions, consumer groups, and offset tracking.
- **v3-optimized**: Adds retry queues, dead-letter topics, and explicit bounded queues for backpressure handling.

## Time-Boxed Plan (45 minutes)
- **0-10m**: Requirements and delivery-contract clarification; sketch Topic/Partition/ConsumerGroup.
- **10-25m**: v1 + v2: `createTopic`, `publish`, `subscribe(group, topic)`, `poll`, `commitOffset` with per-partition locking.
- **25-35m**: v3: bounded subscriber queues with `QueuePolicy`, `failEvent` retry loop, DLQ routing.
- **35-45m**: Invariants and edge cases: monotonic offsets, unsubscribe mid-poll, handler exceptions.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Lock granularity | Per-partition locking | Partition-level locks keep publishes to different partitions parallel. |
| Offset store | Atomic per-group, per-partition map | Prevents lost commits during concurrent polling. |
| Partition selection | `partitionKey % numPartitions` | Deterministic placement keeps per-partition order for a key. |
| Retry budget | Bounded count, then DLQ | Unbounded retries can starve fresh events behind one poison message. |

Key components:
- EventBus Broker
- Topic (with partitions)
- Partition (stores events, thread-safe append/read, deterministic offsets)
- Consumer Group (tracks offsets)
- Consumer Worker (polls and processes events, bounded queues)
- Retry/DLQ Manager
