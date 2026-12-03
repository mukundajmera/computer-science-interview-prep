# Price Tracking Service - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies price event shape, history windows, subscription thresholds, dispatch guarantees, and read views |
| Event and history modeling | 25% | Separates latest price, historical records, mutation intents, and query snapshots |
| Alert correctness | 25% | Triggers threshold dispatch from validated price changes without duplicate or missed notifications |
| Storage boundaries | 20% | Uses collector, history store, subscription service, and dispatcher contracts cleanly |
| Extensibility and communication | 15% | Explains v1 to v3 progression, idempotency, and distributed repository tradeoffs without overbuilding v1 |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: starts coding a price map. Solid: asks about history windows, alert semantics, and duplicate handling. Strong: pins down the shipped contracts - one alert per crossing, out-of-order ticks dropped, retention and window bounds - with a version and language named for each.
- **Event and history modeling.** Weak: one `latestPrice` field. Solid: separates tick, history store, subscription, and dispatcher, as v2 does. Strong: adds v3's ring-buffer statistics (current, moving average over a 1000-tick window, all-time low) and can compute one by hand, e.g. ticks 100, 200, 300 cents give running sum 600 and average 200.
- **Alert correctness.** Weak: notifies on every poll. Solid: uses the `alertState` once-per-crossing pattern shipped in Java v2 and Python v2/v3 (Java v3 has no alert code). Strong: also spots that this code marks state true without checking `dispatch`'s result, and designs the retry or outbox that fixes it.
- **Storage boundaries.** Weak: one procedural class. Solid: keeps collector, store, subscription service, and dispatcher behind interfaces, including the injected `Clock` both languages use. Strong: explains Java v3's bloom pre-check plus exact scan and why no false drop is possible there, and that Python v3 dedups only against the last tick.
- **Extensibility and communication.** Weak: "add Redis later." Solid: walks v1 to v3 as progressive hardening. Strong: names what each version actually changed - v2 added subscriptions, retention, and the dispatcher in both languages; v3 added the ring-buffer store with windowed statistics in both languages, and Java v3 ships only that store, with no alert code.

## Performance bands
- `1/5`: simple key/value price map with no history, subscription, or retry story.
- `3/5`: working in-memory collector with history queries and basic alert dispatch boundaries.
- `5/5`: event-driven price flow with bounded history reads, idempotent writes, and explicit alert delivery semantics.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
