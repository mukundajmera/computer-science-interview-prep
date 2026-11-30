# Stock Exchange Matching Engine - Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to [DESIGN.md](./DESIGN.md): a single-threaded in-memory matching core fed by a Sequencer over lock-free ring buffers, with a deterministic hot standby, pre-trade risk checks, and UDP multicast market data.

## 1. Using a Relational DB in the Critical Path
- **Signal:** Candidate designs an architecture where `PlaceOrder` executes a `BEGIN; SELECT FOR UPDATE; INSERT; COMMIT;` on a Postgres database.
- **Root Cause:** Defaulting to standard web-tier CRUD patterns.
- **Mitigation:** Explicitly state the latency constraint ($< 100\text{ }\mu\text{s}$). A database network hop alone takes 1-2ms. State must live in memory.

## 2. Horizontally Scaling a Single Ticker
- **Signal:** Candidate proposes load balancing AAPL orders across 5 matching instances to handle high QPS.
- **Root Cause:** Misunderstanding race conditions in financial matching.
- **Mitigation:** Explain that matching requires strict serialization. You cannot have two nodes matching AAPL simultaneously without complex, slow distributed locking. Scale by sharding tickers (e.g., AAPL on Server A, MSFT on Server B).

## 3. Poor Data Structure Choices
- **Signal:** Using an array or standard list to store orders, requiring $O(N)$ scans to find an order to cancel.
- **Root Cause:** Not anticipating the high volume of cancel requests from market makers.
- **Mitigation:** Use a `HashMap` alongside the tree to maintain $O(1)$ lookup for cancellations.

## 4. Floating Point Math
- **Signal:** Using `double` or `float` for prices and quantities.
- **Root Cause:** Lack of domain experience in financial engineering.
- **Mitigation:** Always use fixed-point integers (`long` in Java) representing the smallest fractional unit (e.g., pennies or hundredths of a penny).

## 5. Letting GC pauses into the matching core
- **Signal:** P99 latency spikes of several milliseconds appear on a design that averages microseconds; the spikes cluster around allocation-heavy bursts like the 215K QPS market open.
- **Root Cause:** Ordinary object churn - short-lived order objects, boxed primitives, string parsing - triggers stop-the-world garbage collection in a budget measured in microseconds.
- **Mitigation:** Pre-allocate order structs in object pools / ring buffers at startup (64-byte, cache-line aligned), use binary zero-copy deserialization, and keep the core allocation-free per order.

## 6. Treating failover as a database promotion problem
- **Signal:** Failover is "promote the replica" with seconds of downtime and a reconciliation step; during it, orders are lost or double-matched.
- **Root Cause:** Replicating state (the order book) instead of replicating inputs (the command stream). State copies lag; input replays do not.
- **Mitigation:** The Sequencer multicasts one ordered stream to primary AND hot standby. Deterministic logic means identical state, so failover is routing, not recovery.

## 7. Skipping the Sequencer's own availability story
- **Signal:** The elegant single-threaded design has one process assigning sequence IDs, and nobody asked what happens when IT dies.
- **Root Cause:** Solving HA for the matching core while leaving the Sequencer as a single point of failure.
- **Mitigation:** Run the Sequencer as a small consensus cluster (e.g., Raft) so a new leader resumes strictly monotonic, gapless, duplicate-free sequencing.

## 8. No idempotency on order entry
- **Signal:** A client retry after a network timeout places the same order twice; the participant is now twice as long as intended in a fast market.
- **Root Cause:** Order entry is not naturally idempotent - "buy 100 AAPL" twice is two real orders.
- **Mitigation:** Every command carries a participant-unique `clientOrderId`; the gateway keeps a `(clientId, clientOrderId)` map and returns the cached `ExecutionReport` on retry instead of re-sequencing.

## 9. Letting slow market-data consumers backpressure the engine
- **Signal:** One stuck TCP subscriber stalls the market-data publisher, and the outbound ring buffer fills toward the matching core.
- **Root Cause:** Treating market data fan-out like a reliable RPC where every consumer must keep up.
- **Mitigation:** UDP multicast for the live feed (slow consumers just lose packets), non-blocking I/O with drop/disconnect on lagging TCP sessions, and a snapshot + gap-replay API so lagging subscribers can recover deterministically.

## 10. Matching before risk checks - or checking risk too slowly
- **Signal:** Either orders match against unfunded accounts, or the pre-trade risk hop adds milliseconds and blows the round-trip budget.
- **Root Cause:** Bolting risk onto a database lookup after matching, or treating it as a remote service call per order.
- **Mitigation:** A dedicated pre-trade risk stage with in-memory balances that withholds funds BEFORE the Sequencer - fast enough to stay inside the < 10 ms round trip, early enough that matched orders are always funded.

## Quick Self-Check

- Nothing in the matching path touches network, disk, or a garbage collector.
- One symbol, one thread, one sequence - scale by sharding symbols, not by parallelizing one book.
- Failover is a routing change to a standby that is ALREADY in the same state.
- Every command is idempotent and every price is an integer.

## Beginner vs Staff

### Beginner
- Optimizes the average case and reaches for familiar infrastructure (databases, load balancers).
### Staff
- Optimizes the P99 tail and the failure case: GC behavior, sequencer HA, gapless failover, and participant-misbehavior containment (rate limits, cancel-to-fill ratios).
