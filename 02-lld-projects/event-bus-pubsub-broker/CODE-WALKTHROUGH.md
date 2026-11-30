# Code Walkthrough: Event Bus / Pub-Sub Broker

This walkthrough explains how the `v1-basic` implementations in [Java](./java/v1-basic/) and [Python](./python/v1-basic/) realize the architecture in [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md), walks through a concrete publish-and-dispatch trace, and outlines how `v2-extended` and `v3-optimized` evolve the design.

## How This Project Differs from `in-memory-event-bus`

This repository contains two distinct messaging LLD exercises:

- **`event-bus-pubsub-broker` (this project):** Models a broker-mediated push Pub-Sub system inspired by a lightweight Kafka broker. It separates `Producer`, `Broker`, `Topic`, `Partition`, `PartitionStrategy`, `ConsumerGroup`, and `Consumer` as explicit collaborators, uses deterministic CRC-32 key hashing with round-robin null-key fallback, retains an append-only log per partition, and automatically pushes retained backlog and live messages to subscribed consumer groups.
- **[`in-memory-event-bus`](../in-memory-event-bus/PROBLEM.md):** Centers on a pull-oriented `EventBus.poll(group, topic)` + explicit `commitOffset(partition, offset)` lifecycle, progressing across versions into bounded backpressure queues, retry queues, and dead-letter topics.

## Mapping `DESIGN.md` to `v1-basic` Code

Every core component named in [DESIGN.md](./DESIGN.md) maps one-to-one to a class in both languages:

| Design Component | Java (`java/v1-basic/`) | Python (`python/v1-basic/`) | Responsibility & Key Decisions |
|---|---|---|---|
| **Message / Event** | `Message.java` | `message.py` (`Message`) | Immutable value object carrying `id`, `topicName`, `payload`, optional `key`, `timestampMillis`, `partitionId`, and monotonic `offset`. Immutability lets the broker broadcast the same reference across groups without defensive copies. |
| **Partition** | `Partition.java` | `partition.py` (`Partition`) | Thread-safe append-only log (`ReentrantReadWriteLock` in Java, `threading.RLock` in Python). Assigns zero-based offsets `0, 1, 2, ...` atomically on `append` and serves ordered snapshots via `readFrom(startOffset)`. |
| **Partitioning Strategy** | `PartitionStrategy.java`, `KeyHashPartitionStrategy.java`, `RoundRobinPartitionStrategy.java` | `partition_strategy.py` | Strategy interface decoupling routing from `Topic`. `KeyHashPartitionStrategy` hashes UTF-8 key bytes with unsigned CRC-32 (`java.util.zip.CRC32` / `zlib.crc32`) modulo partition count so Java and Python assign identical partitions; `null`/`None` keys delegate to `RoundRobinPartitionStrategy`. |
| **Topic** | `Topic.java` | `topic.py` (`Topic`) | Owns a fixed-size, immutable sequence of `Partition` instances and a `PartitionStrategy`. Routes `publish` calls to the selected partition. |
| **Producer** | `Producer.java` | `producer.py` (`Producer`) | Thin facade bound to a `Broker`. Keeps publishing code decoupled from consumer groups and routing internals (Mediator pattern). |
| **Consumer** | `Consumer.java` | `consumer.py` (`Consumer`) | Observer callback interface (`getId`/`consumer_id`, `consume(message)`). |
| **Consumer Group** | `ConsumerGroup.java` | `consumer_group.py` (`ConsumerGroup`) | Coordinates competing consumers with round-robin selection and per-partition `nextOffset` tracking. Wraps `consume()` in `try/catch` (`try/except`) for fault isolation. |
| **Broker / Event Bus** | `Broker.java` | `broker.py` (`Broker`) | Central mediator managing topic lifecycle (`create`, `list`, `delete`), sequence IDs, injectable clock timestamps, synchronous fan-out across subscribed groups, and a resettable default singleton (`getInstance`/`resetInstance`, `get_instance`/`reset_instance`). |
| **Demo Entry Point** | `EventBusBrokerDemo.java` | `demo.py` | Exercises topic lifecycle, CRC-32 key routing, null-key round-robin, competing consumers, broadcast across groups, and retained backlog replay. |

### Note on Synchronous Dispatch in `v1-basic`

`v1-basic` intentionally dispatches messages synchronously on the publisher thread inside `Broker.publish()`. This keeps execution deterministic and lets unit tests run without sleeps or timing races. Decoupling publish from dispatch with an asynchronous executor is a `v2-extended` concern (see [Planned Evolution](#what-v2-extended-and-v3-optimized-would-add)).

## Worked Request Trace

Consider a 4-partition topic `"orders"` with two subscribed consumer groups:
- `billing-group` containing `billing-a` and `billing-b` (cursor at `2`, partition `1` next offset at `2`).
- `analytics-group` containing `analytics-1` (cursor at `2`, partition `1` next offset at `2`).

When `producer.publish("orders", "order-shipped:1001", "order-1001")` is called:

1. **Topic lookup & metadata:** `Broker.publish()` fetches `"orders"` from the topic registry, increments the atomic message sequence to produce `"msg-3"`, and reads `timestampMillis` from the injected clock.
2. **Partition selection (CRC-32):** `Topic.publish()` delegates to `KeyHashPartitionStrategy.selectPartition("order-1001", 4)`. The UTF-8 bytes of `"order-1001"` produce unsigned CRC-32 `230890041`, and `230890041 % 4 = 1`.
3. **Append to log:** `Partition(1).append(...)` acquires the partition write lock, assigns `offset = 2` (current log size), constructs the immutable `Message`, appends it to the log, and releases the partition lock.
4. **Fan-out across consumer groups:** `Broker.publish()` iterates over the subscribed groups on `"orders"` and calls `group.deliverPending(partition 1)`:
   - **`billing-group`:** Acquires its group lock, reads `partition.readFrom(2)` -> `[msg-3]`, picks `consumers[2 % 2]` -> `billing-a`, increments its cursor to `3`, advances partition `1`'s next offset to `3`, and invokes `billing-a.consume(msg-3)` inside a fault-isolating `try/catch`.
   - **`analytics-group`:** Acquires its group lock, reads `partition.readFrom(2)` -> `[msg-3]`, picks `analytics-1`, advances partition `1`'s next offset to `3`, and invokes `analytics-1.consume(msg-3)`.
5. **Return:** `Broker.publish()` returns the persisted `Message(partition=1, offset=2)` to the caller.

Because `Partition.append()` releases its lock before `ConsumerGroup.deliverPending()` acquires the group lock (which then calls `Partition.readFrom()`), the lock hierarchy is strictly `ConsumerGroup -> Partition`, preventing deadlocks under concurrent publishing.

## Complexity Notes

Let $T$ be the number of topics, $P$ the number of partitions in a topic, $G$ the number of consumer groups subscribed to a topic, $C$ the number of consumers in a group, $K$ the UTF-8 byte length of a routing key, and $M$ the total number of retained messages.

| Operation | Time Complexity | Space Complexity | Notes |
|---|---|---|---|
| `createTopic` / `deleteTopic` | $O(P)$ / $O(1)$ | $O(P)$ | Allocates $P$ empty partition logs on create; removes topic and group map on delete. |
| `listTopics` | $O(T \log T)$ | $O(T)$ | Copies and sorts active topic names for deterministic output. |
| `selectPartition` (CRC-32) | $O(K)$ ($O(1)$ for null key) | $O(K)$ | Computes CRC-32 over UTF-8 key bytes; round-robin fallback is $O(1)$. |
| `Partition.append` | $O(1)$ amortized | $O(1)$ per message | Appends to dynamic array under partition lock. |
| `Broker.publish` (v1 sync) | $O(K + G)$ | $O(1)$ | Appends once, then dispatches to one consumer per subscribed group. |
| `Broker.subscribe` (backlog) | $O(P + B)$ | $O(B)$ | Replays $B$ unread retained messages across all $P$ partitions for that group. |
| `Broker.unsubscribe` | $O(C)$ | $O(1)$ | Removes consumer by ID from the group's list while preserving group offsets. |
| Total broker memory | — | $O(T \cdot P + M + G \cdot C)$ | Unbounded in-memory retention in `v1-basic`. |

## How to Run the Demo and Tests

Run all commands from the repository root.

### Java (11+, no external libraries)

```bash
# Compile v1-basic into /tmp and run the demo
mkdir -p /tmp/event-bus-pubsub-broker-j
javac -d /tmp/event-bus-pubsub-broker-j 02-lld-projects/event-bus-pubsub-broker/java/v1-basic/*.java
java -cp /tmp/event-bus-pubsub-broker-j EventBusBrokerDemo

# Compile and run JUnit 5 tests (requires junit-platform-console-standalone.jar)
mkdir -p /tmp/event-bus-pubsub-broker-jt
javac -cp /path/to/junit-platform-console-standalone.jar:/tmp/event-bus-pubsub-broker-j \
  -d /tmp/event-bus-pubsub-broker-jt \
  02-lld-projects/event-bus-pubsub-broker/java/tests/*.java
java -jar /path/to/junit-platform-console-standalone.jar \
  --class-path /tmp/event-bus-pubsub-broker-j:/tmp/event-bus-pubsub-broker-jt \
  --scan-class-path
```

### Python (3.8+, standard library only)

```bash
# Run the demo
python3 02-lld-projects/event-bus-pubsub-broker/python/v1-basic/demo.py

# Run tests with unittest
python3 -m unittest discover 02-lld-projects/event-bus-pubsub-broker/python/tests -v

# Or run tests with pytest
python3 -m pytest -q -p no:cacheprovider 02-lld-projects/event-bus-pubsub-broker/python/tests
```

## What `v2-extended` and `v3-optimized` Would Add

- **`v2-extended` (Asynchronous Dispatch, Bounded Retention, Delivery Policies):**
  - Replace synchronous dispatch in `Broker.publish()` with a background `ExecutorService` (Java) / `ThreadPoolExecutor` (Python) and per-partition/per-group dispatch queues so slow consumers never block producers.
  - Add bounded partition capacity with configurable eviction or backpressure policies (drop-oldest, reject, or block) to address unbounded memory growth noted in [PITFALLS.md](./PITFALLS.md).
  - Introduce a `DeliveryStrategy` abstraction supporting at-most-once vs. at-least-once delivery with retries, acknowledgments, and dead-letter routing for persistently failing consumers.
- **`v3-optimized` (Scalable Partition Assignment, Observability, Pluggable Storage):**
  - Assign each partition exclusively to one active consumer per group with automatic rebalancing on join/leave, preserving strict per-partition ordering even under parallel async consumption.
  - Add consumer lag metrics, per-topic throughput counters, graceful broker shutdown/drain hooks, and a `StorageStrategy` interface for optional disk-backed or compacted logs.

## `v3-optimized`: Partitioned Topics, Cursor-Aware Bounded Queues

The v3 track (`java/v3-optimized/CursorSubscriptionBroker.java`, `python/v3-optimized/cursor_broker.py`) gives every subscriber its own cursor over a partitioned topic:

- **Partitioned topics.** Keyed messages hash to one partition so per-key ordering holds; keyless messages round-robin. Poll returns per-partition batches, and ordering is only guaranteed within a partition - the same contract Kafka exposes.
- **Per-subscriber cursors.** Each subscriber keeps an absolute next-to-read offset per partition (`subscribe(id, fromBeginning)` chooses the start). Polling advances the cursor (poll-commit), two subscribers read the same retained log independently, and a late subscriber can start from the retained base or from now.
- **Bounded queues with cursor-driven backpressure.** Because cursors are absolute offsets (not v1/v2's log indices), a full partition can evict its oldest message once every cursor has passed it. A publish that would drop a message some subscriber has not consumed is rejected instead, so the backpressure signal tracks the slowest subscriber rather than raw capacity - v2's reject-newest policy could not do this without re-keying offsets.
