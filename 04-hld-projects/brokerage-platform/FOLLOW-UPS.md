# Brokerage Platform — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 2M ticks/sec market data, 10K order attempts/sec at market open, <1ms pre-trade risk budget, <50ms order reads.)

## Mid level

1. **Why are market data and orders on separate pipelines?**
   - **Expected direction:** The rates differ by 200x and the correctness needs are opposite: 2M ticks/sec is loss-tolerant fanout (a missed tick is replaced by the next one), while every order is a strictly sequenced, risk-checked, auditable command. One pipeline would force the expensive guarantee onto the cheap data or the cheap guarantee onto the expensive data.
   - **Probe:** "Why UDP multicast for ticks?" (Fanout economics at 2M msgs/sec; TCP retransmission semantics actively hurt a stream where only the newest value matters.)

2. **What happens inside the <1ms pre-trade risk check?**
   - **Expected direction:** In-memory checks only: margin/buying-power lookup, price collars, position limits, and the per-user rate limiter. Anything requiring a network hop blows the budget, which is why account risk state is replicated into the risk engine's memory and updated by the order-event stream.

3. **How do you detect stale client views?**
   - **Expected direction:** Use monotonic sequence IDs and replay-on-reconnect behavior. Every market-data and order-event stream carries a sequence; a client that reconnects with a gap requests replay from its last seen ID instead of silently showing stale quotes.

## Senior level

1. **How do you support multiple exchanges?**
   - **Expected direction:** Introduce exchange routing policy per symbol and health-aware failover with deterministic retries. The adapter layer hides exchange-specific protocols; routing respects Reg NMS best-execution obligations, and a retry must never double-submit - exchange-assigned IDs make retries dedupe-able.

2. **How do you keep quote fanout cost under control?**
   - **Expected direction:** Aggregate subscriptions by symbol, compress updates, and apply adaptive sampling for inactive clients. Most clients watch few symbols most of the time; per-client subscription sets beat broadcast-everything long before bandwidth runs out.

3. **How do you handle cancel/replace flows?**
   - **Expected direction:** Model cancel/replace as atomic workflow with command IDs and conflict checks. The race to defeat: the original order fills while the replace is in flight - the replace must fail cleanly against the fill event, not resurrect a filled order.

4. **What changes for after-hours trading?**
   - **Expected direction:** Add session-aware validation and execution policies by market phase: wider collars, limit-only orders, different liquidity assumptions, and phase transitions applied to every open order at the bell.

## Staff level

1. **How do you improve resilience during exchange outage?**
   - **Expected direction:** Enable circuit breakers, queue gating, and explicit user status for impacted symbols/orders. Orders for the dead venue park visibly (never silently); market data marks symbols stale; and recovery replays the exchange's own event log to reconcile before reopening the gate.

2. **Walk through T+1 settlement reconciliation.**
   - **Expected direction:** The clearing house's settlement records are the authority. Match them against the local order-event log by execution ID; classify differences (missing locally, missing at clearing, amount/quantity mismatch); drive corrections from clearing evidence. The 4-events-per-order log (~2.9 TB/year) exists precisely so every claim can be replayed and proven.

3. **A "meme stock" event spikes volume 100x. What breaks first, and what must not break?**
   - **Expected direction:** First to bend: quote fanout and market-data aggregation (scale elastically, sample inactive clients). Must not bend: the order path's correctness - risk checks stay in-memory and under budget, the rate limiter sheds load rather than queueing it, and backpressure is explicit to the client. An order accepted under overload must still be exactly-once.
   - **Probe:** "Why not just queue all orders and drain slowly?" (Queued market orders execute at stale prices; explicit rejection with a retryable status is more honest than silent delay.)

4. **Where does co-location actually matter in this design?**
   - **Expected direction:** Only the exchange-facing edge (market-data ingestion and order gateways) benefits from Carteret/Mahwah-class proximity; the user-facing API tier, risk state replication, and reconciliation workloads live wherever the users and data gravity are. Co-locating everything is a cost with no return.

## Variants and extensions

- **Options/derivatives:** adds multi-leg orders (atomic all-legs-or-none), Greeks-based risk checks inside the same <1ms budget, and far wider market-data fanout per underlying.
- **Crypto trading:** 24/7 sessions remove the market-open burst shape but add weekend "meme" spikes; settlement is near-instant on-chain, so reconciliation moves from T+1 batches to continuous streaming.
- **Fractional shares:** orders become quantity-precision problems - ledger amounts need decimal share precision and corporate-action handling.

## Interviewer probes to prepare

- "An order times out at the exchange gateway. Is it filled?" (Unknown until evidence: query the exchange, reconcile; never assume either way - same timeout-means-unknown rule as payment gateways.)
- "The risk engine's in-memory buying-power state is stale. What is the failure mode?" (It may accept an order the account cannot fund; the order-event stream keeps it converged, and the ledger at settlement catches any residual breach - but the design goal is making the staleness window milliseconds, not seconds.)
- "Why 20% of order attempts rejected?" (Insufficient funds, risk failures, collar violations - the pipeline must be sized for attempts, not just fills, because rejection is load too.)

## Beginner vs Staff

### Beginner
- Answers with exchange features.
### Staff
- Answers from the evidence model and the latency budgets, and knows which failures are recoverable (ticks) and which are never acceptable (orders).
