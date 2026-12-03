# In-Memory Message Queue - Problem Statement

## Problem Statement

Design an in-memory message queue in which producers publish to topics split into partitions, and consumers read through consumer groups that track an offset per partition. The requirements add regex topic subscriptions, delivery ordering by a subscriber dependency DAG, and retry policies with dead letter queues. The sections below list the exact requirements.

## Functional Requirements
- **Topics**: Support publishing messages to specific topics.
- **Partitions**: Each topic can have multiple partitions for parallel processing.
- **Producers**: Publish messages to topics. They can optionally specify a partition.
- **Consumer Groups**: Consumers belong to consumer groups. A consumer group allows distributing messages among consumers (point-to-point) or broadcasting (pub-sub).
- **Per-Group Offset Tracking**: Maintain the last read message offset per partition per consumer group.
- **Regex Subscription**: Consumers/groups can subscribe to topics matching a regex pattern.
- **Subscriber Dependency DAG**: Order message delivery or processing among subscribers based on a dependency DAG.
- **Retry Policy & DLQ**: Configurable retry policies with dead letter queues for failed message processing.

### Worked example
The numbers are illustrative. Topic `orders` has 2 partitions and groups A and B both read it. Producers publish 4 messages. Both groups eventually see all 4, because each group keeps its own offsets. Within group A, a consumer sees a given message once.

### Out of scope
- Writing messages to disk or replicating them.
- Exactly-once delivery across restarts.
- Removing old messages from a partition.

### Edge cases to test
- Publishing to a topic that was never created must fail with an error, and not create the topic silently (Python v1 `broker.py` raises `ValueError`).
- Two groups reading the same topic must keep separate offsets, so one group's progress never hides messages from the other.
- A message that fails more times than the retry limit must end in the dead letter list and must not be retried again.

## Non-Functional Requirements
- **In-Memory**: The queue operates entirely in memory.
- **Concurrency**: Thread-safe operations for concurrent producers and consumers.
- **Performance**: High throughput and low latency.
- **Extensibility**: Easy to add new retry policies, routing strategies, etc.

## Constraints
- Memory is finite, but we assume it's sufficient for the lifetime of the application run.
- Real-time persistence is out of scope (can be added as follow-up).

## Clarifying Questions
- Q: What happens if a consumer fails to process a message?
  A: It goes into a retry mechanism and eventually to a DLQ.
- Q: How is partition assignment handled?
  A: For simplicity, a round-robin or hash-based routing is used.
- Q: What does Subscriber Dependency DAG mean?
  A: Certain subscribers (or consumer groups) must process a message before others can.

## Core Entities
- Message, Topic, Partition, Producer, Consumer, ConsumerGroup, Broker, SubscriberDAG.
