# Approach: Stock Exchange Matching Engine

## Strategic Framing

Designing an exchange matching engine fundamentally tests a candidate's understanding of **extreme latency optimization** and **deterministic state machines**.

Unlike typical web services where stateless horizontal scaling is the answer, a matching engine for a specific stock (e.g., AAPL) must be strictly serialized to prevent race conditions. The approach must pivot from "distributed databases" to "in-memory, lock-free, mechanical sympathy."

### Key Themes to Address

1. **The Critical Path:** Network I/O and disk I/O must be removed from the order matching flow.
2. **Determinism:** How sequence IDs enable perfect active-passive replication without distributed locking.
3. **Data Structures:** Why `TreeMap` + `DoublyLinkedList` + `HashMap` is the optimal combination for limit order books.

## Architectural Patterns

### The LMAX Disruptor Pattern
A recognized standard for high-performance financial systems.
- Employs lock-free ring buffers.
- Separates network I/O, journaling, and business logic into different pipeline stages running on pinned CPU cores.

### Event Sourcing
- The matching core does not read from a database. It builds its state purely from an ordered stream of incoming commands (orders/cancels).

## Execution Strategy

1. **Establish constraints early:** Acknowledge that 100µs latency precludes database writes in the critical path.
2. **Define the Data Structures:** Immediately write out the `TreeMap` and `DoublyLinkedList` structures. This proves deep understanding of price-time priority.
3. **Trace the flow:** Walk through a limit order arriving, getting sequenced, matching against the opposite book, generating a fill, and emitting market data.

## Interview Flow (45 Minutes)

| Phase | Time | Expected Outcome |
|:---|:---|:-----|
| Requirements | 5 min | Price-time priority, < 100µs P99, 43K/215K QPS |
| Estimates | 5 min | Book fits in RAM (< 1 GB for 100 symbols) |
| Contracts | 8 min | Order entry, idempotency, sequence IDs, reject codes |
| Architecture | 12 min | Pipeline stages + sequencer + standby |
| Deep dives | 10 min | Deterministic failover + latency mechanics |
| Wrap-up | 5 min | Trade-offs, variants (crypto, dark pool) |

## The Order That Builds Itself

1. **Anchor on the latency number.** < 100µs P99 on the matching core is 100x smaller than a database round trip. That single fact eliminates most default architectures - say so explicitly, then build from what survives.
2. **Define the matching rule before the machinery.** Price-time priority: best price first, FIFO within a level. Everything downstream (data structures, sequencing) exists to make that rule fast and reproducible.
3. **Draw the pipeline in stages.** FIX/API Gateway -> Pre-Trade Risk (in-memory balance checks, withhold funds) -> Sequencer (monotonic per-symbol IDs) -> Matching Core (single thread) -> outbound ring buffer -> Market Data Publisher + Persister. Each stage is pinned and communicates through lock-free ring buffers.
4. **Handle HA with the determinism argument.** The standby consumes the same sequenced stream; identical inputs plus deterministic logic means identical state. Failover is routing, not recovery.
5. **Close the loop on participants.** Idempotency via `clientOrderId`, per-session rate limits and cancel-to-fill ratios - the single-threaded core is a shared resource that needs protection from its own users.

## Deep Dives to Prepare

- **Why one thread wins:** locks, context switches, and cache-line bouncing cost more than parallelism buys at this budget; scale by sharding symbols, not by splitting one book.
- **Gap recovery:** subscribers detect gaps via contiguous sequence IDs, replay the missing range, or re-snapshot - determinism is also the market-data recovery story.
- **Memory layout:** < 10 MB per symbol means the whole book lives in CPU cache; 64-byte pre-allocated order structs avoid GC pauses and false sharing.

## Where Candidates Lose the Thread

- Designing for average latency and forgetting P99 - GC pauses and lock contention are tail phenomena.
- Solving HA with infrastructure (database replication) instead of with determinism.
- Forgetting that order ENTRY (sessions, idempotency, risk) is a different reliability problem than market DATA (loss-tolerant fan-out).

## Beginner vs Staff

### Beginner
- Starts drawing boxes and picking technologies.
### Staff
- Starts from the two numbers (100µs, 1B orders/day), eliminates what cannot fit, and lets the constraints dictate each stage of the pipeline.
