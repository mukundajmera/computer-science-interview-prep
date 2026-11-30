# Webhook Dispatcher - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
| --- | --- | --- |
| Concurrency Control | 30% | Correctly uses per-destination semaphores to throttle concurrent requests without deadlocks. |
| Retry & Backoff | 25% | Implements exponential backoff with full jitter accurately. Handles exhausted retries via DLQ. |
| Security | 15% | Correctly implements RFC 2104 HMAC-SHA256 and includes it in headers. |
| Async Dispatch | 15% | Properly uses a worker pool/executor service for non-blocking dispatch. |
| Code Quality | 15% | Clean models, separation of concerns, and thread-safe data structures. |

## Performance bands
- **Strong Hire:** Implements all core capabilities robustly, uses appropriate concurrency primitives, and includes solid test coverage for edge cases like jitter and DLQ.
- **Hire:** Implements the happy path and basic retries, but might miss full jitter or have minor concurrency inefficiencies.
- **No Hire:** Blocks the main thread for dispatch, lacks concurrency controls, or fails to implement HMAC properly.

## Weak vs Strong per Dimension
- **Concurrency control**: weak answers use one global lock or an unbounded pool; strong answers use per-destination semaphores and release permits on every path.
- **Retry & backoff**: weak answers sleep in the worker or skip jitter; strong answers reschedule on a delayed queue with `random(0, base * 2^attempt)` and a capped budget.
- **Security**: weak answers sign a re-serialized payload; strong answers sign the exact transmitted bytes and name the header.
- **Async dispatch**: weak answers block the publisher on delivery; strong answers keep intake O(1) and let the pool absorb delivery latency.
- **Code quality**: weak answers blend routing, signing, and HTTP in one class; strong answers separate dispatcher, worker, crypto, and client.

## Red Flags
- `Thread.sleep` inside the delivery path.
- Retries without a cap or a DLQ destination.
- A semaphore acquired before the try block with no release on failure.
- Treating every non-200 as retryable, including 4xx validation errors.

## Mid-Interview Probes
- An endpoint returns 500 for ten minutes: trace one event through retries, breaker, and DLQ, and say what healthy destinations see meanwhile.
- The receiver rejects every signature: list the three most likely causes in order.
- Retries pile up faster than the pool drains them: what bounds memory, and what is the first metric to add?

## Anchoring a Score
Score the retry implementation on the written formula and the reschedule mechanism, not on the phrase "exponential backoff with jitter".

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner delivers working fan-out with a retry loop. A Staff candidate keeps waiting out of the worker, scopes throttling per destination, signs exact bytes, and frames the DLQ with retention and replay as part of the delivery contract.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Design](DESIGN.md)

## What Separates Levels in Practice
The Hire line is jitter plus reschedule; candidates who sleep in the worker rarely recover the round.

Strong Hire adds the operational frame: bounded queues, DLQ retention, and a replay story for the dead letters.
Weight the hard concurrency signals above polish; a deadlocking pool ends the round.
