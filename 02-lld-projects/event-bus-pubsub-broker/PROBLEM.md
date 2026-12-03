# Problem Statement: Event Bus / Pub-Sub Broker (Kafka Lite)

> **See also:** [In-Memory Event Bus](../in-memory-event-bus/PROBLEM.md) - this project is a Kafka-lite broker built around topic management and pub-sub decoupling; the sibling focuses on partitions and consumer-group delivery semantics.

## Objective
Design and implement an in-memory Event Bus / Publish-Subscribe Broker. The system should decouple message producers from message consumers using a topic-based messaging model.

## Functional Requirements
1. **Topic Management**: 
   - Create, list, and delete topics.
   - Topics should support multiple partitions for scalability.
2. **Publishing (Producers)**:
   - Publish messages to a specific topic.
   - Support publishing with keys to guarantee order within a partition.
3. **Subscribing (Consumers)**:
   - Subscribe to topics.
   - Support consumer groups where each message in a topic is delivered to only one consumer in a group (load balancing).
   - Support broadcast where multiple consumer groups each receive a copy of every message.
4. **Message Delivery**:
   - Deliver messages to active subscribers.
   - Ensure messages are not lost if consumers are temporarily unavailable (durability/retention, constrained by memory for this project).

## Non-Functional Requirements
1. **Concurrency and Thread Safety**:
   - The broker must handle concurrent publishing and consuming without race conditions or data corruption.
2. **Performance**:
   - High throughput and low latency for message routing.
3. **Extensibility**:
   - Easy to add new delivery guarantees, persistence mechanisms, or partitioning strategies.

## Scope and Users
Producers publish to named topics and never learn who consumes. Consumers subscribe through consumer groups. The operator creates, lists and deletes topics. Everything is in memory, so retention is limited by process memory (requirement 4).

## Constraints and Out of Scope
- Delivery semantics are a clarification to ask (see `APPROACH.md`): at-most-once, at-least-once or exactly-once.
- Disk persistence and multi-node coordination are not baseline scope; `APPROACH.md` names them as the way to evolve the design.

## Example Scenarios
- **Same key, same partition:** two messages published with the key `user-7` go to the same partition, so a consumer sees them in publish order.
- **Competing consumers:** a group has two consumers and a topic gets 10 messages; each message goes to exactly one of the two, so together they receive 10, not 20.
- **Broadcast:** two different groups subscribe to one topic; each group gets its own copy of all 10 messages.

## Example Use Cases
- A logging system where multiple services publish logs, and a single aggregator service consumes them to write to a database.
- A notification system where a user action triggers multiple distinct events (email notification, mobile push, in-app alert).
