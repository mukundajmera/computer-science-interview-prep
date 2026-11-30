# Stock Exchange Matching Engine - Follow-Up Questions

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): the LMAX-style single-threaded core, the Sequencer's strictly monotonic per-symbol IDs, deterministic hot-standby replication, fixed-point prices, and the snapshot/delta/replay market-data contract.

## Mid Level

1. **How do you handle a slow consumer of market data?**
   - If you are publishing UDP multicast, the network handles it. If using TCP, the OS buffer will fill, eventually blocking the publisher if not handled. The publisher must use non-blocking I/O, drop packets for slow consumers, or disconnect them to protect the matching engine.

2. **How do you perform end-of-day reconciliation?**
   - The persisted sequenced event log is replayed against a fresh engine instance to ensure the final state matches the primary engine's memory snapshot.

3. **What happens if the Sequencer goes down?**
   - The Sequencer is a single point of failure. It must be a highly available cluster (e.g., using Raft consensus) to elect a new leader and resume sequence ID generation without skipping or duplicating IDs.

4. **Why is the matching core single-threaded? Wouldn't two threads double throughput?**
   - *Direction: Two threads on one symbol's book need locks, and locks cost more than they buy: contention, context switches, and cache-line bouncing destroy the microsecond budget. One pinned thread with the book in CPU cache beats N contending threads. Scale comes from sharding symbols across cores/machines, not parallelizing one symbol.*

5. **Why fixed-point integers for prices?**
   - *Direction: Floating point cannot represent most decimal prices exactly, so accumulation and comparison drift - unacceptable when `18550` must mean exactly $185.50 in every component, every replay, every audit. Fixed-point `long` arithmetic is exact and faster.*

## Senior Level

6. **If the primary engine crashes immediately after matching an order but before sending the execution report, how does the standby know what to do?**
   - The standby is already processing the same input sequence. It will generate the exact same match and send the report.

7. **A subscriber detects a gap in market-data sequence numbers. Walk the recovery.**
   - *Direction: The subscriber buffers live deltas while fetching a snapshot anchored at `lastSequenceId`, drops deltas at or below it, then applies deltas verifying `incomingSeq == expectedSeq`. If the gap predates the replay ring buffer's range, it falls back to a fresh snapshot. The per-symbol strictly contiguous sequence IDs are what make gap DETECTION possible at all.*

8. **How does idempotency interact with the Sequencer?**
   - *Direction: Deduplication happens BEFORE sequencing. The gateway's `(clientId, clientOrderId)` map intercepts retries and returns the cached `ExecutionReport` with the original `orderId` and `sequenceId`. The Sequencer therefore only ever sees logically-new commands, which keeps its stream free of duplicate-driven state divergence between primary and standby.*

9. **How do you add a new symbol to a running exchange?**
   - *Direction: Symbols are the shard unit, so a new symbol is a new partition: assign it a matching core (or machine), start its sequence at 1, and advertise it through the market-data channels. No existing book is touched - symbol sharding makes this an operational task, not a migration.*

10. **Cancel-to-fill ratios and rate limits: why are they part of the design?**
    - *Direction: The matching core is a single thread - a scarce, shared resource. A participant flooding it with order/cancel churn can starve everyone else even without malicious intent. Per-session token buckets and cancel-to-fill ratio limits are capacity protection for the core, enforced at the gateway before sequencing.*

## Staff Level

11. **Determinism is doing all the HA work in this design. What exactly must be deterministic, and what can break it?**
    - *Direction: Given the same input sequence, primary and standby must produce bit-identical state transitions. That requires: one input source (the sequenced stream), no wall-clock reads in matching logic (use sequence time), no iteration-order dependence on hash structures for OUTPUT (the book's TreeMap ordering is deterministic; any HashMap use must not leak into output order), and pinned single-threaded execution. A hidden source of nondeterminism is a silent correctness bug that only appears on failover.*

12. **Why UDP multicast for market data but TCP for execution reports?**
    - *Direction: The two feeds have opposite reliability economics. Market data is high-rate, frequently superseded (a stale book level is worthless), and loss-tolerant because gap-replay exists - UDP multicast gives deterministic low-jitter fan-out. Execution reports are legally significant, per-participant, and must not be lost - TCP sessions with sequencing and retransmission. Choosing one protocol for both is the tell of an unconsidered design.*

13. **The exchange wants to add complex order types (iceberg, stop-loss). What changes?**
    - *Direction: Both are state extensions inside the deterministic core: iceberg adds a display-quantity refresh rule at the price level; stop-loss adds a trigger evaluation on each trade that emits a new sequenced command. The hard requirement is that the new logic stays deterministic and allocation-free on the hot path - the standby must reproduce trigger decisions exactly. This is why the DESIGN scopes them out but the architecture admits them.*

14. **Compare your failover to active-active matching. When would you want active-active?**
    - *Direction: Active-active means two engines matching the same symbol live, which requires either partitioning order flow (breaking price-time priority across flows) or distributed consensus per match (killing the latency budget). It is the named "rare" revisit trigger in the DESIGN's trade-off table - justified only when a symbol's throughput exceeds one core, which the 215K peak QPS does not approach.*

## Signals of a Strong Answer

- Distinguishes the three reliability domains: order entry (idempotent TCP sessions), matching (deterministic replay), market data (loss-tolerant multicast with gap recovery).
- Treats the Sequencer - not the engine - as the component whose HA needs the most thought.
- Reasons about microsecond budgets in terms of cache lines and allocations, not server counts.

## Beginner vs Staff

### Beginner
- Answers with infrastructure: more nodes, bigger queues, faster databases.
### Staff
- Answers with invariants: one sequence per symbol, deterministic transitions, idempotent entry - then shows which mechanism protects each invariant.
