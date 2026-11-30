# Market Alert Engine - Approach

## Step 1: Fix the Data Model
- A `Tick(company, price, volume, timestamp)` is the only input; everything evaluates against it.
- An `AlertRule` bundles a ruleId, a target symbol, a `Condition` tree, a cooldown window, and its `Sink` list.
- Rules are indexed by symbol in `rulesBySymbol`, so a tick only touches rules that can possibly match it.

## Core Principles

1.  **Composite Pattern for Rules Engine**:
    The conditions evaluated against the market data stream form a tree structure. Leaf nodes represent simple predicates (e.g., `PriceCondition`, `VolumeCondition`), while internal nodes represent logical operations (`AndCondition`, `OrCondition`, `NotCondition`). The Composite pattern allows treating simple and complex conditions uniformly.
    - Every node implements one method, `evaluate(Tick) -> boolean`; recursion does the rest.
    - New predicate types (moving average, spread) join as new leaves without touching combinators.

2.  **Observer Pattern for Sinks**:
    Alert rules act as subjects that produce notifications. Sinks (like email, SMS, or console) act as observers. This allows dynamic addition or removal of notification channels without modifying the core rule engine.

3.  **Stateful Cooldown Throttling**:
    Market data is noisy. To prevent alert fatigue, a cooldown mechanism is necessary. When a rule triggers an alert for a specific symbol, a timestamp is recorded. Subsequent triggers for the same rule and symbol are suppressed until the cooldown period expires.
    - The cooldown map is keyed by the compound key (`ruleId + symbol`), matching the `lastAlertTimes` structure in the design.
    - The check-and-update must be atomic, or two simultaneous ticks both pass the check and double-notify.

4.  **Thread Safety**:
    The system must handle multiple concurrent threads pushing ticks while simultaneously managing rule subscriptions and stateful cooldowns. Thread-safe data structures (`ConcurrentHashMap`, locks) are required to ensure data integrity during concurrent evaluation.

## Workflow

1.  **Rule Creation**: A user creates an `AlertRule` specifying the target symbol, a `Condition`, a cooldown period, and one or more `Sink`s.
2.  **Registration**: The rule is registered with the `AlertEngine` (`addRule`).
3.  **Tick Ingestion**: The `AlertEngine` receives a `Tick` through `processTick`.
4.  **Evaluation**: The engine looks up rules matching the tick's symbol and evaluates their condition.
5.  **Cooldown Check**: If a condition evaluates to `true`, the engine checks the cooldown state.
6.  **Notification**: If the cooldown has expired (or it's the first trigger), the engine updates the cooldown state and dispatches the alert to the associated sinks.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Condition model | Composite tree, uniform `evaluate` | Arbitrary AND/OR/NOT nesting with one code path. |
| Rule lookup | Map from symbol to rule list | O(1) dispatch; rules for other symbols cost nothing per tick. |
| Cooldown key | `ruleId + symbol` | A rule targeting several symbols throttles each independently. |
| Sink dispatch | Synchronous in v1-v3 code | Simple and deterministic for fixtures; async is a named follow-up. |

## Time-Boxed Plan (45 minutes)
- **0-10m**: Tick format, requirements, and the two patterns (Composite, Observer) on the board.
- **10-25m**: `Condition` hierarchy and `AlertRule`; evaluate a composite tree against sample ticks.
- **25-35m**: `AlertEngine`: symbol indexing, `processTick`, cooldown map with atomic check-and-set.
- **35-45m**: Concurrency defense (simultaneous ticks on one symbol), sinks, and follow-up extensions.

## Risks to Name Early
- Simultaneous ticks on one symbol can both pass a naive cooldown check; call out the atomic update before the interviewer does.
- Deep condition trees are recursive; note the stack-depth assumption rather than discovering it in review.
