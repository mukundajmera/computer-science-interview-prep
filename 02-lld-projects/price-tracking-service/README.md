
# Price Tracking Service LLD

Interview-focused LLD module with Java/Python parity and progressive versions.

## Files

- [PROBLEM](./PROBLEM.md)
- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md)

## Versions

- `java/v1-basic`, `java/v2-extended`, `java/v3-optimized`
- `python/v1-basic`, `python/v2-extended`, `python/v3-optimized`

## What This Module Covers

Recording product price ticks from multiple merchants, maintaining bounded per-product price history with retention, and alerting subscribers when prices cross configured thresholds, exactly once per crossing.

The core types you will meet in the code are `PriceCollector`, the subscription evaluator (`SubscriptionService` in Java, `PriceService` in Python), `PriceAlertSubscription`, and the `PriceHistoryStore` (a custom `RingBuffer` in v3).

## How to Study It

1. Read [PROBLEM](./PROBLEM.md) first: price tick ingestion, threshold alerting, and the version roadmap.
2. Read [APPROACH](./APPROACH.md) for the architectural stance: bounded history with retention and exactly-once alerting per crossing.
3. Read [DESIGN](./DESIGN.md) for the class-level structure: PriceCollector, the subscription evaluator, and the PriceHistoryStore.
4. Read [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) last, with the code open, tracing one price tick until an alert fires.
5. Compare that tick's path across v1, v2, and v3: the differences are the interview.

## Version Progression

- `v1-basic`: in-memory baseline with the core data structures and happy-path operations.
- `v2-extended`: abstraction boundaries, richer query flows, and safer state transitions.
- `v3-optimized`: distributed-friendly interfaces, thread-safe structures, and idempotency hooks.

## Interview Focus

Expect questions on one-alert-per-crossing semantics, dropping out-of-order ticks, deterministic testing via the injected Transport and Clock, and the v3 ring buffer's count-bounded memory.

## Key Invariants

- One alert per threshold crossing: re-polling a price still beyond the threshold does not re-alert.\n- Out-of-order ticks (older than the current max timestamp) are dropped to keep the timeline intact.\n- History is bounded: time-based retention in v2, count-bounded by the ring buffer in v3.\n- Tests are deterministic: Transport and Clock are injected, so no real network or waiting.

## Study Checklist

- [ ] Trace a price tick from  to history storage to alert evaluation.\n- [ ] Explain the crossing-detection logic and why it fires exactly once.\n- [ ] Compare v2's retention sweep with v3's  bound.\n- [ ] Show how the injected  and  make a failed poll testable.\n- [ ] Name what happens to a tick for an unknown product.

## What Interviewers Probe

- How do you guarantee exactly-once alerting across a long-lived subscription?
- Why drop out-of-order ticks instead of reordering them?
- What breaks first when merchants' poll latency spikes?
- When is a ring buffer better than a time-based purge?

## Common Mistakes

- Re-alerting on every poll while the price stays past the threshold (must be per crossing).
- Accepting out-of-order ticks, which corrupts min/max history.
- Unbounded history growth in v1/v2 under high tick volume.
- Testing against real time or real HTTP instead of the injected Clock and Transport.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
