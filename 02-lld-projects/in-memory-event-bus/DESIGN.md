# In-Memory Event Bus - Design

## Architecture
- **EventBus**: Central manager for topics and routing.
- **Topic**: Contains one or more partitions.
- **Partition**: Thread-safe event store maintaining a deterministic, ordered sequence of events.
- **ConsumerGroup**: Tracks offsets per partition for its members.

## Components and Data Model

`Partition` keeps an append-only list under its own lock. `append` returns the offset, so the first event is offset 0. `Topic.publish(event, partition_key)` picks a partition from the key. `EventBus` keeps topics, per-group offsets, retry queues, retry counts and dead-letter lists, keyed by group and topic. In v3 Python (`in_memory_event_bus.py`) a `Subscriber` wraps a bounded `queue.Queue` and a worker thread.

## Worked Example

Two partitions and `partition_key = 5` place the event in partition 5 modulo 2 = 1. `Topic.publish` uses `abs(partition_key) % number_of_partitions`, so a negative key still maps to a valid partition. The same key always lands in the same partition, which keeps per-key order. A group that polls partition 1 reads offset 0, and `commit_offset(group, topic, 1, 1)` moves it to 1. A later commit of 0 does nothing because the stored value is `max(current, offset)`, so offsets never rewind.

## Failure Handling in the v3 Code

- `poll` returns a retry-queue item first, before reading the partition (`poll`).
- `fail_event` counts failures per event. Up to the third failure the event goes back to the retry queue; on the fourth (`count > 3`) it goes to the group's dead-letter list and leaves the retry queue.
- A full queue is handled by the policy: `BLOCK` waits, `DROP` discards, `REJECT` raises `RuntimeError("Queue is full")`.
- The subscriber worker catches any handler exception and carries on, so a failing push handler does not stop the loop. It does not retry on its own; the retry path is the `fail_event` call.

### Replay

`poll` reads the event at the group's committed offset but does not move the offset. Only `commit_offset` advances it, so an event polled but never committed is read again on the next poll. That is the at-least-once behaviour in `PROBLEM.md`, and it is why handlers must be idempotent.

## Trade-offs

A lock per partition keeps different partitions parallel, while a single bus lock guards the group state. That is simple, but a hot bus lock can limit the throughput of `poll` and `commit_offset`.

## Class Diagram (Mermaid)
```mermaid
classDiagram
    class EventBus {
        +createTopic(name, partitions)
        +publish(topic, event)
        +subscribe(topic, group, callback)
        +unsubscribe(topic, group)
        +poll(group, topic)
    }
    class Topic {
        +publish(event)
    }
    class Partition {
        +append(event)
        +read(offset)
    }
    class ConsumerGroup {
        +commitOffset(partition, offset)
        +getOffset(partition)
    }
    EventBus "1" *-- "*" Topic
    EventBus "1" *-- "*" ConsumerGroup
    Topic "1" *-- "*" Partition
```

## Sequence Diagram
```mermaid
sequenceDiagram
    participant Publisher
    participant EventBus
    participant Consumer
    Publisher->>EventBus: publish(topic, event)
    EventBus-->>Publisher: ack
    Consumer->>EventBus: poll(topic, group)
    EventBus-->>Consumer: event
    Consumer->>EventBus: commitOffset(group, topic, partition, offset)
```

## Versioned Behavior Contracts
- **v1-basic**: Core `publish(topic, event)` and simple subscription. No advanced concurrency limits.
- **v2-extended**: Multi-partition, Consumer Groups (`commitOffset`).
- **v3-optimized**: Bounded queues (block/drop/reject on publish/poll), Retry/DLQ routing.
