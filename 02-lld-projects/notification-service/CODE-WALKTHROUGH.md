# Code Walkthrough

## Class Map (v3-optimized, Java)
- `Dispatcher(int rateLimit, int maxRetries)`: the coordinator. Constructor fixes the per-channel rate limit and the retry budget.
- `dispatchBasedOnPreference(String userId, String message, String notificationType, int priority)`: the intake API; consults the preference matrix and enqueues.
- `DelayedNotification implements Comparable<DelayedNotification>`: wraps a notification with its `retryTime` so the retry queue pops the earliest-due entry first.
- `Channel` interface with `EmailChannel`, `SMSChannel`, `PushChannel`, `SlackChannel` implementations.
- `UserPreferenceMatrix`: per-user, per-type channel routing; `getUserPreferences()` exposes it from the dispatcher.
- `setChannel(String name, Channel channel)` registers a channel implementation at runtime.

## Version Delta Table
| Version | Features | Data Structures |
|---------|----------|-----------------|
| **v1** | Basic synchronous dispatch | Dictionary map for channels |
| **v2** | Asynchronous priorities, basic rate limits | `PriorityQueue`, `RateLimiter` |
| **v3** | User preferences, retry queue, exp. backoff | `UserPreferenceMatrix`, delayed `retryQueue` |

## Entry APIs
- `dispatch_based_on_preference` (Python) / `dispatchBasedOnPreference` (Java): Enqueues messages based on user preferences.
- `process_one` (Python) / `processOne` (Java): Dequeues and processes one notification, moving it to retry queue on failure or rate-limit.

## Correctness Invariants
1. **Rate Limit Concurrency**: The `RateLimiter` increments counts atomically (using `AtomicInteger` with `ConcurrentHashMap` in Java / `threading.Lock` in Python) to prevent race conditions across channels.
2. **Retry Boundaries**: Retry count never exceeds `max_retries` / `maxRetries`.
3. **Priority Order**: `PriorityQueue` guarantees O(log n) retrieval of the highest priority task (or oldest if equal priority).

## Algorithmic Complexity
- **Time Complexity**: Enqueue/Dequeue is O(log N) where N is queue size.
- **Space Complexity**: O(N) memory bound (noting that without a max queue size, this could OOM in spikes).

## One Notification, End to End
1. `dispatchBasedOnPreference("u1", msg, "ORDER", HIGH)` records the delivery intent and checks the preference matrix.
2. An unsubscribed user short-circuits here; the intent is recorded as suppressed, not sent.
3. A subscribed user resolves to a channel; the notification enters the priority queue.
4. `processOne` dequeues the highest-priority entry and asks the `RateLimiter` for capacity.
5. Allowed: the channel's `send` runs, and the intent is marked sent. Blocked or failed: the entry is wrapped in a `DelayedNotification` with an exponential backoff time and re-queued, until `maxRetries` drops it.

## Reading Order for the Code
1. Start in v1: one map from channel name to `Channel`, one synchronous dispatch call.
2. Move to v2: find where the `PriorityQueue` changes ordering and where the rate limiter gates `send`.
3. Finish in v3: trace `DelayedNotification.compareTo` and the backoff schedule; that is where retries stay ordered by due time.

## What to Point at in the Room
- The intent record created before routing: every later state (suppressed, queued, sent, failed) attaches to it.
- `DelayedNotification.compareTo`: retries ordered by due time, not by arrival.
- The preference check before enqueue: an unsubscribed user never occupies queue space.

## Interview Pacing (45 minutes)
- **0-10m:** Walk the v1 happy path end to end with one channel.
- **10-25m:** Show v2's priority and rate-limit gates with two competing notifications.
- **25-35m:** v3 idempotency: submit the same key twice, trace the retry queue through one rate-limit block.
- **35-45m:** Failure trace: provider timeout, duplicate callback, queue overflow.
