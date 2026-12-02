# In-Memory Event Bus — Follow-Up Questions

Use these variants to probe concurrency, durability, and delivery-semantics depth after the baseline `InMemoryEventBus` design. Questions are grouped by difficulty and reference the real `v1-basic`, `v2-extended`, and `v3-optimized` classes.

*Note: Several advanced follow-ups explore optional, unimplemented extensions beyond the current in-memory codebase.*

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [PITFALLS](./PITFALLS.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md)

---

## Core (L4)

### 1. How does `Topic.publish` route events to partitions, and what happens if `partitionKey` is `Integer.MIN_VALUE`?

- In `v1-basic`, `v2-extended`, and `v3-optimized`, `Topic.publish(event, partitionKey)` computes `Math.abs(partitionKey) % partitions.size()` in Java (`abs(partition_key) % len(self.partitions)` in Python) and appends to that `Partition`.
- In Java, `Math.abs(Integer.MIN_VALUE)` overflows and remains `-2147483648`, causing a negative index and `IndexOutOfBoundsException` on `partitions.get(idx)`. Use `Math.floorMod(partitionKey, partitions.size())` or `(partitionKey & Integer.MAX_VALUE) % partitions.size()` instead.

### 2. How do push-based `Subscriber` callbacks differ from pull-based consumer-group `poll` in `InMemoryEventBus`?

- `InMemoryEventBus` supports both patterns: `subscribe(topicName, handler, capacity, policy)` (`subscribe_push` in Python `v1-basic`/`v3-optimized`) spawns a dedicated worker thread reading from a bounded `ArrayBlockingQueue` / `queue.Queue` with `QueuePolicy` (`BLOCK`, `DROP`, `REJECT`).
- By contrast, `subscribe(group, topicName)` initializes per-partition offsets in `offsets` so consumers pull deterministically via `poll(group, topicName, partitionId)` and advance state explicitly via `commitOffset` / `commit_offset`. Push gives lower latency for simple listeners; pull gives consumers full backpressure and replay control.

### 3. Why does `commitOffset` / `commit_offset` use `Math::max` (`max(curr, offset)`), and how would you support deliberate replay?

- Using `topicOffsets.merge(partitionId, offset, Math::max)` (Java) and `max(curr, offset)` (Python) ensures out-of-order commits from concurrent workers cannot accidentally roll an offset backward and cause unintended duplicate processing.
- To support intentional replay (e.g., after fixing a consumer bug), add an explicit `seekOffset(group, topicName, partitionId, targetOffset)` API that validates `0 <= targetOffset <= partition.size()` and resets the offset under synchronization rather than weakening `commitOffset`.

---

## Intermediate (L5)

### 4. Why did `v2-extended` switch `Partition` from `synchronized` to `ReentrantReadWriteLock` in Java, and what about Python?

- In `v1-basic` Java, `Partition.append` and `Partition.read` are both `synchronized`, serializing all readers behind each other even when no writes occur. Switching to `ReentrantReadWriteLock` in `v2-extended` and `v3-optimized` allows multiple consumer groups to read concurrently via `lock.readLock()` while `append` takes `lock.writeLock()`.
- In Python, `Partition` uses `threading.Lock()` because CPython's stdlib lacks a built-in RWLock and the GIL limits CPU-bound parallel reads anyway; however, per-partition locks still allow `publish` and `poll` on different partitions to avoid contending on the bus-wide `self.lock`.

### 5. What happens in `v3-optimized` when two distinct events with equal values fail, or when `poll` reads from `retryQueues`?

- In `v3-optimized`, `retryCounts` is keyed by `msg` itself (`Map<Object, Integer>` in Java / `Dict[Any, int]` in Python), and `retryQueues` is keyed by `group + "_" + topicName` without `partitionId`.
- Two identical payload strings (e.g., `"ping"`) collide in `retryCounts`, prematurely sending the second event to `dlq` once `count > 3`, and a retry from partition 0 can be returned to a caller polling partition 1. Wrap each appended item in an immutable `EventEnvelope(eventId, partitionId, offset, payload, timestamp)` and key `retryQueues` and `retryCounts` by `(group, topicName, partitionId)` and `eventId`.

### 6. How would you implement consumer-group partition assignment and rebalancing across multiple consumer instances?

- Currently `InMemoryEventBus.poll(group, topicName, partitionId)` expects the caller to supply `partitionId` directly.
- Introduce a `ConsumerGroupCoordinator` that tracks active consumer IDs per `(group, topicName)` and assigns partitions using a pluggable strategy (round-robin or range assignment). On consumer join, leave, or heartbeat timeout, pause assignment, flush pending `commitOffset` calls, recompute ownership, and resume polling.

### 7. How do you enforce retention limits so `Partition.events` does not grow until out-of-memory?

- Because `Partition.events` is an append-only `ArrayList` / `list` whose indices double as offsets, simply removing from index 0 would shift every offset and break `commitOffset`.
- Track a monotonic `baseOffset` alongside a bounded ring buffer or segmented `ArrayDeque` (evicting by max count or TTL). `read(offset)` translates `offset - baseOffset`, returning an explicit `OffsetOutOfRange` error if a slow consumer falls behind `baseOffset`.

---

## Advanced / Staff (L6+)

### 8. How would you add disk persistence (append-only commit log) without breaking the `Partition` API?

- Keep `Partition.append(event)` and `Partition.read(offset)` as the storage interface, backed by segmented append-only log files (e.g., 64 MB segments) plus a sparse offset-to-byte-position index file per partition.
- Writes append serialized records sequentially to the active segment (O(1) sequential I/O) with configurable `fsync` batching (trading durability window vs. throughput); reads binary-search the sparse index and scan forward. On startup, rebuild `baseOffset` and tail offset by scanning the latest segment.

### 9. How would you make the event bus distributed across multiple nodes?

- Partition each topic across broker nodes using a leader-follower replication model per `Partition`. A metadata controller (backed by Raft consensus or an external coordinator) tracks topic-to-partition-leader mappings and the in-sync replica (ISR) set.
- Publishers route by `partitionKey` to the partition leader; the leader appends locally, replicates to followers, and acknowledges once a quorum (`acks=all`) persists the record. Consumer-group offsets move into an internal compacted offsets topic rather than local `ConcurrentHashMap` state.

### 10. How would you support stronger delivery semantics (moving from at-least-once toward transactional / idempotent pipelines)?

- As noted in `PROBLEM.md`, handler replay never creates exactly-once external side effects on its own.
- To prevent duplicate appends on producer retries, assign each producer a `(producerId, sequenceNumber)` pair and deduplicate per partition on the broker. On the consumer side, pair at-least-once `poll` + `commitOffset` with either an idempotent sink (deduplicating by `eventId` in the target database) or an atomic consumer-offset-plus-state transaction in the same store.

### 11. How would you handle a slow `BLOCK` subscriber without stalling publishers or other subscribers on the same topic?

- In `InMemoryEventBus.publish`, the publisher loops over all `Subscriber` instances for `topicName` and calls `sub.push(event)`. If one subscriber uses `QueuePolicy.BLOCK` and its `ArrayBlockingQueue` / `queue.Queue` is full, `queue.put(event)` blocks the publisher thread and delays delivery to every subsequent subscriber in the list.
- Fix by isolating per-subscriber delivery onto an async fan-out dispatcher, using `offer(event, timeout)` with a bounded deadline that transitions to `DROP`/`DLQ` on timeout, or requiring high-fanout consumers to use pull-based `poll` with independent offsets.

---

## Follow-Up Scoring Signals

1. Candidate separates push-subscriber backpressure (`QueuePolicy`: `BLOCK`/`DROP`/`REJECT`) from pull-based offset replay (`poll`/`commitOffset`).
2. Candidate spots subtle bugs in the baseline code (e.g., `Math.abs(Integer.MIN_VALUE)`, `retryCounts` keying by raw payload, `BLOCK` subscriber stalling sibling subscribers).
3. Candidate explains why at-least-once replay requires consumer idempotency and frames durability/distribution extensions cleanly behind `Partition` and `Topic` boundaries.

---

## Interviewer probes to prepare

- **Probe:** "Two workers commit offsets 7 and 5 for the same partition, in that order. Where does the offset end up?"
  - *Direction:* at 7. The commit keeps the larger value, so a late, lower commit cannot roll the offset back and cause reprocessing. Deliberate replay goes through an explicit seek call that validates the target, not through a weaker commit.
- **Probe:** "One subscriber uses the `BLOCK` policy and its queue is full. Who is affected?"
  - *Direction:* the publisher thread blocks inside `push`, so every later subscriber on the topic waits too. A bounded `offer` with a timeout, an async fan-out, or a pull-based consumer with its own offset removes the coupling.
- **Probe:** "Why keep retries in a separate queue instead of re-publishing the event?"
  - *Direction:* re-publishing would assign a new offset and reorder the partition, and it would reach every subscriber. A retry queue keeps redelivery local to the consumer that failed.

## Variants and Extensions

These are the extensions the unit's own [PITFALLS](./PITFALLS.md) section "Variants and Extensions You Should Mention" lists, as follow-up directions:
- Bound partition memory with a ring buffer that tracks `baseOffset`, so `Partition.events` stops growing without limit.
- Make partition hashing safe for negative values with `Math.floorMod`, which avoids the `Integer.MIN_VALUE` overflow.
- Assign partitions to consumer groups and rebalance them across several consumer instances.
- Move toward a durable, distributed deployment with a segmented append-only disk log and leader-follower replication.

## Cross-Links

- Approach flow: [APPROACH](./APPROACH.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related queue/retry set: [Notification Service Follow-Ups](../notification-service/FOLLOW-UPS.md)
- Related async worker set: [Online Code Judge Follow-Ups](../online-code-judge/FOLLOW-UPS.md)
- Pattern library: [01-design-patterns](../../01-design-patterns/README.md)
