# In-Memory Message Queue - Design

## Architecture
- **MessageQueueBroker**: Central hub managing topics and consumer groups.
- **Topic**: Contains multiple partitions.
- **Partition**: Manages an ordered list of messages and handles concurrent appends.
- **Producer**: Sends messages to the broker.
- **ConsumerGroup**: Manages offsets for a group of consumers and coordinates partition reads.
- **Consumer**: Polls messages from the broker for its group.
- **SubscriberDAG**: Manages dependencies between consumer groups for a given topic.

### How a message moves
1. `publish` looks up the topic. A topic that does not exist raises an error (`ValueError` in Python `broker.py`, `IllegalArgumentException` in Java `MessageQueueBroker.java`).
2. The topic picks a partition by a round-robin counter, so messages without a chosen partition spread evenly. The counter is guarded by a lock in Python (`topic.py` `counter_lock`) and is an `AtomicInteger` with `getAndIncrement` in Java v1, v2 and v3 (`Topic.java`), with no lock. Java also has `publishToPartition`, which throws `IllegalArgumentException` for a bad index. The Python v1 `Producer.send` takes only a topic and a message.
3. The partition appends the message under its own lock (a re-entrant lock in Python, a read-write lock in Java v1). The offset of a message is its list position.
4. A consumer finds topics whose names match its regex, reads at its group's offset for each partition, and moves the offset forward.

### Offsets worked example
The numbers are illustrative. A topic has 2 partitions. Group G has read nothing, so both offsets are 0. Partition 0 holds 3 messages. A poll in Python v1 reads one message from each partition per call, so after one `poll_and_commit` G's offset on partition 0 is 1. Another group H has its own offsets and still reads from 0.

### Version deltas (Python and Java file layout)
- v1: one offset per group, topic and partition. `poll` reads and does not commit, and `poll_and_commit` reads and commits in one step (Python v1 `consumer.py` and Java v1 `Consumer.java`). Retry uses a fixed delay.
- v2: consumers register in their group, and partitions are shared among them by sorted position. Reads are tracked as unacknowledged until `ack`, and `nack` puts the offset back for redelivery (Python v2 `consumer_group.py`).
- v3: wires a per-topic subscriber DAG into the broker, and the group consults it when it reads and acks (Python v3 `broker.py`, Java v3 `MessageQueueBroker.java`). The `SubscriberDAG` classes also exist in v1 and v2 (`subscriber_dag.py`, `SubscriberDAG.java`) but the broker, consumer and group there do not use them. v3 also adds a retry policy with exponential backoff capped at a maximum (Python v3 `retry_policy.py`).

### Failure handling
- `RetryPolicy.execute` tries `max_retries + 1` times in total, sleeps between attempts, and adds the message to the dead letter queue after the last failure (Python `retry_policy.py`, Java v1 `RetryPolicy.java`, where the queue is a `ConcurrentLinkedQueue`).
- `commit_offset` ignores a new offset that is not larger than the current one, so an offset never moves backward by commit (Python v1 `consumer_group.py`, Java v1 `ConsumerGroup.java`, which uses a compare-and-set loop).
- The regex match uses `re.match` in Python, which anchors at the start only. Java uses `matches()`, which must match the whole name. The same pattern can pick different topics in the two languages.

## Class Diagram (Mermaid)
```mermaid
classDiagram
    class Broker {
        +createTopic(name, partitions)
        +publish(topic, message)
        +poll(group, topic)
    }
    class Topic {
        +publish(message)
    }
    class Partition {
        +append(message)
        +read(offset)
    }
    Broker "1" *-- "*" Topic
    Topic "1" *-- "*" Partition
```

## Sequence Diagram
```mermaid
sequenceDiagram
    participant Producer
    participant Broker
    participant Consumer
    Producer->>Broker: publish(topic, msg)
    Broker-->>Producer: ack
    Consumer->>Broker: poll(topic, group)
    Broker-->>Consumer: msg
    Consumer->>Broker: commitOffset(group, topic, partition, offset)
```
## Cross-links
- [PROBLEM.md](./PROBLEM.md)
- [APPROACH.md](./APPROACH.md)
