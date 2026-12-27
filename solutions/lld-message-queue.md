# 🏆 Coach Answer: Message Queue — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute
Design an in-memory message queue where producers publish messages to topics split into partitions, and consumers read through consumer groups that track independent offsets per partition. The design scales from basic topic/partition publishing (`v1-basic`) to regex subscriptions and group offset tracking (`v2-extended`), and finally to dependency-ordered delivery and dead-letter handling (`v3-optimized`). In the worked example, two consumer groups reading a 2-partition `orders` topic with 4 published messages each observe all 4 messages independently. Disk persistence and cross-node replication are out of scope.

## Requirements to confirm
- **Functional:** Create topics with N partitions, publish messages (with optional partition routing), subscribe via exact topic names or regex patterns, track per-group offsets, and support `ack`/`nack`.
- **Functional (v3):** Enforce cross-group consumption ordering with a `SubscriberDAG` and move repeatedly failing messages to a Dead Letter Queue (DLQ) after a bounded `RetryPolicy` (such as `max_retries = 2`).
- **Non-functional:** Thread-safe concurrent publishing and polling, deterministic error handling (raising `ValueError` in Python or `IllegalArgumentException` in Java on missing topics), and extensible routing and retry strategies.

## Core design
`MessageQueueBroker` is the central orchestrator managing `Topic` instances, publishers, and per-topic `SubscriberDAG`s. Each `Topic` owns N `Partition`s implemented as thread-safe append-only queues or circular buffers storing `Message` payloads. Each `ConsumerGroup` maintains `committed_offsets`, `read_offsets`, `unacked_messages`, and `redelivery_offsets` per partition, enabling both point-to-point load balancing within a group and pub-sub broadcast across groups. On `poll`, a consumer checks `redelivery_offsets` first, verifies via `SubscriberDAG` that upstream dependent groups have already acked the message, and only then advances `read_offsets`. On `ack`, the broker commits the offset idempotently.

## Key trade-offs
- **In-memory partitions vs. append-only disk logs:** Keeping partitions in memory gives sub-millisecond latency without external dependencies, whereas production brokers like Kafka write replicated append-only disk logs to survive process crashes and avoid heap exhaustion.
- **Per-group offset maps vs. destructive single queue:** Storing `committed_offsets` per `ConsumerGroup` lets multiple groups consume the same topic independently, at the cost of retaining messages until all groups advance.
- **Bounded `RetryPolicy` + DLQ vs. infinite retries:** Capping retries (for example, `max_retries = 2`) prevents a poison message from blocking a partition forever, trading automatic eventual success for explicit DLQ inspection.

## Failure modes and follow-ups
- **Duplicate `ack` calls:** Evaluating `unacked_messages` makes a second `ack` for an already committed offset a safe no-op without corrupting offset state.
- **Consumer crash or explicit `nack`:** Un-acked offsets are rolled back from `unacked_messages` into `redelivery_offsets` so the next `poll` re-serves them before advancing.
- **Blocked downstream consumer in DAG:** If `groupB` depends on `groupA`, `groupB.poll()` returns empty until `groupA` acks the message; interviewers often push on cycle detection in the DAG and handling stalled upstream groups.

## Go deeper
- [Canonical Strong Answer](../02-lld-projects/message-queue/STRONG-ANSWER.md)
