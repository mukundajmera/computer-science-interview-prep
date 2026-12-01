# Strong Answer: In-Memory Event Bus

**Pacing Target:** 45 minutes

For a detailed walkthrough of the implementation, expected interview pacing, and version progressions, see the [Code Walkthrough](./CODE-WALKTHROUGH.md). For the foundational design and system components, refer to the [Design Document](./DESIGN.md).

**Summary Statement:**
"I will design the Event Bus using thread-safe data structures to support high concurrency. Topics will be divided into partitions for parallel consumption. I will use concurrent maps for topic routing and read-write locks at the partition level to optimize throughput. Consumer groups will track offsets per partition, and I will integrate retry queues and dead-letter topics for reliable error handling."

---

## 1. Requirements Clarification (5 mins)

**Say:** "Before drawing classes, I want to lock down delivery guarantees, ordering scope, and backpressure behavior so our in-memory design has unambiguous invariants."

- **Topics & Partitions:** Publishers write to named topics split into `N` partitions. Ordering is strictly deterministic **per partition**, routed by `partitionKey`.
- **Dual Consumption Models:** Support both pull-based **consumer groups** (`subscribe(group, topic)` + `poll` + `commitOffset` for independent replayable offsets) and push-based **bounded subscribers** (`subscribe(topic, handler, capacity, policy)`).
- **Backpressure Policies:** Bounded subscriber queues explicitly enforce `QueuePolicy`: `BLOCK` (wait for space), `DROP` (discard when full), or `REJECT` (throw/signal immediately when full).
- **Delivery Semantics:** At-least-once delivery via monotonic offset commits, retry queues, and a dead-letter queue (`dlq`) after exceeding max retries (`count > 3` in `v3-optimized`). Replay never guarantees external exactly-once side effects without idempotent consumers.
- **Lifecycle Safety:** Handler exceptions must not kill worker threads, and `unsubscribeAll` / `shutdown` must drain queued items and join threads cleanly without leaking threads.

---

## 2. Class Diagram and Core Components (10 mins)

```mermaid
classDiagram
    class InMemoryEventBus {
        -Map~String, Topic~ topics
        -Map~String, Map~String, Map~Integer, Integer~~~ offsets
        -Map~String, List~Subscriber~~ subscribers
        -Map~String, List~Object~~ retryQueues
        -Map~String, List~Object~~ dlq
        -Map~String, Map~Object, Integer~~ retryCounts
        +createTopic(name, numPartitions)
        +publish(topicName, event, partitionKey)
        +subscribe(group, topicName)
        +subscribe(topicName, handler, capacity, policy)
        +poll(group, topicName, partitionId) Object
        +commitOffset(group, topicName, partitionId, offset)
        +failEvent(group, topicName, msg)
        +unsubscribeAll()
    }
    class Topic {
        -String name
        -List~Partition~ partitions
        +publish(event, partitionKey) int
        +getPartitions() List~Partition~
    }
    class Partition {
        -int id
        -List~Object~ events
        -ReadWriteLock lock
        +append(event) int
        +read(offset) Object
        +size() int
    }
    class Subscriber {
        -Consumer~Object~ handler
        -BlockingQueue~Object~ queue
        -QueuePolicy policy
        -Thread worker
        -volatile boolean active
        +push(event)
        +shutdown()
    }
    class QueuePolicy {
        <<enumeration>>
        BLOCK
        DROP
        REJECT
    }
    InMemoryEventBus "1" *-- "*" Topic
    InMemoryEventBus "1" *-- "*" Subscriber
    Topic "1" *-- "*" Partition
    Subscriber --> QueuePolicy
```

---

## 3. Key Interfaces and API Contracts (8 mins)

- **`createTopic(name, numPartitions)` / `create_topic(name, num_partitions=1)`:** Idempotently registers a `Topic` with `numPartitions` `Partition` instances and initializes its subscriber list.
- **`publish(topicName, event, partitionKey)` / `publish(topic_name, event, partition_key=0)`:** Auto-creates a 1-partition topic if absent, routes `event` to `partitions[abs(partitionKey) % numPartitions]` (O(1) append), and fans out to push `Subscriber` queues.
- **`subscribe(group, topicName)`:** Registers a consumer group with initial offset `0` for every partition in the topic.
- **`subscribe(topicName, handler, capacity, policy)` (`subscribe_push` in Python `v1`/`v3`):** Registers a bounded push `Subscriber` backed by `ArrayBlockingQueue(capacity)` (Java) or `queue.Queue(maxsize=capacity)` (Python).
- **`poll(group, topicName, partitionId)`:** In `v3-optimized`, checks `retryQueues` for `group + "_" + topicName` first; if empty, looks up the group's committed offset and reads `Partition.read(offset)` in O(1).
- **`commitOffset(group, topicName, partitionId, offset)`:** Atomically advances the stored offset monotonically (`Math::max` / `max(curr, offset)`).
- **`failEvent(group, topicName, msg)` (`v3-optimized`):** Increments `retryCounts` for `msg`; routes to `retryQueues` for counts 1..3 and moves to `dlq` (removing from `retryQueues`) once `count > 3`.

---

## 4. Concurrency, Lock Granularity, and Failure Handling (10 mins)

- **Partition-Level Locking:** `v1-basic` Java uses `synchronized` methods on `Partition`, while `v2-extended` and `v3-optimized` upgrade to `ReentrantReadWriteLock` so multiple consumer groups read concurrently via `readLock()` while `append` acquires `writeLock()`. Python uses a per-partition `threading.Lock` and snapshots subscriber lists under the bus lock before invoking `Topic.publish` or `sub.push`, avoiding holding the bus lock during handler work.
- **Lock-Free Routing & Monotonic Offsets:** Java stores `topics`, `offsets`, `subscribers`, `retryQueues`, `dlq`, and `retryCounts` in `ConcurrentHashMap` / `CopyOnWriteArrayList`, using `topicOffsets.merge(partitionId, offset, Math::max)` for race-free offset commits.
- **Worker Resilience & Clean Shutdown:** Each `Subscriber` catches exceptions around `handler.accept(event)` / `self.handler(event)` so a poison event never kills the thread. On `unsubscribeAll()`, `shutdown()` sets `active = false`, lets the loop drain `while (active || !queue.isEmpty())`, and calls `worker.join(2000)` (`timeout=2.0`s) so accepted events finish without leaking threads.
- **Trade-Offs to Call Out:**
  - *In-memory vs. Disk:* O(1) latency and zero I/O overhead, at the cost of volatility on process crash and memory bounded by heap size.
  - *`BLOCK` fan-out risk:* A stalled `BLOCK` subscriber can block `publish` for sibling subscribers; note that pull-based `poll` or per-subscriber async dispatch avoids head-of-line blocking.

---

## 5. Extension Points and Version Evolution (6 mins)

**Version Progression in the Codebase:**
- **`v1-basic`:** Simple `EventBus` pub-sub plus initial `InMemoryEventBus` with `synchronized` `Partition`, `Topic`, push `Subscriber` (`QueuePolicy`), and basic `offsets`.
- **`v2-extended`:** Upgrades Java `Partition` to `ReentrantReadWriteLock` for concurrent multi-group reads and unifies `subscribe` overloading in Python.
- **`v3-optimized`:** Adds `Partition.size()`, `Topic.getName()`, `retryQueues`, `retryCounts`, `dlq`, `failEvent` / `fail_event` (routing to DLQ when `count > 3`), and retry-first `poll`.

**Clean Extension Hooks:**
1. **Event Envelopes:** Wrap payloads in `(eventId, partitionId, offset, payload)` so `retryCounts` never collides on identical payload strings and retries stay partition-scoped.
2. **Retention & Compaction:** Add a `baseOffset` ring buffer inside `Partition` to evict old events without invalidating committed offsets.
3. **Storage & Distribution:** Swap `Partition` backing storage to segmented append-only files or replicated Raft-managed log partitions without changing `InMemoryEventBus` caller APIs.

---

## 6. Testing Strategy (6 mins)

Mirror the deterministic checks in `EventBusTest.java` and `test_event_bus.py` plus concurrency stress tests:
1. **Push Backpressure (`v1-v3`):** Verify `BLOCK` delivers all events without loss, `DROP` silently sheds excess items when capacity is reached, and `REJECT` raises `RuntimeException("Queue is full")` / `RuntimeError("Queue is full")`.
2. **Partition Ordering & Multi-Group Isolation (`v2`):** Publish keyed events across 2+ partitions, confirm two groups (`g1`, `g2`) read identical sequences independently, and verify `commitOffset` never regresses on out-of-order commits.
3. **Retry & DLQ Boundary (`v3`):** Call `failEvent` 3 times and assert `poll` redelivers the event; call `failEvent` a 4th time (`count > 3`) and assert it lands in `getDlq().get("g1_test")` (`bus.dlq["g1_test"]`).
4. **Concurrency & Lifecycle:** Run concurrent publishers, subscribers, and `unsubscribeAll()` under barrier synchronization; verify poison handler exceptions do not terminate workers and active thread count returns to baseline after shutdown.

---

## Cross-Links

- Problem statement: [PROBLEM](./PROBLEM.md)
- Pitfalls to avoid: [PITFALLS](./PITFALLS.md)
- Scoring rubric: [RUBRIC](./RUBRIC.md)
- Follow-up questions: [FOLLOW-UPS](./FOLLOW-UPS.md)
