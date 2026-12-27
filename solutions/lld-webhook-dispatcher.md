# 🏆 Coach Answer: Webhook Dispatcher — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 50 minutes

## The problem in one minute

Design a thread-safe webhook dispatcher that fans out published events to matching subscribers with HMAC-SHA256 signatures, exponential backoff retries, per-host concurrency limits, per-destination circuit breakers, and a bounded dead-letter queue (`PersistentDlq`, e.g., capacity 7). The focus is reliable at-least-once delivery while isolating slow or failing endpoints from healthy ones.

## Requirements to confirm

- **Functional:** Expose `addSubscriber(Subscriber)` and `publish(Event)` on `WebhookDispatcher`; filter subscribers by `topicRegex`; sign payloads with the subscriber's HMAC `secret`; route exhausted deliveries to `PersistentDlq`.
- **Non-functional:** Bound worker threads and retry scheduling; cap concurrent outbound calls per destination host; trip a `CircuitBreaker` on consecutive failures to prevent thundering herds; cap DLQ capacity to prevent unbounded memory growth.

## Core design

`WebhookDispatcher` coordinates six core types: `Event` (`topic` and `payload` map), `Subscriber` (endpoint URL, HMAC `secret`, `topicRegex`), `WebhookTask` (delivery attempt with retry count), `HttpClient` (outbound abstraction), `PersistentDlq`, and `CircuitBreaker`.

When `publish(Event)` runs, matching subscribers receive a `WebhookTask` queued to a bounded worker pool (`ExecutorService` in Java, `threading` with bounded queues in Python). Workers sign payloads via HMAC-SHA256 and invoke `HttpClient`. In `v3-optimized`, per-host `Semaphore` limits bound concurrent connections to each destination, while a per-endpoint `CircuitBreaker` short-circuits requests when a host repeatedly fails. Failed tasks schedule exponential-backoff retries via `ScheduledExecutorService` until they succeed or move to `PersistentDlq`.

## Key trade-offs

- **At-least-once delivery with destination idempotency vs. exactly-once coordination:** Network retries can duplicate webhooks, so payloads carry an idempotency key (such as `order_id`) rather than paying distributed transaction overhead.
- **Per-host `Semaphore` and `CircuitBreaker` vs. a shared global worker pool alone:** Without per-host isolation, one slow endpoint exhausts all worker threads and starves healthy subscribers.
- **Bounded `PersistentDlq` vs. unbounded retry/failure storage:** Capping DLQ size (e.g., 7) protects process memory under prolonged outages, at the cost of needing eviction or overflow handling.

## Failure modes and follow-ups

- **Sustained HTTP 500 from a subscriber:** Each 500 increments the task's retry count and schedules exponential backoff; after consecutive failures, the endpoint's `CircuitBreaker` trips to `OPEN`, failing subsequent attempts immediately without wasting outbound network calls.
- **Thundering herd on recovery:** Exponential backoff plus `OPEN` circuit-breaker short-circuiting prevents workers from hammering a recovering host simultaneously.
- **No-match events:** If an `Event` topic matches no subscriber's `topicRegex`, it is dropped immediately with zero outbound calls.

## Go deeper

The complete, authoritative guide for this interview is located at: **[Webhook Dispatcher Strong Answer](../02-lld-projects/webhook-dispatcher/STRONG-ANSWER.md)**.
