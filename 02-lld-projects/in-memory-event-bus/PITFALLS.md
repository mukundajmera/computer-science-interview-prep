# In-Memory Event Bus — Common Interview Pitfalls

Common failure patterns when designing a partitioned, thread-safe in-memory event bus and stronger alternatives grounded in the `v1-basic`, `v2-extended`, and `v3-optimized` implementations.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [RUBRIC](./RUBRIC.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [STRONG-ANSWER](./STRONG-ANSWER.md)

---

## 1. Non-Thread-Safe Collections for Partition Appends

- **Pitfall**: Storing events in an unsynchronized `ArrayList` (Java) or `list` (Python) inside `Partition` without locking during concurrent `publish` and `poll` calls.
- **Why it hurts**: Concurrent appends corrupt list internals, lose events, or produce non-deterministic offset ordering across threads.
- **Better**: Protect `Partition.append` and `Partition.read` with a `ReentrantReadWriteLock` in Java (`v2-extended`/`v3-optimized`) or a per-partition `threading.Lock` in Python.

## 2. Coarse-Grained Locking Across the Entire `EventBus`

- **Pitfall**: Locking the entire `InMemoryEventBus` for every `publish`, `poll`, and `read` (note that `v1-basic` `event_bus.py` (`EventBus`) holds a single `self.lock` even while invoking subscriber callbacks).
- **Why it hurts**: Writes to topic A block reads on topic B, and a slow callback deadlocks or stalls the entire bus.
- **Better**: Use `ConcurrentHashMap` for topic/offset routing (Java) and acquire locks at the `Partition` level, releasing bus-level metadata locks before calling `Topic.publish` or `Subscriber.push`.

## 3. Non-Atomic Offset Commits

- **Pitfall**: Reading an offset from `offsets`, computing `max(curr, offset)`, and writing it back without atomic merge or locking.
- **Why it hurts**: Concurrent workers in the same consumer group overwrite each other's commits, causing lost offset updates and unexpected message replays.
- **Better**: Use `topicOffsets.merge(partitionId, offset, Math::max)` in Java (`ConcurrentHashMap`) or perform the read-max-write atomically under a lock in Python (`commit_offset`).

## 4. Deadlocks and Inconsistent Lock Ordering in Retry/DLQ Logic

- **Pitfall**: Acquiring nested locks in conflicting orders (e.g., locking `Partition` then `retryQueues` in one path and `retryQueues` then `Partition` in `poll` or `failEvent`).
- **Why it hurts**: Under concurrent failure handling and polling, threads deadlock permanently and halt consumption for the affected consumer group.
- **Better**: Keep `retryQueues`, `retryCounts`, and `dlq` operations completely decoupled from `Partition` locks — check `retryQueues` first in `poll` and release its lock before reading from `Partition`.

## 5. One Slow `BLOCK` Subscriber Stalling the Publisher Fan-Out

- **Pitfall**: Calling `sub.push(event)` sequentially on the publisher thread when a subscriber uses `QueuePolicy.BLOCK` and has a full `ArrayBlockingQueue` / `queue.Queue`.
- **Why it hurts**: A single stalled subscriber blocks `publish` indefinitely, starving every other subscriber on that topic and inflating publish latency.
- **Better**: Isolate slow subscribers with bounded `offer` timeouts, async fan-out queues, or pull-based consumer groups (`poll` + `commitOffset`) where each consumer controls its own pace.

## 6. Leaking Worker Threads on Unsubscribe or Shutdown

- **Pitfall**: Starting background `Subscriber` worker threads without a clean shutdown protocol, or calling `interrupt()` before draining queued events.
- **Why it hurts**: Repeated subscribe/unsubscribe cycles leak OS threads until the runtime crashes, while abrupt termination silently drops already-accepted events.
- **Better**: Track an `active` flag (`volatile boolean active` in Java / `self.active` in Python), loop on `while (active || !queue.isEmpty())` with a timed poll (`100ms`), and `join` with a bounded timeout in `Subscriber.shutdown` / `unsubscribeAll`.

## 7. Uncaught Handler Exceptions Killing Subscriber Workers

- **Pitfall**: Letting a user-provided `Consumer<Object>` / `handler(event)` throw an uncaught exception inside the `Subscriber` worker loop.
- **Why it hurts**: One poison message terminates the worker thread permanently; the queue fills up silently and stops processing future events.
- **Better**: Wrap `handler.accept(event)` / `self.handler(event)` in a `try/catch` inside the worker loop (as `InMemoryEventBus.Subscriber` does) and route repeated failures through `failEvent` / `fail_event` to retry queues and `dlq`.

## 8. Keying Retry State by Raw Payload or Dropping Partition Scope

- **Pitfall**: Tracking `retryCounts` by raw event object (`Map<Object, Integer>`) and `retryQueues` by `group + "_" + topicName` without a unique event ID or `partitionId` (a known simplification in `v3-optimized`).
- **Why it hurts**: Two distinct messages with identical payloads collide in `retryCounts` and get sent to `dlq` prematurely, and retries lose their per-partition ordering boundary.
- **Better**: Wrap events in an immutable envelope carrying `(eventId, partitionId, offset, payload)` and key retry/DLQ structures by `(group, topicName, partitionId)` and `eventId`.

## 9. Equating At-Least-Once Replay with Exactly-Once Side Effects

- **Pitfall**: Assuming that because `InMemoryEventBus` tracks exact offsets per partition and retries failed events, external side effects (billing, emails, DB writes) happen exactly once.
- **Why it hurts**: A crash after a consumer performs an external side effect but before `commitOffset` replays the same offset on recovery, duplicating the external action.
- **Better**: State explicitly that offset replay delivers **at-least-once** semantics and requires idempotent consumer handlers or transactional offset storage for external effects.

---

## Quick Self-Check Before You Present

1. Does `Partition` allow concurrent reads without blocking unrelated topics or partitions?
2. Are all three backpressure policies (`BLOCK`, `DROP`, `REJECT`) explicitly defined on bounded subscriber queues?
3. Does `unsubscribeAll` / `shutdown` drain accepted events and join worker threads cleanly without leaks?
4. Are `retryQueues` and `dlq` transitions bounded (e.g., `count > 3` in `v3-optimized`) and deadlock-free?

---

## Variants and Extensions You Should Mention

1. Bounded ring-buffer retention with `baseOffset` to prevent unbounded `Partition.events` growth.
2. Safe non-negative partition hashing (`Math.floorMod`) to avoid `Integer.MIN_VALUE` overflow.
3. Consumer-group partition assignment and rebalancing across multiple consumer instances.
4. Segmented append-only disk log and leader-follower replication for durable, distributed deployments.

---

## Cross-Links

- Pattern refresher: [01-design-patterns](../../01-design-patterns/README.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related pitfalls: [Notification Service Pitfalls](../notification-service/PITFALLS.md)
- Related pitfalls: [Online Code Judge Pitfalls](../online-code-judge/PITFALLS.md)
