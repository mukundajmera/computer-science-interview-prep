# Strong Answer

**Pacing Target:** 45 minutes

## 1. Requirements (5 mins)
**Say:** "Let's align on the requirements. We need a multi-channel dispatcher handling user preferences, priority levels, rate limits, and exponential backoff retries."

## 2. Component Design & APIs (10 mins)
**Say:** "We define an entry API `dispatchBasedOnPreference` (or `dispatch_based_on_preference` in Python) that checks a `UserPreferenceMatrix` and queues the `Notification`. The `RateLimiter` checks channel capacity. The worker thread runs `processOne` (or `process_one`)."
*(See [CODE-WALKTHROUGH.md](./CODE-WALKTHROUGH.md) for details)*

## 3. Concurrency Defense (10 mins)
**Say:** "We use a thread-safe priority queue and atomic operations (like `AtomicInteger` in Java or explicit locks in Python) to ensure thread-safe capacity checking in the rate limiter."
*(See [PITFALLS.md](./PITFALLS.md) for counterexamples)*

## 4. Failure & Retry Trace (10 mins)
**Say:** "If a channel is rate-limited or fails, the message is placed in a retry queue with an exponential delay based on attempt count. Once `maxRetries` is reached, it is dropped."

## 5. Deployment Reality vs. Simulation (10 mins)
**Say:** "This implementation is an in-memory proof sketch. In a deployed system, we would replace the memory queues with Kafka/RabbitMQ, the in-memory preferences with Redis, and the single-node rate limiter with a distributed counter (e.g., Redis Lua script)."
*(See [FOLLOW-UPS.md](./FOLLOW-UPS.md) for extensions and [RUBRIC.md](./RUBRIC.md) for evaluation)*

## The Idempotency Story (weave into sections 1-2)
**Say:** "Before any routing, I record a delivery intent keyed by event, recipient, and channel. A retry or a duplicate submission with the same key finds the existing intent instead of creating a second one. That gives at-most-one recorded intent per key, without claiming exactly-once delivery from an external provider."

## Facts to Have on Call
- Intent is recorded before routing, so every later outcome (suppressed, queued, sent, failed) has one home.
- Rate limiting lives between dequeue and send; a blocked attempt goes to the retry queue, not back to the front of the priority queue.
- Exponential backoff delays grow with the attempt count, and `maxRetries` is the hard stop.
- A duplicate provider callback is a no-op because the intent is already in a terminal state.

## Failure Modes to Volunteer
- Provider timeout: outcome unknown; the intent stays open and the retry path decides, rather than guessing sent or failed.
- Queue overflow: a bounded queue rejects with a recorded failed intent; nothing is silently dropped.
- Unsubscribe racing an in-flight retry: the priority order (unsubscribe wins) must be stated, not discovered.

## Beginner vs Staff
A beginner wires channels to a queue and adds a retry loop. A Staff candidate leads with idempotency and the intent store, treats every provider answer including success as suspect, and keeps the simulated boundary explicit instead of borrowing production promises.

## Closing Line
"The contract is at-most-one recorded intent per key and honest state under every provider behavior; delivery itself stays at-least-once by the nature of external channels."

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| In-memory queues and intent store | Lost on restart | Simulation scope; the swap to Kafka/Redis is named, not hidden. |
| Retry drop after `maxRetries` | A notification can go unsent | The failed intent is recorded, so nothing vanishes silently. |
| Per-channel rate limits | Head-of-line waiting behind a throttled channel | Respecting provider limits is the stated requirement. |

## What Not to Claim
- No exactly-once external delivery; providers retry and callbacks duplicate.
- No durable state; everything here is an in-memory proof sketch with deterministic fixtures.
- No priority guarantee under sustained HIGH-priority floods.
