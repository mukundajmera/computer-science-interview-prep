# Notification Service — Interview Scoring Rubric

Use this rubric to evaluate design clarity, concurrency rigor, and failure-mode reasoning consistently across `v1-basic`, `v2-extended`, and `v3-optimized` expectations.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Scoring Dimensions

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| Requirements, idempotency, and routing scope | 20% | Skips unsubscribes, idempotency keys, and priority rules; assumes single channel | Clarifies channels, priorities, and basic preferences; leaves overflow or duplicate handling vague | Explicitly defines `event:recipient:channel` idempotency, unsubscribe precedence, bounded queue overflow, and at-least-once delivery limits |
| Domain modeling and extensibility | 20% | Hard-codes channel `if/else` logic in one God class | Separates `Notification`, `Channel`, and `Dispatcher`, with partial coupling to retry or preference logic | Clean SRP boundaries across `NotificationService`, `Dispatcher`, `Channel` implementations (`EmailChannel`, `SMSChannel`, `PushChannel`, `SlackChannel`), `RateLimiter`, and `UserPreferenceMatrix` |
| Concurrency and rate-limit safety | 25% | Non-atomic `RateLimiter` counts, unsynchronized queues, or locks held across slow I/O | Thread-safe queue and basic lock on `RateLimiter`, but busy-waits on rate limits or spawns unbounded threads | Atomic per-channel `RateLimiter` (`AtomicInteger` CAS / lock), lock-free or non-blocking I/O dispatch, bounded capacity accounting, and thread-safe intent transitions |
| Reliability, retries, and failure traces | 20% | Drops failed sends silently or retries infinitely without backoff | Retries up to `maxRetries` with backoff, but misses duplicate callbacks or terminal state protection | Delayed `retryQueue` with exponential backoff + jitter, immutable terminal `IntentState` (`COMPLETED`/`FAILED`), DLQ path after `maxRetries`, and explicit memory/failure trace |
| Code quality, testing, and communication | 15% | Vague APIs, wall-clock sleeps in tests, no trade-off discussion | Clear walkthrough of happy path and basic tests; minor gaps in edge cases | Crisp `v1` -> `v2` -> `v3` narrative, deterministic tests (injectable clock / fake channels), and labeled arithmetic for memory and scaling trade-offs |

---

## Level Calibration

- **L4 (Intuitive Minimum Example):** Implements `Notification`, `Channel` interface (`EmailChannel`, `SMSChannel`), and a basic priority queue (`v1-basic` / `v2-extended`). Demonstrates synchronous or basic async processing without full concurrency hardening.
- **L5 (Trade-offs):** Correctly implements concurrency controls (Locks or `AtomicInteger` CAS on `RateLimiter`, thread-safe `PriorityBlockingQueue` / `PriorityQueue`, and `UserPreferenceMatrix`). Explains trade-offs between in-memory queues (low latency, risk of OOM/data loss) and distributed brokers.
- **L6/L7 (Failure Trace & Assumptions):** Maps exact failure traces (rate-limited or timed-out message moving to `retryQueue` with exponential backoff, duplicate callback ignored once `COMPLETED`/`FAILED`, bounded overflow recording `FAILED`, and DLQ after `maxRetries`). Quantifies queue and `intents` map memory footprint with explicit assumptions.

---

## Red Flags vs. Green Flags

### Red Flags (Cap Score When Present)
- Claims in-memory idempotency keys guarantee external provider **exactly-once** delivery.
- Mutates `RateLimiter` counts without synchronization or atomic operations under multi-threaded workers.
- Re-enqueues rate-limited notifications immediately into the main queue in a tight loop (busy waiting).
- Leaves queues and the `intents` map unbounded with no capacity or eviction discussion.
- Allows late or duplicate callbacks to overwrite a terminal `IntentState` (`COMPLETED` or `FAILED`).

### Green Flags (Strong Hire Signals)
- Distinguishes at-most-one delivery intent (`submitIntent` returning `CONFLICT` on duplicate key) from external at-least-once delivery.
- Releases dispatcher locks before calling `Channel.send` and discusses per-channel bulkheads so one slow provider cannot stall others.
- Identifies that `v2-extended`/`v3-optimized` `RateLimiter` uses a fixed counter and explains how to upgrade it to a time-windowed token bucket.
- Designs deterministic tests using fake channels (such as `EmailChannel` failing on `"fail_first"`) and injectable clocks instead of `Thread.sleep` / `time.sleep`.
- Explicitly checks memory bounds for both in-flight notifications and the historical `intents` store.

---

## Hard Gates (Failing Any Gate Caps Score)

1. No thread-safety story for `RateLimiter` or concurrent queue access.
2. No bounded retry limit (`maxRetries`) or backoff mechanism for transient failures.
3. Channel logic tightly coupled to core dispatch loop instead of a `Channel` abstraction.
4. No explicit behavior for unsubscribed users, duplicate keys (`CONFLICT`), or full queues (`FAILED`).

---

## Cross-Links

- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Pattern recap: [01-design-patterns](../../01-design-patterns/README.md)
- Theory recap: [00-theory](../../00-theory/README.md)
- Related LLD rubric: [Parking Lot Rubric](../parking-lot/RUBRIC.md)
- Related LLD rubric: [In-Memory Event Bus Rubric](../in-memory-event-bus/RUBRIC.md)
