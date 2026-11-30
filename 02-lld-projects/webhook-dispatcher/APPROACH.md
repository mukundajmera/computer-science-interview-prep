# Webhook Dispatcher - Approach

## Core Patterns
- **Publisher-Subscriber (Pub/Sub):** Manages registrations and routes incoming events to appropriate subscribers.
- **Worker Pool:** A pool of background threads consumes tasks from an internal queue, allowing asynchronous dispatch without blocking publishers.
- **Concurrency Throttling:** Utilizes semaphores on a per-destination (URL/Domain) basis to limit concurrent outbound requests.

## Step 1: Fix the Delivery Contract
- Subscribers register a URL, a secret, and a topic filter; events matching the filter produce one `WebhookTask` per subscriber.
- Delivery is at-least-once: retries plus a DLQ, never silent loss.
- Per-destination concurrency is capped so one slow endpoint cannot starve the others.

## Key Mechanisms
1. **Security (HMAC-SHA256):** Each outgoing request generates a cryptographic hash of the JSON payload using the subscriber's secret. It is sent via `X-Hub-Signature-256`.
   - Sign the exact bytes transmitted; any re-serialization invalidates the signature.
2. **Exponential Backoff with Full Jitter:**
   `sleep = random_between(0, base_delay * 2^attempt)`
   This spreads out retry attempts, reducing load spikes on recovering downstream services.
   - Retries are rescheduled, not slept: the worker thread returns to the pool and a delayed queue holds the retry.
3. **Dead Letter Queue (DLQ):** A secondary queue or storage mechanism that captures events which failed all delivery attempts.
   - The v3 code ships `PersistentDlq(retentionDays)`, so exhausted deliveries survive for manual inspection and later reprocessing.

## Design Decisions
- **In-Memory Concurrency:** To meet the standard library constraint, we will use built-in concurrency primitives (like `Semaphore` and `ExecutorService` in Java, or `threading` and `ThreadPoolExecutor` in Python).
- **Mock HTTP Client:** For the sake of the exercise, HTTP delivery will be simulated or abstracted behind an interface that can throw exceptions, return 500s, or return 200s to test backoff and fast-path behavior.
- **Failure Taxonomy:** A `DeliveryResult(statusCode, success)` separates transport errors, 5xx (retryable), 4xx (usually terminal), and 2xx (done), so the retry policy is a decision, not a default.
- **Per-Destination Protection:** `DestinationSemaphoreMap` hands one semaphore per destination URL; the v3 `CircuitBreaker(failureThreshold, cooldownMs)` adds a second layer that stops hammering a consistently failing endpoint.

## Time-Boxed Plan (45 minutes)
- **0-10m:** Requirements, delivery contract, and the component sketch.
- **10-25m:** Models, subscription manager, queue, and worker pool.
- **25-35m:** HMAC signing, semaphore acquisition, retry with jitter, DLQ routing.
- **35-45m:** Failure traces: thundering herd without jitter, slow destination, signature mismatch.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Retry waiting | Delayed queue, not `Thread.sleep` | Sleeping workers exhaust the pool under load. |
| Throttle scope | Per-destination semaphore | A global limit lets one sick endpoint block healthy traffic. |
| Backoff shape | Exponential with full jitter | Deterministic delays re-synchronize the herd. |
| Failure end state | DLQ with retention | Exhausted deliveries stay inspectable instead of vanishing. |

## Risks to Name Early
- `Thread.sleep` inside the worker is the classic pool-exhaustion bug; reschedule instead.
- Dynamic destination URLs make the semaphore map grow without bound; key by registrable domain or bound the map.
Name the failure taxonomy before writing the retry branch; it decides the code's shape.
Keep every mechanism anchored to a named class in the tree.
