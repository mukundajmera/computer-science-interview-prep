# Market Alert Engine - Design

## Architecture

The system consists of three primary components:
1.  **Tick Ingestion**: Handles incoming data and routes it to the evaluation engine.
2.  **Rule Engine**: Stores registered rules, evaluates conditions (Composite pattern), and manages cooldowns.
3.  **Notification Sinks**: Dispatches alerts to configured channels (Observer pattern).

### Data flow for one tick
1. A `Tick` arrives with a `symbol`, a price, a volume and a timestamp (the field is `symbol` in the code, although PROBLEM.md calls it `company`).
2. The engine looks up the rules registered for that symbol. Only those rules are evaluated (Python v1 `engine.py` and Java v1 `AlertEngine.java` both keep a map from symbol to rules).
3. Each rule's condition tree is evaluated against the tick. In both languages the condition runs before the cooldown check, so a stateful condition such as the percent-change condition sees every tick, including ticks whose alert will be suppressed.
4. If the condition is true, the engine looks up the cooldown entry keyed `ruleId-symbol`. The alert fires when there is no entry yet, or when `tick timestamp - last fire time >= cooldownMs`. It fires at exact equality in both Python v1 (`engine.py:35`) and Java v1.
5. A firing rule sends the alert to each sink listed on that rule.

### Cooldown worked example
The numbers below are illustrative. A rule has a cooldown of 60,000 ms and ticks that satisfy its condition arrive at timestamps 1,000, 30,000 and 61,000.
- At 1,000 there is no entry, so the alert fires and the entry becomes 1,000.
- At 30,000 the gap is 29,000, which is below 60,000, so the alert is suppressed and the entry stays 1,000.
- At 61,000 the gap is 60,000, which equals the cooldown, so the alert fires and the entry becomes 61,000.
The same rule on a different symbol has its own entry, so it is not throttled by this one.
Note that PITFALLS.md item 1 writes the rule as a strict greater-than comparison, while the code compares with greater-or-equal (Python v1 `engine.py:35`, Java v1 `AlertEngine.java`). The example follows the code.

### Version deltas
- v1 already has the symbol index, the cooldown map, composite AND/OR/NOT conditions and multiple sinks per rule (Python `models.py`, `engine.py`). PROBLEM.md's roadmap describes some of these as later versions. This is a difference between the text and the code, not a fix.
- v2 adds typed alert records, an alert history, per-rule counters (triggered, suppressed, sink failures) and an optional sliding-window rate limit that is checked after the cooldown. Python v2 and Java v2 both have these. A failing sink is isolated so the other sinks still get the alert.
- v3 puts ticks on a bounded queue of 100,000 entries that a worker thread drains, and sends to sinks through a pool of 4 workers. Python v3 uses `queue.Queue` and `ThreadPoolExecutor`. Java v3 uses `ArrayBlockingQueue` and a 4-thread executor.

### Failure handling
- Dispatch location differs by language. Python v1 dispatches after it releases the cooldown lock. Java v1 dispatches inside `lastAlertTimes.compute(...)` (`AlertEngine.java` lines 22-29), so a slow sink holds that map entry while it runs.
- In v3, a full queue drops the tick without any signal. Python v3 `process_tick` uses `put_nowait` and ignores `queue.Full`. Java v3 calls `offer` and ignores the boolean result.
- Both v3 implementations discard the sink future (Python `ThreadPoolExecutor` futures, Java `sinkExecutor.submit`), so a sink exception inside the pool is not reported. In Java v3 one task loops over all sinks, so an exception from one sink also skips the sinks after it in that task.

## Class Diagram

```mermaid
classDiagram
    class Tick {
        +String symbol
        +double price
        +int volume
        +long timestamp
    }

    class Condition {
        <<interface>>
        +evaluate(Tick tick) boolean
    }

    class PriceCondition {
        +double threshold
        +Operator operator
        +evaluate(Tick tick) boolean
    }

    class AndCondition {
        +Condition left
        +Condition right
        +evaluate(Tick tick) boolean
    }

    class OrCondition {
        +Condition left
        +Condition right
        +evaluate(Tick tick) boolean
    }

    class NotCondition {
        +Condition condition
        +evaluate(Tick tick) boolean
    }

    class AlertRule {
        +String ruleId
        +String symbol
        +Condition condition
        +long cooldownMs
        +List~Sink~ sinks
    }

    class Sink {
        <<interface>>
        +send(AlertRule rule, Tick tick)
    }

    class AlertEngine {
        -Map~String, List~AlertRule~~ rulesBySymbol
        -Map~String, Long~ lastAlertTimes
        +addRule(AlertRule rule)
        +processTick(Tick tick)
    }

    Condition <|-- PriceCondition
    Condition <|-- AndCondition
    Condition <|-- OrCondition
    Condition <|-- NotCondition
    AlertEngine --> AlertRule
    AlertRule --> Condition
    AlertRule --> Sink
    AlertEngine --> Tick
```

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Rubric](./RUBRIC.md)
- [Pitfalls](./PITFALLS.md)
- [Follow-ups](./FOLLOW-UPS.md)
