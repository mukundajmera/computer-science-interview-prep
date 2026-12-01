# Notification Service — Common Interview Pitfalls

Common failure patterns when designing a multi-channel notification dispatcher and stronger alternatives grounded in the `v1-basic`, `v2-extended`, and `v3-optimized` implementations.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [RUBRIC](./RUBRIC.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Concurrency Race Conditions in `RateLimiter`

- **Pitfall**: Reading and incrementing per-channel counts in `RateLimiter` without atomic CAS or locking (e.g., plain `HashMap<String, Integer>` in Java or unsynchronized `dict` in Python).
- **Why it hurts**: Under concurrent worker threads, check-then-increment races allow bursts to exceed provider rate limits, triggering upstream 429 bans.
- **Better**: Use `ConcurrentHashMap<String, AtomicInteger>` with a `compareAndSet` loop in Java or a `threading.Lock` in Python, as implemented in `v2-extended` and `v3-optimized` `RateLimiter.acquire`.

## 2. Unbounded Queues and Unbounded `intents` Maps

- **Pitfall**: Using an unbounded `PriorityBlockingQueue` / `PriorityQueue` without admission control, or storing every `idempotencyKey` forever in `NotificationService.intents` (`intentStates` in `v1-basic`).
- **Why it hurts**: A traffic spike or downstream outage piles up notifications until the JVM or Python process crashes with `OutOfMemoryError`, and an unevicted `intents` map leaks memory steadily over days.
- **Better**: Enforce explicit `capacity` bounds before enqueuing (recording `IntentState.FAILED` on overflow as `NotificationService.submitIntent` does) and pair the intent store with TTL-based eviction or durable storage.

## 3. Busy Waiting on Rate-Limited Notifications

- **Pitfall**: Immediately re-enqueueing a rate-limited notification back into the main priority queue (as `v2-extended` `Dispatcher.processOne` / `process_one` does when `rateLimiter.acquire` returns `false`).
- **Why it hurts**: High-priority rate-limited messages are polled and re-inserted in a tight loop, burning CPU cycles and starving other channels whose rate limits still have headroom.
- **Better**: Route rate-limited and failed notifications into a delayed `retryQueue` (`DelayedNotification` in Java / `(next_retry_time, notification)` in Python) with backoff, as introduced in `v3-optimized` `Dispatcher.handleRetry` / `_handle_retry`. That version uses deterministic exponential backoff (1000 * 2^attempts ms) and no jitter, so add jitter when many notifications fail at once and would otherwise retry in lockstep.

## 4. Holding Dispatcher Locks Across Network I/O

- **Pitfall**: Keeping a coarse lock acquired while invoking `channel.send(notification)` (notice Python `v3-optimized` `Dispatcher.process_one` holds `with self.lock:` across `channel.send`).
- **Why it hurts**: A slow or hanging external provider (e.g., an SMS gateway timeout) stalls every other thread trying to enqueue, drain retries, or dispatch to healthy channels like `EmailChannel` or `SlackChannel`.
- **Better**: Hold the lock only while popping from `retry_queue` / `queue`, release it before calling `channel.send`, and isolate slow providers with per-channel worker pools (bulkheads).

## 5. Claiming External "Exactly-Once" Delivery

- **Pitfall**: Promising that deduplicating `idempotencyKey` inside `NotificationService` guarantees a user will never receive a duplicate email or SMS.
- **Why it hurts**: If a worker crashes or times out after an external provider accepts the request but before `processCallback` records `IntentState.COMPLETED`, a retry can deliver twice. Interviewers treat unqualified "exactly-once" claims as a major red flag.
- **Better**: State clearly that `submitIntent` guarantees at-most-one recorded delivery intent per `event:recipient:channel` key, while end-to-end delivery is at-least-once unless the downstream provider also honors the idempotency key.

## 6. Hard-Coding Channel Routing with `if/else` Chains

- **Pitfall**: Switching on `"EMAIL"`, `"SMS"`, `"PUSH"`, and `"SLACK"` inside `Dispatcher.dispatch` or `NotificationService` instead of using a polymorphic `Channel` registry and `UserPreferenceMatrix`.
- **Why it hurts**: Adding a new channel or wrapping a channel with instrumentation/callbacks (`NotificationService.wrapChannel` / `wrap_channel`) forces invasive edits across core dispatch logic.
- **Better**: Dispatch through the `Channel` interface stored in `Dispatcher.channels`, and resolve user routing via `UserPreferenceMatrix.getPreferredChannels` / `get_preferred_channels`.

## 7. Losing Terminal Intent State on Duplicate or Late Callbacks

- **Pitfall**: Allowing `processCallback` (or a late timeout handler) to overwrite `IntentState.COMPLETED` with `FAILED`, or letting a second retry decrement `currentSize` twice.
- **Why it hurts**: Metrics, audit logs, and capacity accounting (`currentSize`) drift out of sync, potentially driving `currentSize` negative or reporting a delivered message as failed.
- **Better**: Guard state transitions atomically (`intents.compute` in Java / `with self.lock:` in Python) so terminal states (`COMPLETED`, `FAILED`) are immutable, as enforced in `v3-optimized` `NotificationService.processCallback`.

## 8. Non-Deterministic Clocks and Sleeps in Retry/Priority Tests

- **Pitfall**: Relying on `System.currentTimeMillis()` / `time.time()` directly inside `Dispatcher.handleRetry` and sleeping in tests to wait for backoff windows to expire.
- **Why it hurts**: Tests become slow and flaky under CI load, and exponential backoff logic (e.g., 2s, 4s, 8s) becomes painful to verify thoroughly.
- **Better**: Inject a clock/time provider into `Dispatcher` and `RateLimiter` so tests can advance virtual time deterministically without real sleeps.

## 9. Unbounded Thread Spawning on Intake

- **Pitfall**: Spawning a new `threading.Thread` per `submit_intent` call (as in Python `v1-basic` / `v2-extended` `NotificationService`) or using an unbounded `Executors.newCachedThreadPool()` (as in Java `v1-basic` / `v2-extended`).
- **Why it hurts**: A sudden burst of submissions creates thousands of OS threads, exhausting stack memory and causing severe context-switching overhead.
- **Better**: Decouple intake from execution with a bounded queue and a fixed-size worker pool (as `v3-optimized` prepares by enqueuing into `Dispatcher` instead of spawning threads on `submitIntent`).

---

## Quick Self-Check Before You Present

1. Does your design keep `RateLimiter` thread-safe without blocking unrelated channels?
2. Are queue capacity and overflow semantics explicit (`IntentState.FAILED`) rather than unbounded?
3. Do terminal intent states (`COMPLETED`, `FAILED`) reject duplicate or out-of-order callbacks?
4. Can you explain why `v2-extended` busy-waits on rate limits and how `v3-optimized` `retryQueue` fixes it?

---

## Variants and Extensions You Should Mention

1. Token-bucket or sliding-window `RateLimiter` with per-channel refill rates.
2. Dead Letter Queue (DLQ) with redrive after `maxRetries` is exhausted.
3. Priority aging or weighted fair queuing to prevent `LOW` priority starvation.
4. Per-channel circuit breakers and bulkheads for degraded external providers.

---

## Cross-Links

- Pattern refresher: [01-design-patterns](../../01-design-patterns/README.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related pitfalls: [In-Memory Event Bus Pitfalls](../in-memory-event-bus/PITFALLS.md)
- Related pitfalls: [Online Code Judge Pitfalls](../online-code-judge/PITFALLS.md)
