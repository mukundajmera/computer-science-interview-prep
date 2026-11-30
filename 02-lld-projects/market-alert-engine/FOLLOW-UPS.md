# Market Alert Engine - Follow-Up Questions

## Follow-up questions

1.  **How would you handle historical data backtesting?**
    - Ensure the engine can process ticks based on the tick's timestamp, not the system's current clock time, allowing for simulated replays.
    - *Expected direction:* every time comparison (including the cooldown check) must read `tick.timestamp`, never `now()`; then a recorded feed replays deterministically.

2.  **How would you scale this to millions of rules and high tick volumes?**
    - Partition the data streams by symbol and route to specific worker nodes (e.g., using Kafka partitions). Each worker evaluates rules only for its assigned symbols.
    - *Expected direction:* the existing `rulesBySymbol` index is already the partitioning scheme; each worker becomes one symbol-shard's `AlertEngine`.

3.  **How would you handle conditions that depend on a window of time (e.g., "Price dropped 10% in the last 5 minutes")?**
    - Introduce stateful conditions that maintain sliding windows or use a stream processing framework (like Flink) to aggregate ticks before evaluation.
    - *Expected direction:* the leaf condition becomes stateful (a ring buffer of recent ticks), which breaks the "conditions are pure" invariant; say so and contain the state inside the leaf.

## Mid vs Senior vs Staff
- **Mid** questions probe mechanics: backtesting, scaling by symbol, windowed conditions.
- **Senior** questions probe invariants: what breaks when conditions become stateful, or when sinks go asynchronous.
- **Staff** questions probe boundaries: cross-symbol rules, dynamic rule updates, and exactly which guarantees survive a crash.

## Variants and extensions
- **Cross-Symbol Rules:** E.g., "Alert if AAPL price > GOOGL price". This breaks the symbol-indexing optimization and requires evaluating a joined state.
  - *Expected direction:* keep the index for single-symbol rules and add a separate joined-state path; do not abandon the index for the common case.
- **Dynamic Rule Modification:** Allowing users to update conditions or cooldowns on the fly without restarting the engine.
  - *Expected direction:* swap rule objects atomically (copy-on-write list per symbol) so in-flight ticks see one consistent rule set.

## Interviewer probes to prepare
- "What if the same rule applies to all tech stocks instead of just one symbol?"
  - *Direction:* group subscription: register the rule under each symbol or add a symbol-group layer; discuss index-fan-out cost.
- "Can you show me where the race condition might occur if two threads process ticks for the same symbol at the exact same millisecond?"
  - *Direction:* the cooldown check-then-update; both threads read the stale timestamp and both dispatch unless the update is atomic.
- "How do you ensure your composite condition tree doesn't cause a stack overflow during evaluation?"
  - *Direction:* bound tree depth at construction, or convert deep recursion to an explicit stack evaluation.

## Probes Worth Volunteering
- Sink failure isolation: a throwing sink must not break evaluation of the remaining rules for the tick.
- Clock discipline: replayed historical ticks versus wall-clock cooldowns is where backtesting silently lies.

## Beginner vs Staff
A beginner answers each question in isolation. A Staff candidate connects them: backtesting, windowed conditions, and crash recovery are all the same question, which is where time and state live in the design.

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design](./DESIGN.md)

## How to Run the Discussion
Pick the extension the interviewer leans toward and trace it through the existing classes rather than sketching a new system on the side.

Every good answer here names which invariant it trades away: purity of conditions, determinism of replay, or the symbol-index cost model.
Depth on one extension beats breadth across all of them.
Rehearse the race-condition probe aloud; it is the one that decides the round.
