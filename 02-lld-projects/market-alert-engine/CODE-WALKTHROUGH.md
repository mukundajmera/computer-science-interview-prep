# Market Alert Engine - Code Walkthrough

## Class Map (v3-optimized, Java)
- `AlertEngine`: the coordinator. `addRule(AlertRule)` registers; `processTick(Tick)` evaluates and dispatches; `stop()` shuts the engine down.
- `AlertRule(String ruleId, String symbol, Condition condition, long cooldownMs, List<Sink> sinks)`: immutable bundle with getters only.
- `Condition` interface with `PriceCondition`, `VolumeCondition`, `AndCondition`, `OrCondition`, `NotCondition` implementations.
- `Sink` interface with `send(AlertRule, Tick)`; `ConsoleSink` is the demo implementation.

## 1. Tick Representation
A simple immutable data class holding the market data.

## 2. Condition Evaluation (Composite Pattern)
The `Condition` interface has a single method: `evaluate(Tick)`.
- `PriceCondition` and `VolumeCondition` compare the tick's price or volume against a configured threshold.
- `AndCondition`, `OrCondition`, and `NotCondition` compose other conditions to form complex logical expressions.
- Evaluation is a pure function of the tick: conditions hold no mutable state, which keeps the tree safe to share across threads.

## 3. Alert Rules and Sinks
An `AlertRule` encapsulates the condition, the target symbol, the desired cooldown period, and the output `Sink`s.
Sinks implement the `send` method to route notifications (e.g., `ConsoleSink`).

## 4. The Alert Engine
The `AlertEngine` coordinates the workflow:
- **Registration**: Rules are indexed by symbol for O(1) retrieval during tick processing.
- **Tick Processing**: When a tick arrives, the engine retrieves all rules for that symbol.
- **Evaluation and Cooldown**: It evaluates each rule's condition. If true, it checks the cooldown map using a compound key (`ruleId + symbol`).
- **Thread Safety**: Concurrent data structures (`ConcurrentHashMap`) and locks ensure thread safety when reading/updating cooldowns and processing ticks concurrently.

## One Tick, End to End
1. `processTick(tick)` receives `Tick(AAPL, 134.22, 100, 1612134522)`.
2. `rulesBySymbol.get("AAPL")` returns the candidate rules; other symbols' rules are never touched.
3. For each rule, `rule.getCondition().evaluate(tick)` walks the tree.
4. A true result hits the cooldown check: read `lastAlertTimes[ruleId+symbol]`, compare with `cooldownMs`, and update atomically on a pass.
5. On a pass, each sink in the rule's list gets `send(rule, tick)`.

## Correctness Invariants
- The cooldown read-check-write is one atomic step; a split check is the classic double-notification race.
- Conditions never mutate state, so concurrent `processTick` calls can share every rule object.
- A rule with an empty sink list is valid and simply records the trigger without output.

## Version Progression
- **v1-basic**: single condition type, direct dispatch, no throttling.
- **v2-extended**: composite AND/OR/NOT trees and multiple sinks per rule.
- **v3-optimized**: symbol-indexed rule store plus the stateful cooldown map, safe under concurrent ticks.

## What to Point at in the Room
- The compound cooldown key: one line of code carrying the entire throttle contract.
- The immutable `AlertRule`: no setters means registration races cannot corrupt a rule mid-evaluation.
- The symbol index: the same partitioning idea the scale-out follow-up relies on.
