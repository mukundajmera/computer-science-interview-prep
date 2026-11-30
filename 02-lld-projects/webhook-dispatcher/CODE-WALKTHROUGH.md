# Webhook Dispatcher - Code Walkthrough

## Python Implementation

- `models.py`: Defines `Event`, `Subscriber`, and `WebhookTask`.
- `crypto.py`: Implements `generate_hmac_signature(secret, payload)`.
- `http_client.py`: An interface/mock for HTTP delivery.
- `dispatcher.py`: The `WebhookDispatcher` class handles pub/sub, queuing tasks, and managing the worker pool.
- `worker.py`: The core logic for processing a task, implementing the semaphore acquisition, HMAC generation, error handling, and backoff/DLQ routing.

## Java Implementation

- `Event.java`, `Subscriber.java`: Core models; `Event(topic, payload)` is the unit of fan-out.
- `WebhookDispatcher.java`: Manages the concurrent task queue and executor service.
- `WebhookTask.java`: Implements `Runnable`, containing the logic for delivery, HMAC calculation, retry (with `Math.random()` jitter), and DLQ logic.
- `DestinationSemaphoreMap.java`: Manages a concurrent map of Semaphores keyed by destination URL to restrict outbound concurrency.

## v3 Additions (Java)
- `HttpClient.java`: the abstraction behind which real or fake HTTP lives, so tests inject 200s, 500s, and timeouts deterministically.
- `DeliveryResult(statusCode, success)`: the typed outcome the retry policy branches on.
- `CircuitBreaker(failureThreshold, cooldownMs)`: `allowRequest()`, `recordSuccess()`, `recordFailure()`; CLOSED / OPEN / HALF_OPEN per destination.
- `PersistentDlq(retentionDays)`: the dead-letter store exhausted tasks land in, with a retention policy instead of an unbounded pile.

## One Event, End to End
1. The client publishes `Event("order.created", {"id": 123})`.
2. The dispatcher matches subscribers by topic and enqueues one `WebhookTask` each.
3. A worker dequeues a task, computes the HMAC-SHA256 signature over the payload with the subscriber's secret.
4. The worker checks the destination's circuit breaker, then acquires that destination's semaphore permit.
5. The `HttpClient` performs the call; the `DeliveryResult` decides the branch.
6. Success records a breaker success and completes. Failure increments the attempt count: within budget, the task is rescheduled with full-jitter backoff; exhausted, it lands in the DLQ.

## Correctness Invariants
- The signature covers exactly the bytes sent; signing a different serialization is a silent auth failure at the receiver.
- Retry waiting never occupies a worker thread; the pool size bounds live deliveries, not pending retries.
- Semaphore permits are released on every path, including exceptions, or the destination freezes permanently.

## Reading Order for the Code
1. Start with the models to fix the vocabulary: event, subscriber, task.
2. Read the worker/task run method next; every requirement lands in that one method.
3. Finish with the semaphore map and breaker: the two layers of destination protection.

## Interview Pacing (45 minutes)
- **0-10m:** Models and subscription matching, one event fanned out by hand.
- **10-25m:** Worker lifecycle: sign, gate, acquire, send, branch on `DeliveryResult`.
- **25-35m:** Retry scheduling with the jitter formula written out, then DLQ routing.
- **35-45m:** Two failure traces: herd without jitter, and a leaked semaphore permit.
Trace one task through a 500, a retry, and a success to show the whole lifecycle.
Point at the permit release in a finally-style path; it is where outages hide.
The run method of the task is the whole interview in one function.
