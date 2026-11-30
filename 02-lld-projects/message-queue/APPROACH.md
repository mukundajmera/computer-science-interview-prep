# In-Memory Message Queue - Approach

## Decoupled Producer-Consumer Mechanics
The broker acts as an intermediary. Producers append messages to partitions in topics, and consumers poll messages from partitions.

## Partition Append-Only Log
Each partition is an append-only list of messages. This ensures fast writes and easy offset-based reads.

## Offset Commit Semantics
- At-least-once: Commit offset after successful processing.
- At-most-once: Commit offset before processing.
For this implementation, consumers commit offsets. The broker tracks offsets per consumer group.

## Topological Sort for Subscriber Dependency DAG
If subscribers have dependencies (e.g., A must process before B), we construct a DAG. A topological sort defines the execution order or a coordinator manages the dispatching based on dependencies resolving.

## Backoff Retry Algorithms
Retry policies dictate how many times and with what delay a message should be retried before moving to a DLQ.

## Key Decisions and Why
| Decision | Alternative rejected | Why |
| --- | --- | --- |
| Append-only partition log | Random-access message store | Appends are O(1) and offsets become stable addresses; deletion and compaction are policy, not mechanics. |
| Consumer-group offsets on the broker | Offsets kept by each consumer | A crashed consumer's replacement must resume where the group left off; that state has to outlive the consumer. |
| Commit-after-processing (at-least-once) | Commit-on-receive | Losing a message is worse than redelivering one; idempotent consumers absorb duplicates, gaps cannot be absorbed. |
| DAG validated at subscription time | Cycle detection at dispatch | A cyclic dependency can never make progress; rejecting it at creation is cheaper than deadlocking at runtime. |
| DLQ after bounded retries | Infinite retry | A poison pill blocks its partition forever; the DLQ quarantines it and lets the partition advance. |

## Step-by-Step Plan
1. Model `Message`, topic, and partition; the partition is a list whose append position is the offset.
2. Build `MessageQueueBroker` as the facade: create topics, append messages, register consumer groups.
3. Implement `ConsumerGroup` with `Assignment` (which consumer owns which partitions) and `ReadResult` (a poll's payload), tracking committed offsets per group.
4. Implement `Consumer` with in-flight tracking (the v3 `Consumer.InFlight`) so unprocessed messages can be retried or expired.
5. Add the subscriber DAG: validate acyclic at registration, dispatch in topological order.
6. Add retry policy with backoff and a DLQ destination after the retry budget is spent.

## Risks and Mitigations
- **Slow consumer stalls a partition**: isolate polling per consumer and cap in-flight messages; one laggard must not starve the group.
- **Redelivery storms**: backoff delays spread retries; the retry cap guarantees eventual escape to the DLQ.
- **Offset races on rebalance**: when assignment changes, in-flight messages can straddle two owners; committing offsets through the broker keeps the group's progress single-writer.
- **DAG dispatch latency**: long dependency chains serialize subscribers; keep the DAG shallow by design and say so.

## Trade-Offs to Name Up Front
- In-memory means fast and volatile: a broker restart loses everything, and saying so is worth more than pretending otherwise.
- Pull (polling) over push: consumers control their own rate, at the cost of poll latency and empty-poll overhead.
- Per-group offsets mean each group replays independently: one slow group never gates another, and every group pays its own lag.

## Invariants
- Offsets within a partition are contiguous and monotonic; an offset names exactly one message forever.
- A consumer group's committed offset never moves backwards.
- A message is either delivered, in-flight, retrying, or in the DLQ; it is never silently dropped.
- The subscriber graph is acyclic at all times, enforced at registration.
