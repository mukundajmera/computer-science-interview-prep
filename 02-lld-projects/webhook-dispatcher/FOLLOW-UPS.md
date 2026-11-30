# Webhook Dispatcher - Follow-Up Questions

## Follow-up questions

1. **How would you scale this to multiple nodes?**
   - Use a distributed message broker (like Kafka or RabbitMQ) instead of an in-memory queue to share tasks across worker nodes. Use Redis or a database for distributed rate limiting/semaphores.
   - *Expected direction:* each current in-memory component gets a named distributed replacement: queue to broker, semaphore map to Redis counters, DLQ to durable storage. The task model survives unchanged.

2. **How do you handle strictly ordered event delivery?**
   - Group events by an aggregation key (e.g., `user_id`) and ensure all events for that key are routed to the same partition/worker, processing them sequentially.
   - *Expected direction:* ordering is per key, not global; one consumer per partition preserves it while other keys run in parallel.

3. **What happens if the dispatcher crashes with pending events in the queue?**
   - With an in-memory queue, data is lost. For durability, events must be persisted to a write-ahead log (WAL) or durable queue before acknowledgment.
   - *Expected direction:* acknowledge intake only after persistence, and re-drive from the log on restart; the at-least-once contract then survives crashes.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: broker-based scale-out, per-key ordering, WAL durability.
- **Senior** probes state: distributed semaphores, exactly where signing secrets live, retry-state placement.
- **Staff** probes boundaries: which guarantees survive a crash, and what the DLQ reprocessing flow looks like operationally.

## Variants and extensions
- **Circuit Breaker:** Instead of just retrying, implement a circuit breaker that stops sending requests entirely to a destination that fails consistently.
  - *Status:* implemented in v3 (`CircuitBreaker` with CLOSED / OPEN / HALF_OPEN per destination); discuss tuning the failure threshold and cooldown rather than the concept.
- **Batching:** Allow subscribers to receive multiple events in a single HTTP request to reduce overhead.
  - *Expected direction:* batch by destination with a size or time bound; the signature then covers the batched payload, and partial failures split the batch for retry.

## Interviewer probes to prepare
- "Show me exactly how you calculate the backoff delay."
  - *Direction:* write the formula: `sleep = random(0, base * 2^attempt)`, cap it, and explain why full jitter beats decorrelated jitter for recovering endpoints.
- "What happens if a destination URL is dynamically generated for each request? Will your per-destination semaphore map grow indefinitely?"
  - *Direction:* yes it would; key by registrable domain, bound the map, or expire idle semaphores.

## Probes Worth Volunteering
- Signature correctness under re-serialization: sign the exact bytes on the wire, not a re-rendered object.
- Retry storms after a long outage: jitter spreads the herd, and the breaker holds it back while the endpoint is still down.
- DLQ reprocessing: replayed deliveries are just new tasks, so at-least-once applies again.

## Beginner vs Staff
A beginner wires a retry loop with `sleep`. A Staff candidate separates waiting from working, keeps throttling per destination, and treats the DLQ as an operational tool with retention and replay, not a graveyard.

## How to Run the Discussion
Anchor each scale answer to the component it replaces: broker for the queue, Redis for semaphores, durable store for the DLQ.

Ordering, durability, and scale are the same question asked three ways: where does delivery state live, and who can see it after a crash.

## Signals Interviewers Listen For
- "Per key, not global" on ordering without prompting.
- A named replacement for every in-memory structure when scaling.
- DLQ replay described as re-enqueueing tasks, closing the loop.
Depth on one extension beats naming all of them.
The dynamic-URL semaphore probe is the sleeper question; prepare it.
