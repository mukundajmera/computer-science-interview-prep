# Market Alert Engine - Strong Answer

## Strategy
1.  Establish the basic `Tick` format.
2.  Design the rule evaluation core using the Composite pattern.
3.  Address the cooldown requirement with a thread-safe state map.
4.  Optimize the routing of ticks to rules by indexing.

## Key Considerations

**Say:** "To handle complex boolean expressions cleanly, I'll use the Composite design pattern. This means an `AndCondition` and a simple `PriceCondition` both implement the same `Condition` interface."

**Say:** "For the cooldown mechanism, it's stateful. We need to prevent alert floods. I will use a thread-safe structure like `ConcurrentHashMap` keyed by a combination of the rule ID and the symbol. We'll update the timestamp atomically to avoid race conditions when multiple ticks cross the threshold simultaneously."

**Say:** "I'll index rules by symbol so `processTick` only evaluates rules that can match. Per-tick cost then scales with rules on that symbol, not the whole rule set."

## Time-Boxed Plan (45 minutes)
- **0-10m**: Requirements and the two structural patterns (Composite for conditions, Observer for sinks).
- **10-25m**: Condition hierarchy plus `AlertRule`; evaluate one composite tree by hand.
- **25-35m**: `AlertEngine` with the symbol index and the atomic cooldown check-and-set.
- **35-45m**: Concurrency walkthrough, then the extension story (windows, backtesting, scale-out).

## Facts to Have on Call
- Conditions are pure functions of the tick; all mutable state lives in the engine's registries.
- The cooldown key is `ruleId + symbol`; the comparison uses the tick's timestamp so replays are deterministic.
- Symbol indexing is the same partition key a distributed version would use, which keeps the scale-out story consistent.

## Failure Mode to Volunteer
Two ticks for one symbol arrive on two threads at once. With a naive read-then-write cooldown, both read the stale timestamp and both alert. The fix is a single atomic check-and-set, and saying this before being asked is the strongest thirty seconds of the interview.

## Beginner vs Staff
A beginner lists patterns by name. A Staff candidate shows the one line where correctness lives (the atomic cooldown update), keeps conditions stateless by design, and can trace a single tick from ingestion to sink without hand-waving.

## Cross-links
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| Stateless condition trees | Windowed conditions need a different leaf type | Purity buys thread-safety for free. |
| Synchronous sinks | A slow sink stalls ingestion | Deterministic fixtures first; async dispatch is a named extension. |
| In-memory cooldowns | State lost on restart | Single-process scope; persistence belongs to the scale-out version. |

## What Not to Claim
- Do not promise exactly-once alerting across restarts; cooldown state is in memory and the design says so.
- Do not claim the composite tree handles time windows; it evaluates single ticks only.
- Do not call the symbol index a sharding solution; it is the same idea, at process scale.

## Closing Line
"Everything here is one process making three promises: correct boolean logic, no alert floods, and no races. The distributed version keeps the same rule model and moves only ingestion and state."
Keep every claim anchored to a class that exists in the v3 tree.
End by offering the extension menu and letting the interviewer pick the deep dive.
