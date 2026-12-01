# Webhook Dispatcher - Problem Statement

## Overview
Design and implement a Reliable Webhook Dispatcher & Event Delivery Engine. The system accepts events and dispatches them as webhooks to registered subscribers via HTTP. It must handle delivery failures, secure payloads with signatures, and protect destination endpoints from being overwhelmed.

## Requirements

### Core Capabilities
1. **Subscription Management:** Subscribers can be added or removed at runtime. Subscribers listen to specific event topics or patterns.
2. **Security:** Payloads must be signed using RFC 2104 HMAC-SHA256 signature generation. The signature should be included in the `X-Hub-Signature-256` header.
3. **Async Dispatch:** Events should be delivered via an async worker pool dispatch mechanism.
4. **Retry & Backoff:** If a delivery fails, it must be retried using exponential backoff with full jitter to avoid thundering herd problems.
5. **Dead Letter Queue (DLQ):** After exhaustion of the retry budget, failed deliveries must be routed to a DLQ for manual inspection or later reprocessing.
6. **Concurrency Control:** The system must enforce per-destination concurrency throttling/semaphores to prevent overwhelming downstream endpoints.

### Constraints
* Implementation must rely solely on the standard library (no external frameworks or libraries for core logic).
* The solution should include an in-memory queue for task buffering.

## Why This Problem Is Hard
The happy path is five lines; the interview lives in the failure paths. Retries that sleep in the worker, signatures over the wrong bytes, and a global throttle are the three traps the requirements quietly set.

Each requirement exists to counter a real outage mode: jitter counters the thundering herd, semaphores counter the slow-neighbor effect, and the DLQ counters silent data loss.

## Clarifications Worth Asking Up Front
- Which failures retry: 5xx and transport errors retry; most 4xx are terminal; timeouts are ambiguous and still retry with care.
- What "per-destination" means: URL, domain, or subscriber? The design keys semaphores by destination URL.
- What happens at retry exhaustion: DLQ with retention for manual inspection, not deletion.

## End-to-End Scenario
A subscriber registers for `order.created` with a URL and secret. An event arrives; the dispatcher enqueues a task, a worker signs the payload, takes the destination's semaphore, and delivers.

The endpoint returns 500 twice. The task reschedules with jittered backoff, succeeds on the third attempt, and the breaker records a success.

Another endpoint stays down; its tasks exhaust their budget and collect in the DLQ for later reprocessing, while deliveries to healthy endpoints continue unaffected.

## Explicitly Out of Scope
- Durability across process restarts: the queue is in-memory by constraint; a WAL or broker is a named follow-up.
- Real HTTP integrations: the client is abstracted and simulated.
- Ordering guarantees across subscribers: fan-out is independent per subscriber.

## Version Scope
- **v1:** synchronous fan-out to matching subscribers with HMAC signing.
- **v2:** async worker pool, per-destination semaphores, retries with backoff.
- **v3:** full jitter, circuit breaker per destination, persistent DLQ with retention.

## Assumptions to State
- Events are small JSON payloads; payload size limits are out of scope.
- Subscriber changes at runtime are safe while deliveries are in flight; a task snapshot of the subscriber is taken at enqueue time.
- The standard-library constraint is deliberate: concurrency primitives are the subject under test.

## How to Frame It in the Interview
Open with the delivery contract: at-least-once, signed, throttled per destination, and never silently lost.

Then grow the system requirement by requirement, since each one answers a specific outage mode.
