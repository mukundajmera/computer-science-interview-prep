# In-Memory Event Bus - Problem Statement

Design and implement a publish-subscribe event bus that runs entirely inside one process. Publishers send events to topics; consumers organized into groups receive them with tracked offsets, retries, and a dead-letter path for repeated failures.

The exercise tests concurrency design: almost every operation races with another thread, so the data-structure and locking choices are the core of the interview.

## Functional Requirements
- **Topics & Partitions**: Support publishing events to specific topics. Each topic can have multiple partitions for parallel processing.
- **Publishers**: Publish events to topics deterministically per partition.
- **Consumer Groups**: Consumers belong to consumer groups. Distribute events among consumers (point-to-point) or broadcast (pub-sub).
- **Offset Tracking**: Maintain the exact last read event offset per partition per consumer group. Replay offsets must be deterministic per partition. Handler replay never masquerades as exactly-once external effects.
- **At-least-once delivery**: Ensure events are processed at least once, assuming consumer callbacks are idempotent.
- **Bounded Queues**: Bounded subscriber queues must define block/drop/reject behavior for backpressure. Concurrent subscribe/unsubscribe, handler failure, cancellation and shutdown do not leak threads or silently lose promised deliveries.
- **Retry Queues**: Support retry mechanism for failed event processing.
- **Dead-letter topics**: Events that fail repeatedly go to a dead-letter topic.

## Non-Functional Requirements
- **In-Memory**: Operates entirely in memory.
- **Concurrency**: Thread-safe operations using standard library constructs.
- **Performance**: High throughput and low latency.
- **Version Compatibility**: Implementations across v1-basic, v2-extended, and v3-optimized APIs with deterministic fixture inputs/expected outputs. No production/security promise is inferred.

## Clarifications Worth Asking Up Front
- Is delivery per group (each group sees every event) or per member (a group's members split the events)? Both are in scope: groups broadcast across groups, split within a group.
- What happens when a subscriber is slow? The bounded-queue policy (block/drop/reject) is the answer, and it must be explicit.
- Does an event acknowledged as failed come back? Yes, through the retry queue, a bounded number of times, then the DLQ.

## Explicitly Out of Scope
- Disk persistence: a restart loses everything; the design freely admits this.
- Distribution across nodes: no consensus, no network protocol.
- Exactly-once external effects: at-least-once plus idempotent handlers is the stated contract.

## Version Scope
- **v1-basic**: single-partition topics, publish and simple subscribe.
- **v2-extended**: multiple partitions per topic, consumer groups with `commitOffset`.
- **v3-optimized**: bounded subscriber queues with block/drop/reject, retry queues, dead-letter routing.

## End-to-End Scenario
A topic `orders` is created with two partitions. Publisher A sends events with keys that hash to partition 0; publisher B sends to partition 1.

Two consumer groups subscribe: `billing` and `analytics`. Each group sees every event, but the members inside a group split partitions between them.

The `billing` group's handler throws on one event. The event goes to that group's retry queue, is redelivered on the next polls, and after the retry budget is exhausted it lands in the DLQ for inspection while fresh events keep flowing.

## Assumptions to State
- All state lives in process memory; nothing survives a restart.
- Events are opaque payloads; ordering only matters within a partition.
- A single process hosts publishers, the bus, and consumers; threads stand in for independent actors.
- Deterministic fixtures fix the inputs and expected outputs, so version behavior is testable without real concurrency timing luck.

## How to Frame It in the Interview
Open by restating the delivery contract in one sentence: at-least-once, deterministic per partition, explicit backpressure.

Then draw the smallest object model that carries those promises and grow it by version, rather than presenting v3 all at once.
