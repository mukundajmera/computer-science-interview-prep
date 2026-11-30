# Stock Exchange Matching Engine - Strong Answer

## Example Communication

> **Say:** "Given the ultra-low latency requirement of under 100 microseconds, we cannot use a traditional database or distributed locking in the critical path. Every network hop or disk I/O will violate our SLA. Therefore, the core matching engine must be a single-threaded process running entirely in-memory."

> **Say:** "To achieve High Availability without distributed locks, we will use an Event Sourcing pattern with a Sequencer. The Sequencer assigns a strict monotonic ID to every inbound order. Since our matching logic is deterministic, we can run a Hot Standby node that processes this exact same sequence. If the Primary fails, the Standby is already at the exact same state and can take over instantly."

> **Say:** "For the Limit Order Book data structure, we need to optimize for three operations: adding an order, matching an order at the top of the book, and cancelling an order. I'll use a `TreeMap` to maintain sorted price levels, which gives $O(\log N)$ insertion. Each price level will hold a `DoublyLinkedList` of orders for $O(1)$ FIFO matching. Finally, a `HashMap` mapping Order IDs to the linked list nodes allows $O(1)$ cancellations, which is critical since market makers cancel the vast majority of their orders."

> **Say:** "To avoid Java Garbage Collection pauses, which can cause latency spikes of several milliseconds, we will pre-allocate all order objects in a Ring Buffer or Object Pool at startup. We'll use fixed-point integers for all monetary values to prevent floating-point precision loss."

## The Full Pipeline, Narrated

> **Say:** "An order arrives at the FIX Gateway over a persistent TCP session with a binary protocol - no JSON parsing on this path. The gateway validates it, checks idempotency against the client's `clientOrderId` map, and applies per-session rate limits. Next, the pre-trade risk engine verifies and withholds funds from an in-memory balance cache. Only then does the Sequencer stamp the command with the next strictly monotonic sequence ID for that symbol and multicast it into the ring buffers. The matching core - one pinned thread, book entirely in cache - executes price-time priority and emits fills to the outbound buffer, where the Market Data Publisher and the async Persister consume them. Matching never waits on either."

## The HA Story in One Breath

> **Say:** "$State(N) = State(N-1) + Event(N)$. The standby consumes the identical sequenced stream, so at any sequence ID it holds bit-identical book state. If the primary dies mid-match, the standby has either already made the same match or will make it next - the execution report goes out either way. Failover is a routing change, measured in milliseconds, with zero order loss and zero double-matching. The Sequencer itself runs as a small consensus cluster so its IDs never skip or duplicate."

## The Two Reliability Domains

> **Say:** "Order entry and market data need opposite things. Execution reports are legally significant and per-participant, so they ride reliable TCP sessions with idempotent retries. Market data is high-rate, instantly superseded, and loss-tolerant, so it rides UDP multicast; subscribers detect gaps from the contiguous sequence IDs and repair via snapshot plus gap-replay. Conflating the two - one protocol for both - is the design smell I watch for."

## Sizing, Out Loud

> **Say:** "1B orders over 6.5 trading hours is about 43,000 QPS average, 215,000 at the market-open burst - within one modern core's lock-free throughput. One hundred symbols at under 10 MB per book is under a gigabyte of state, so the entire book lives in locked physical RAM, with the hot price levels in L2/L3 cache. The numbers say this is a single-machine-per-symbol problem, which is exactly why the design can afford to be single-threaded."

## What I Would Defer

> **Say:** "Complex order types - iceberg, stop-loss - are scoped out, and the architecture admits them later only if their logic stays deterministic and allocation-free on the hot path. The crypto-exchange variant changes the edge (retail WebSocket scale, wallet settlement) but not the core. A dark pool is this design minus the market-data publisher."

## Probes to Invite

- "Why not two threads per symbol?" - locks and cache coherence cost more than the second core buys; shard by symbol instead.
- "What if a participant floods cancels?" - per-session token buckets and cancel-to-fill ratio limits enforced before sequencing; the single thread is shared infrastructure.
- "How do you reconcile end-of-day?" - replay the persisted sequenced log into a fresh engine and diff the final state against the primary's snapshot.
- "Where is the 10x bottleneck?" - a single symbol exceeding one core's throughput; that is the only door back to active-active, and it is expensive.


## The Matching Rule, Stated Precisely

> **Say:** "Matching is price-time priority: the best price executes first, and within one price level, orders execute in arrival order - FIFO. The Sequencer's monotonic IDs ARE the arrival order, which is why the matching core never needs a clock: sequence order is time order, and that is also what keeps the standby's decisions identical."

## Numbers an Interviewer Might Probe

- Why 43K/215K QPS fits one core: a lock-free in-memory match is a handful of pointer operations on cached memory, so a single thread sustains well past the peak.
- Why < 1 GB of state matters: the whole book set fits in locked RAM, and the hot levels fit in L2/L3 - the 'database' is faster than any database.
- Why 64-byte order structs: one cache line per order, pre-allocated - no GC pressure, no false sharing between adjacent slots in the ring buffer.

## Failure Stories to Tell Proactively

> **Say:** "Primary dies mid-session: the standby continues from the same sequence with identical state; clients reconnect and their `clientOrderId` dedup map protects them from resubmission duplicates. Sequencer dies: its consensus group elects a new leader that resumes the contiguous numbering. Persister lags: nothing in the critical path notices - journaling is asynchronous by design, and the sequenced stream is the source of truth it catches up to."

## Signals This Answer Is Landing

- The interviewer stops probing scale: the estimation already showed one core suffices per symbol.
- Follow-ups move to failover and determinism, which are the prepared deep dives.
- Nobody asks 'where is the database' twice - persistence was placed asynchronously on purpose.

## Beginner vs Staff

### Beginner
> **Say:** "We put the orders in a database table and match them with a cron job or a queue consumer."

### Staff
> **Say:** "The design is one invariant - a strictly ordered command stream per symbol - plus a deterministic state machine consuming it. Latency, failover, recovery, and even market-data repair all fall out of that single decision; the rest is mechanical sympathy for the hardware it runs on."

## Closing Line

> **Say:** "Everything here - the sequencer, the standby, the replayable market data, the end-of-day reconciliation - is one idea repeated: an ordered log of commands and a deterministic machine that replays it. Once that is in place, microsecond matching is a hardware problem, not a distributed-systems problem."
