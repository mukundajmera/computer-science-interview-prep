# Problem Statement: Distributed Partitioned Commit Log Broker

## Problem Statement

Design a distributed, partitioned, replicated commit log service (similar to Apache Kafka or Apache Pulsar). The system will serve as the central nervous system for asynchronous event-driven architectures, decoupling data production from data consumption across many downstream applications.

## Core Requirements

1. **High Ingress Rate:** Handle massive continuous data streams (5M events/sec ingress).
2. **Low Latency Delivery:** Provide millisecond end-to-end pub-to-sub latency for real-time consumers.
3. **Durable Storage:** Ensure events are persisted durably to disk and protected against single-node failures.
4. **Scalability:** Horizontally partitionable topics across many broker nodes to scale throughput beyond a single machine's capacity.
5. **Fault Tolerance:** Robustness against broker crashes and network partitions without data loss or prolonged unavailability.

## Usage Patterns

- Producers publish events in high volumes, often in micro-batches.
- Multiple independent consumer applications need to read the same streams at their own pace.
- Some consumers require strict ordering guarantees at the partition level.
- Consumers may crash and need to resume processing from their last committed checkpoint without missing events.

## Scale Target Considerations

- Thousands of topics, tens of thousands of partitions.
- Petabytes of retained historical data.
- 5M messages per second peak ingress rate.
- Read heavy: Each message might be read by 5-10 different consumer groups.

## Users and Scope
- Producers publish in micro-batches; many independent consumer groups (5-10 per message) pull the same stream at their own pace.
- Consumers own their read state (offsets), which is what lets one slow group lag without backpressuring the broker or other groups.

## Constraints
- Ordering is guaranteed only within a partition; a topic is partitioned precisely so throughput scales past one machine.
- Durability is configurable per producer: with `required_acks=-1`, the batch returns success only after all In-Sync Replicas have appended it; if the leader is down or min-ISR is unmet, the write errors rather than silently committing.

## Example scenarios
1. **Broker crash**: the metadata controller detects the failure and promotes new leaders for the affected partitions from the in-sync set; producers and consumers re-route via refreshed metadata.
2. **Slow consumer group**: one group falls behind and lags in its offset while the other groups keep pace; on recovery it resumes from its last committed checkpoint, replaying retained history.
3. **Network partition**: the ISR shrinks; writes continue while min-ISR is met and error cleanly when it is not, so no acknowledged event is lost.

## Related Links

- [Design](./DESIGN.md)
- [Approach](./APPROACH.md)
- [Comparison](./COMPARISON.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Kafka Theory](../../03-hld-concepts/kafka/THEORY.md)
- [Message Queues Theory](../../03-hld-concepts/message-queues/THEORY.md)
