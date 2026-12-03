# Design

The Notification Dispatcher consists of several core components coordinating to ensure messages are delivered efficiently and reliably.

## Class Diagram

```mermaid
classDiagram
    class NotificationDispatcher {
        +dispatch(Notification)
    }
    class Channel {
        <<interface>>
        +send(Message)
    }
    class EmailChannel {
        +send(Message)
    }
    class SMSChannel {
        +send(Message)
    }
    class PushChannel {
        +send(Message)
    }
    class SlackChannel {
        +send(Message)
    }
    class QueueManager {
        +enqueue(Notification, Priority)
        +dequeue() Notification
    }
    class RateLimiter {
        +acquire(ChannelType) bool
    }
    class RetryEngine {
        +scheduleRetry(Notification, Attempt)
    }
    class IntentStore {
        +recordIntent(IdempotencyKey, IntentState)
        +getIntent(IdempotencyKey) IntentState
    }
    
    NotificationDispatcher --> QueueManager
    NotificationDispatcher --> Channel
    NotificationDispatcher --> RateLimiter
    NotificationDispatcher --> RetryEngine
    NotificationDispatcher --> IntentStore
    Channel <|-- EmailChannel
    Channel <|-- SMSChannel
    Channel <|-- PushChannel
    Channel <|-- SlackChannel
```

## Flow Diagram

```mermaid
graph TD
    A["Intake (API with Idempotency Key)"] --> IC{"Idempotency Check"}
    IC -- Exists --> DU["Drop / Return Existing Intent"]
    IC -- New --> IS["Record Delivery Intent"]
    IS --> PREF{"Preference & Routing Check"}
    PREF -- Unsubscribed --> IGN["Ignore / Record Suppressed"]
    PREF -- Subscribed --> QF{"Queue Full?"}
    QF -- Yes --> QOF["Overflow (Record Failed Intent)"]
    QF -- No --> B["Priority Queue (Memory)"]
    B --> C["Worker Threads (Consumers)"]
    C --> D{"Rate Limiter (Check)"}
    D -- Allowed --> E["Dispatch (Channel)"]
    D -- Blocked --> F["Retry Engine (Backoff)"]
    E -- Success --> G["Done (Update Intent: Sent)"]
    E -- Timeout/Unknown --> F
    E -- Permanent Failure --> PF["Done (Update Intent: Failed)"]
    F --> B
```

## Flow
1. **Intake:** The dispatcher receives a notification request with an idempotency key.
2. **Idempotency Check:** Checks `IntentStore` to ensure at most one delivery intent is recorded. Duplicates are dropped.
3. **Routing & Preferences:** Evaluates recipient preferences, channels, and unsubscribe rules explicitly.
4. **Queueing:** If the queue is not full, the request is queued based on priority. Bounded queue overflow preserves the intent state as a failure.
5. **Processing:** Worker threads pull from the queue.
6. **Rate Checking:** Before sending, the rate limiter is checked for the target channel.
7. **Dispatch:** The message is sent to the target channel. It does not promise external exactly-once delivery.
8. **Retry & Failures:** If dispatch fails (e.g., rate limit, fake provider timeout), the retry engine schedules it for later using exponential backoff. Permanent failures and duplicate callbacks update the intent state appropriately.

### How the v3 code works
This section describes the v3 code, and notes where Python and Java differ from the flow above.
- **Idempotency key.** `event:recipient:channel`. A second submit with the same key returns `CONFLICT` and enqueues nothing, in both languages. It does not return the existing state.
- **Intent states.** `PENDING`, `IN_PROGRESS`, `COMPLETED`, `FAILED`, `CONFLICT`.
- **Unsubscribe.** An unsubscribed recipient gets `FAILED` and no intent is recorded. The check happens at submit only, so a notification already in the queue or in retry is not stopped.
- **Queue bound.** When the count of unfinished intents has reached the capacity, the new key is recorded as `FAILED`.
- **Priority.** A lower number goes first, and ties go to the older timestamp (Python `__lt__`, Java `compareTo`).
- **Rate limiter.** A counter per channel with a fixed limit. Nothing resets it (Python `RateLimiter`, Java `RateLimiter`), so after `limit` sends on a channel every later attempt on that channel is limited.
- **Backoff.** After the attempt count rises, the delay is 2 to the power of the attempts, in seconds: 2, 4 and 8 seconds with 3 retries. A notification past the retry limit is dropped from the retry queue.

### Worked example
The numbers are illustrative, and the PUSH channel is wrapped with `wrap_channel` (Python) or `wrapChannel` (Java). Capacity 2, limit 1 on PUSH. Submit k1 and k2 and both are `PENDING`. Submit k3 and it is `FAILED` because 2 intents are open. Submit k1 again and it is `CONFLICT`. The first push send passes the limiter and k1 becomes `COMPLETED`. k2 is then rate limited, waits 2 seconds, is limited again, and so on until the retries run out.

### Failure handling and gaps
- A rate-limited notification never reaches the wrapped channel, so its intent is never marked `FAILED` and the open count is not reduced (Python `wrap_channel`, Java `wrapChannel`). It stays `PENDING` after its retries are used up, and it holds one slot of the capacity.
- The wrapped channel marks `FAILED` only when a send fails and the attempt count has reached the retry limit.
- Duplicate callbacks are ignored once the state is `COMPLETED` or `FAILED` (`process_callback`, `processCallback`).
- The Python service uses one lock. The Java service uses a `ConcurrentHashMap` for intents and an `AtomicInteger` for the count.
- Python v1 and v2 and Java v1 and v2 also have intent states and capacity in `NotificationService`, although PROBLEM.md lists idempotency under v3.
