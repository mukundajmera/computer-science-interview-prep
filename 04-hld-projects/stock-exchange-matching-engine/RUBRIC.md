# Stock Exchange Matching Engine - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong) against the signals below, then apply the weights. A hire signal at senior level is a weighted score at or above 70% with no zero on Latency Optimization or High Availability.

## Scoring Dimensions

| Dimension | Weight | Strong signal |
|---|---|---|
| Domain Understanding | 20% | Correctly identifies price-time priority, limit vs market orders, and the need for L2 data. |
| Latency Optimization | 30% | Removes DB from critical path. Proposes single-threaded, in-memory matching. Mentions GC tuning, object pooling, or ring buffers. |
| High Availability | 25% | Uses a Sequencer/Event Sourcing pattern for deterministic active-standby failover instead of standard DB replication. |
| Data Structures | 15% | Uses optimal structures (`TreeMap` / `DoublyLinkedList` / `HashMap`) to achieve $O(1)$ matching and $O(1)$ cancellation. |
| System Communication | 10% | Understands UDP multicast for market data and reliable TCP/reliable messaging for execution reports. |

## What Weak vs Strong Looks Like

1. **Domain Understanding (20%)**
   - Weak: treats orders like generic queue messages; no notion of price-time priority or why FIFO within a price level matters.
   - Strong: states the matching rule precisely (best price first, FIFO within a level), knows market makers cancel most orders, and connects L2 depth and OHLCV to the market-data outputs.

2. **Latency Optimization (30%)**
   - Weak: keeps a database or cache hop in the matching path; hand-waves "it will be fast."
   - Strong: derives the architecture FROM the < 100µs budget: single-threaded in-memory core, lock-free ring buffers between stages, pre-allocated 64-byte cache-line-aligned order structs, CPU pinning, fixed-point prices. Knows a network hop alone costs more than the whole budget.

3. **High Availability (25%)**
   - Weak: "replicate the database" or "promote a backup" - seconds of failover, unclear state parity, possible double-matching.
   - Strong: event sourcing with a Sequencer; the standby consumes the identical command stream, so deterministic logic yields identical state and failover is instant with no loss. Notes the Sequencer itself needs consensus (Raft) for its own HA.

4. **Data Structures (15%)**
   - Weak: arrays or lists with $O(N)$ cancels; heaps without a cancel story.
   - Strong: `TreeMap` of price levels (buy DESC / sell ASC), `DoublyLinkedList` per level for FIFO, `HashMap` from order ID to node for $O(1)$ cancel - and can say which operation each structure optimizes.

5. **System Communication (10%)**
   - Weak: one protocol for everything, usually REST/JSON.
   - Strong: binary FIX-like sessions over persistent TCP for order entry (zero-copy, idempotent via `clientOrderId`), UDP multicast for market data with snapshot + gap-replay recovery, and can explain why the two feeds have opposite reliability needs.

## Performance bands

- **Strong Hire:** Candidate immediately recognizes this is not a CRUD application. Designs an in-memory sequencer-based architecture. Optimizes data structures for $O(1)$ access where required. Articulates how determinism solves the HA problem.
- **Hire:** Keeps the DB out of the critical path. Uses caching effectively. Understands price-time priority. May need minor hints on how to handle exact failover synchronization without distributed locks.
- **No Hire:** Attempts to build the matching engine using Postgres transactions or Redis locks. Relies on horizontal scaling of a single order book, leading to race conditions. Unaware of the latency implications of network hops during matching.

## Common Red Flags

- Proposes load-balancing one symbol's orders across multiple matchers.
- Uses `double` for prices.
- Has no answer for "what happens to in-flight orders on failover."
- Treats market data as a reliable per-subscriber stream that everyone must ack.

## Cross-links
- [Problem](./PROBLEM.md)
- [Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores 2 on Domain Understanding and Data Structures, loses Latency and HA.
### Staff
- Scores 2 across dimensions and extends into sequencer consensus, determinism hazards (wall-clock reads, iteration order), and participant-misbehavior containment.
