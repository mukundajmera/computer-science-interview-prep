# Notification Service — Follow-Up Questions

Use these variants to probe architectural depth after the baseline notification dispatcher design. Questions progress from foundational extensions to staff-level failure and scaling scenarios, referencing the `v1-basic`, `v2-extended`, and `v3-optimized` classes.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [PITFALLS](./PITFALLS.md) · [RUBRIC](./RUBRIC.md)

---

## Core (L4)

### 1. How would you add a new channel (such as WhatsApp or Webhook) without editing `Dispatcher`?

- Implement the `Channel` interface (`send(Notification)` in Java / `Channel.send(notification)` in Python), matching how `v3-optimized` adds `PushChannel` and `SlackChannel` alongside `EmailChannel` and `SMSChannel`.
- Register the new channel at runtime via `Dispatcher.setChannel(name, channel)` (Java) or `dispatcher.channels[channel_type] = channel` (Python) and wrap it with `NotificationService.wrapChannel` / `wrap_channel` so intent transitions (`PENDING` -> `IN_PROGRESS` -> `COMPLETED`/`FAILED`) stay consistent.
- Update `UserPreferenceMatrix.setPreference` / `set_preference` to route specific `notificationType` values to the new channel name without touching queue or retry logic.

### 2. How should `UserPreferenceMatrix` handle per-channel opt-outs versus global unsubscribes?

- In `v3-optimized`, `NotificationService.unsubscribedUsers` (`unsubscribed_users` in Python) blocks all channels for a recipient before `submitIntent` / `submit_intent` records an intent, while `UserPreferenceMatrix.getPreferredChannels` (`get_preferred_channels`) falls back to `["EMAIL"]` when no preference is stored.
- Split global opt-out (e.g., legal/transactional override vs. marketing opt-out) from per-channel mute rules inside `UserPreferenceMatrix` so critical security alerts can still bypass marketing unsubscribes while returning an explicit suppressed state rather than silently defaulting to `EMAIL`.

### 3. Why does `Notification` tie-break equal priorities by `timestamp`, and how do you avoid starvation?

- In `v2-extended` and `v3-optimized`, `Notification.compareTo` (Java) and `Notification.__lt__` (Python) order by `priority` first (lower number = higher priority) and `timestamp` second (FIFO within a priority band).
- Under a steady flood of high-priority alerts, low-priority notifications can starve indefinitely. Mitigate by aging priorities (boosting effective priority after a wait threshold) or using weighted fair polling across per-priority queues instead of a single `PriorityBlockingQueue` / `PriorityQueue`.

---

## Intermediate (L5)

### 4. How would you evolve `RateLimiter` from a lifetime counter into a time-windowed limiter?

- The current `v2-extended` and `v3-optimized` `RateLimiter.acquire(channelType)` increments an `AtomicInteger` (Java) or locked dict counter (Python) up to `limit` and never resets it, which works for deterministic unit tests but permanently exhausts a channel in long-running services.
- Replace the monotonic counter with a per-channel token bucket or sliding-window counter storing `(tokens, lastRefillNanos)` behind an injectable clock interface, keeping atomic updates per channel key so `EMAIL` traffic never blocks `SMS` checks.

### 5. How would you prevent a burst of retries from causing a thundering herd on a recovering provider?

- In `v3-optimized`, `Dispatcher.handleRetry` (`_handle_retry` in Python) computes a deterministic delay `1000 * 2^attempts` ms (`1.0 * (2 ** attempts)` s) and places a `DelayedNotification` (or `(next_retry_time, notification)` tuple) into `retryQueue` / `retry_queue`.
- If 1,000 notifications fail at the same second during an outage, all 1,000 become ripe at the exact same timestamp. Add bounded jitter (for example, full jitter in `[0, min(cap, base * 2^attempts)]`) and a per-channel circuit breaker that pauses draining `retryQueue` while the provider is unhealthy.

### 6. Where should messages go when `attempts > maxRetries` (Dead Letter Queue design)?

- Currently in `v3-optimized`, once `notification.getAttempts() > maxRetries` (`attempts > max_retries`), `handleRetry` / `_handle_retry` drops the notification from `retryQueue` while `NotificationService.wrapChannel` marks the intent `FAILED` via `processCallback` / `process_callback`.
- Add a dedicated bounded `DeadLetterQueue` storing the original `Notification`, `idempotencyKey`, last failure reason, and attempt count. Expose inspection and redrive APIs that reset `attempts`, generate a traceable redrive audit record, and re-enqueue through `Dispatcher.enqueue`.

### 7. How would you enforce bounded capacity across both `queue` and `retryQueue` in `Dispatcher`?

- In `v3-optimized`, `NotificationService.submitIntent` checks `currentSize >= capacity` before calling `dispatcher.enqueue`, and decrements `currentSize` only inside `wrapChannel` when a send succeeds or exhausts `maxRetries`.
- If a caller enqueues directly via `Dispatcher.dispatchBasedOnPreference` or `Dispatcher.enqueue`, `PriorityBlockingQueue` / `PriorityQueue` remains unbounded. Move capacity accounting into a shared admission gate (or bounded queue wrapper) that counts both `queue` and `retryQueue` entries and defines explicit rejection or shedding policies by priority (shed `LOW` before `HIGH`).

---

## Advanced / Staff (L6+)

### 8. How would you replace the in-memory `PriorityBlockingQueue` / `PriorityQueue` with a distributed broker (Kafka or RabbitMQ)?

- Keep `NotificationService` as the stateless intake API that validates unsubscribes, writes the initial `IntentState.PENDING` row to a durable store (keyed by `idempotencyKey = event:recipient:channel`), and publishes to priority-separated topics or queues (e.g., `notif.high`, `notif.medium`, `notif.low`) because distributed brokers do not natively support arbitrary global heap ordering at high throughput.
- Run stateless worker pools consuming from those topics with weighted polling ratios (e.g., 60% high, 30% medium, 10% low), moving retry delays to tiered delay topics or a scheduled-retry table, and replacing the in-process `RateLimiter` with a distributed token bucket (e.g., Redis Lua script per channel).

### 9. How do you handle a crash after `Channel.send` succeeds externally but before `processCallback` commits `IntentState.COMPLETED`?

- Because external providers (SMTP, SMS gateways, push APIs) cannot participate in a local transaction with `NotificationService.intents`, strict external exactly-once delivery is impossible; the design aims for at-least-once delivery with idempotent intent tracking.
- Record `IntentState.IN_PROGRESS` before calling `originalChannel.send`, pass the `idempotencyKey` as the provider's deduplication/idempotency header where supported, and run a reconciliation sweeper for intents stuck in `IN_PROGRESS` beyond a lease timeout (e.g., assumption: 60s timeout) to query provider status APIs before deciding whether to retry or finalize.

### 10. How would you estimate the memory footprint of the in-memory queues and intent store under a traffic spike?

- Use labeled assumptions and explicit arithmetic rather than guessing:
  - Assume each `Notification` plus wrapper overhead (`DelayedNotification` / tuple + strings) takes ~512 bytes, and each `intents` map entry (`idempotencyKey` string + `IntentState` enum + hash map entry) takes ~160 bytes.
  - At a bounded `capacity` of 100,000 in-flight notifications: `100,000 * 512 B = 51.2 MB` for the queues.
  - However, `NotificationService.intents` (`ConcurrentHashMap` in Java / `dict` in Python) is never evicted in `v1-v3`. At 500 notifications/sec for 24 hours (`500 * 86,400 = 43,200,000` intents), `43.2M * 160 B ~= 6.91 GB` per day, causing an `OutOfMemoryError`.
- Fix by adding a TTL eviction window (e.g., 24h) or LRU cap on `intents` backed by persistent storage for long-term audit queries.

### 11. How do you keep `Dispatcher.processOne` non-blocking when one channel provider degrades?

- In `v3-optimized`, `Dispatcher.processOne` / `process_one` pulls from a single shared `queue`, and in Python holds `self.lock` across `channel.send(notification)`. A slow `SMSChannel` timeout blocks `EmailChannel`, `PushChannel`, and `SlackChannel` deliveries too.
- Isolate channels using per-channel worker pools (bulkhead pattern) and release the dispatcher lock before invoking `channel.send`, ensuring a 5-second SMS timeout cannot stall sub-100ms Push or Slack notifications.

---

## Follow-Up Scoring Signals

1. Candidate distinguishes in-memory intent idempotency (`IntentState`) from external provider exactly-once delivery.
2. Candidate spots real concurrency and memory leaks in `v1-v3` (e.g., unbounded `intents` map, lock held during I/O in Python `v3`, non-resetting `RateLimiter`).
3. Candidate quantifies trade-offs with explicit assumptions and preserves `Channel` / `Dispatcher` / `NotificationService` boundaries when scaling out.

---

## Variants and Extensions

These follow the unit's own [PITFALLS](./PITFALLS.md) section "Variants and Extensions You Should Mention":
- Rate-limit each channel with a token bucket or sliding window, using a refill rate per channel.
- Add a dead letter queue with redrive once `maxRetries` is exhausted.
- Stop `LOW` priority starvation with priority aging or weighted fair queuing.
- Protect against a degraded external provider with a circuit breaker and bulkhead per channel.

## Cross-Links

- Approach flow: [APPROACH](./APPROACH.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related messaging/backpressure set: [In-Memory Event Bus Follow-Ups](../in-memory-event-bus/FOLLOW-UPS.md)
- Related queue/worker set: [Online Code Judge Follow-Ups](../online-code-judge/FOLLOW-UPS.md)
- Pattern library: [01-design-patterns](../../01-design-patterns/README.md)
