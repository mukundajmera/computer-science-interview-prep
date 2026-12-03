# Webhook Dispatcher - System Design

## Architecture

1. **Dispatcher Engine:** The main entry point. Accepts events and places delivery tasks onto an internal queue.
2. **Subscription Manager:** Stores subscriber configurations, including target URL, secret for HMAC, and topic/regex filter.
3. **Worker Pool:** Consumes from the internal queue.
4. **Delivery Task:** Represents a pending dispatch. Keeps track of its current attempt count.
5. **HTTP Dispatcher (Abstracted):** Generates the HMAC-SHA256 signature, acquires the destination-specific semaphore, and performs the outbound HTTP call.

## Component Interactions
1. Client publishes `Event(topic="order.created", payload={"id": 123})`.
2. `DispatcherEngine` looks up subscribers matching the topic.
3. For each subscriber, a `WebhookTask` is created and queued.
4. A worker thread picks up the task.
5. The worker calculates the HMAC signature.
6. The worker attempts to acquire a permit from the destination's semaphore.
7. Upon acquiring, the HTTP call is simulated.
8. If success (200 OK), task completes.
9. If failure, attempt count increments. If `attempt <= max_retries`, a new delayed task is scheduled using exponential backoff with full jitter. If exhausted, it routes to the DLQ.

### Data model and state ownership
- `Event`: `topic` plus a small JSON payload map; the unit of fan-out.
- `Subscriber`: `id`, `endpoint` URL, HMAC `secret`, and a compiled `topicRegex`; the delivery `host` is parsed from the endpoint.
- `WebhookTask`: an event/subscriber snapshot with its own `attempt` counter and retry constants (`maxRetries = 5`, `baseDelayMs = 100`, `maxDelayMs = 5000` in both languages).
- The dispatcher owns the subscriber map, one `Semaphore` per destination host, one `CircuitBreaker` per endpoint (v3: threshold 5 failures, 5000 ms cooldown), and the `PersistentDlq` (7-day retention marker).

### Scaling, failure handling and worked numbers
The worker pool bounds live deliveries; retries wait in a scheduler (Java `ScheduledExecutorService`, Python timer/queue), so no thread sleeps while holding a worker. Full-jitter backoff draws `random(0, min(5000, 100 * 2^attempt))`, so per-attempt ceilings are 200, 400, 800, 1600 and 3200 ms; the expected total wait before the DLQ is about (200+400+800+1600+3200)/2 = 3100 ms. A breaker that opens fast-fails tasks into the same retry path without spending an outbound call. Only 5xx and transport failures (status 0) count toward the breaker; 4xx does not. Signature verification rejects timestamps older than the max age and allows 5 seconds of future skew; Python compares with `hmac.compare_digest`, Java with string equality.

## Class Diagram

This diagram restates the five parts listed under "Architecture" and the steps under "Component Interactions". Relationships are inferred from those steps.

```mermaid
classDiagram
    class DispatcherEngine
    class SubscriptionManager {
        target URL
        HMAC secret
        topic or regex filter
    }
    class WorkerPool
    class WebhookTask {
        attempt count
    }
    class HttpDispatcher {
        HMAC-SHA256 signature
        per-destination semaphore
    }

    DispatcherEngine --> SubscriptionManager : looks up subscribers
    DispatcherEngine --> WebhookTask : creates and queues
    WorkerPool --> WebhookTask : consumes
    WorkerPool --> HttpDispatcher : signs and sends
```

Failed tasks are rescheduled with backoff or sent to the dead letter queue, as described in step 9 above; the design text does not name a class for the queue.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Approach](APPROACH.md)
- [Rubric](RUBRIC.md)
- [Pitfalls](PITFALLS.md)
- [Follow-Ups](FOLLOW-UPS.md)

## 📊 Diagrams

- [Delivery and retry flow](./diagrams/delivery-and-retry-flow.mmd) - shows an event fanned out to matching subscribers, queued as delivery tasks, signed and sent by workers under a per-destination limit, retried with exponential backoff and jitter, and dead-lettered when attempts run out.
