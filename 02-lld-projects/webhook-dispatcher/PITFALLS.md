# Webhook Dispatcher - Common Pitfalls

Each pitfall pairs a failure signal with its root cause and mitigation. These map one-to-one onto the problem's requirements, so the interview usually walks straight through them.

## 1. Thread Exhaustion / Blocking
- **Signal:** The system becomes unresponsive under high load or when downstream services are slow.
- **Root Cause:** Using an unbounded thread pool or holding threads while waiting for long exponential backoffs instead of rescheduling the task asynchronously.
- **Mitigation:** Use a bounded thread pool and a delayed queue (or separate scheduler thread) for retries rather than `Thread.sleep()` in the worker thread.

## 2. Global Concurrency Limits Instead of Per-Destination
- **Signal:** A slow destination slows down delivery to all other healthy destinations.
- **Root Cause:** Using a single global lock or semaphore for all outbound HTTP requests.
- **Mitigation:** Use a `ConcurrentHashMap` of `Semaphore` objects keyed by the destination domain/URL.

## 3. Incorrect Full Jitter Implementation
- **Signal:** Retries still cluster together causing thundering herds.
- **Root Cause:** Implementing pure exponential backoff (`delay = base * 2^attempt`) without randomizing the delay.
- **Mitigation:** Ensure the delay is `random(0, base * 2^attempt)`.

## 4. Unsafe Payload Modification
- **Signal:** HMAC signature validation fails on the receiver side.
- **Root Cause:** Serializing the JSON payload differently on the sender and receiver, or modifying the payload after signing.
- **Mitigation:** Sign the exact byte array/string representation that will be transmitted.

## 5. Leaked Semaphore Permits
- **Signal:** A destination accepts fewer and fewer deliveries until it stops entirely, with no errors logged.
- **Root Cause:** Acquiring a permit but failing to release it on an exception path.
- **Mitigation:** Release in a finally-style block on every exit path; add a metric on available permits.
- **Validation:** Inject throwing HTTP clients and confirm permit counts return to full.

## 6. Unbounded Retry Queues and DLQ
- **Signal:** Memory climbs during a long downstream outage and the process OOMs.
- **Root Cause:** Retries and dead letters accumulate with no bound or retention policy.
- **Mitigation:** Bound queues, and give the DLQ a retention window (the v3 `PersistentDlq` takes `retentionDays`).
- **Validation:** Sustain a full outage and watch memory stay flat.

## Pattern Across the Six
Every pitfall is a resource-discipline bug: threads, permits, memory, or exact bytes mismanaged under failure. The requirements list reads like a checklist precisely because each item fixes one of these.

## How to Use These in the Room
Lead with pitfall 1 (sleeping workers); it is the most common real outage and the fastest credibility win.

Follow with pitfall 5 (leaked permits): rarer, subtler, and the one that separates candidates who have operated systems from those who have only built them.

## Rehearsal Traces
- Two workers, one permit, one exception: walk the permit count line by line.
- Ten thousand retries due at the same second: show what jitter does to the arrival curve.
Each mitigation is already in the v3 tree; point at it.
Six pitfalls, one theme: discipline under failure.
Rehearse the signature-mismatch trace aloud; it is pure detail work.
The validation lines double as a test plan for the fake client.
