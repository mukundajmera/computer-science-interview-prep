# Market Alert Engine - Common Pitfalls

## 1. Alert Flooding
- **Failure Signal:** A single price breach results in thousands of notifications sent to a sink in a few seconds.
- **Root Cause:** Missing or incorrectly implemented stateful cooldown throttling. Every tick meeting the condition triggers a new alert.
- **Mitigation:** Track the last triggered timestamp per rule-symbol combination and suppress alerts until `currentTime > lastTriggerTime + cooldown`.
- **Validation/Monitoring Signal:** Monitor the ratio of triggered alerts to condition evaluations.

## 2. Inefficient Rule Evaluation
- **Failure Signal:** System latency spikes during high market volatility.
- **Root Cause:** Evaluating every registered rule for every incoming tick, instead of indexing rules by the target symbol.
- **Mitigation:** Index rules by symbol (e.g., `Map<String, List<AlertRule>>`) so only relevant rules are evaluated for a given tick.
- **Validation/Monitoring Signal:** Measure evaluation latency per tick.

## 3. Concurrency Bugs in Cooldown Map
- **Failure Signal:** Duplicate alerts are sent sporadically, or system throws `ConcurrentModificationException`.
- **Root Cause:** Using a standard `HashMap` for cooldown state in a multi-threaded environment, or non-atomic check-and-update logic.
- **Mitigation:** Use `ConcurrentHashMap` and thread-safe atomic operations (e.g., `compute` or explicit locks) when updating the last trigger time.
- **Validation/Monitoring Signal:** Run concurrent tests and check for exact notification counts.

## 4. Tightly Coupled Conditions
- **Failure Signal:** Adding a new condition type requires modifying the core engine evaluation loop.
- **Root Cause:** Using `if/else` chains instead of polymorphism and the Composite pattern for condition evaluation.
- **Mitigation:** Define a common `Condition` interface and implement specific logic in separate classes.
- **Validation/Monitoring Signal:** Code review should ensure new conditions can be added as isolated classes.

### 5. Condition state starved by suppression (added)
- **Failure Signal:** A percent-change rule reports a wrong change right after a cooldown ends.
- **Root Cause:** The cooldown check is placed before the condition, so suppressed ticks never reach a stateful condition.
- **Mitigation:** Keep the order used in Python v1 and Java v1, where the condition runs first and the cooldown decides only whether to send.
- **Validation/Monitoring Signal:** Feed a rule ticks inside its cooldown and assert that its history still advances.

### 6. Slow sink inside the cooldown update (added)
- **Failure Signal:** Ticks for unrelated rules stall while one sink is slow.
- **Root Cause:** In Java v1 the sink send runs inside `lastAlertTimes.compute(...)`, which holds the entry for its key while the send runs. Python v1 sends after it releases its lock.
- **Mitigation:** Decide and record the cooldown inside the atomic step, then send outside it, or hand the send to a pool as v3 does.
- **Validation/Monitoring Signal:** Add a sleeping sink in a test and measure how long a second tick takes.

### 7. Silent tick loss on a full queue (added)
- **Failure Signal:** An expected alert never arrives during a burst and no error is logged.
- **Root Cause:** Python v3 ignores `queue.Full` from `put_nowait`, and Java v3 ignores the result of `offer`, once the 100,000-entry queue is full.
- **Mitigation:** Count and log dropped ticks, or apply back pressure to the producer.
- **Validation/Monitoring Signal:** Expose a dropped-tick counter and alert when it is above zero.
