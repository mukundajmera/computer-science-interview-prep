# Payment Gateway Router - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | Strong signal |
| --- | --- | --- |
| **Idempotency** | 30% | Thread-safe locks (`IN_PROGRESS` vs `COMPLETED`), proper conflict detection, returning cached transaction IDs for duplicates. |
| **Failover/Fallback** | 25% | Clean iteration loop attempting multiple gateways upon provider timeouts or 500s. |
| **Health Tracking** | 25% | Encapsulated Circuit Breaker logic and moving average success rate calculation without tight coupling. |
| **Extensibility** | 20% | Adding new gateways (like Paypal) or new routing strategies (like cost-based routing) without modifying the core router. |

## Performance bands

- **Hire**: The system correctly deduplicates requests, implements a clear adapter pattern for gateways, correctly routes based on metrics, and demonstrates a functional circuit breaker and fallback loop.
- **Leaning Hire**: Missing some optimization or minor thread-safety concerns in sliding window calculations, but the core abstractions and failure handling are present.
- **No Hire**: Hits hard failure gates.

## Hard failure gates
- Duplicate charges on identical idempotency keys (No thread safety or locking).
- Unhandled gateway failovers (No loop, single failure cascades to client).
- Cascading timeouts without circuit breaker.

## Weak vs Strong per Dimension
- **Idempotency**: weak answers check-then-set non-atomically; strong answers describe the three states and the CONFLICT response for in-flight collisions.
- **Failover**: weak answers retry everything including declines; strong answers classify retryable versus definitive outcomes and bound attempts at one per gateway.
- **Health tracking**: weak answers hardcode a gateway order; strong answers rank by a bounded recent window and explain how a recovered gateway re-enters rotation.
- **Extensibility**: weak answers add a gateway by editing the router; strong answers show a new adapter plus registration, nothing else.

## Mid-Interview Probes
- Submit the same key twice concurrently: what does each caller receive, and which line guarantees it?
- Stripe returns TIMEOUT, Razorpay succeeds, then Stripe's webhook says the charge went through: what state does the system hold, and what fixes it?
- A gateway recovers after an hour OPEN: trace its path back into rotation.

## Anchoring a Score
Score the fallback classification on code, not vocabulary: "retryable" must be an explicit branch, or the double-charge gate is open.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner ships the happy path with a try/catch around one gateway. A Staff candidate opens with the idempotency state machine, treats timeouts as ambiguous rather than failed, and volunteers reconciliation as the resolution for ambiguity.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Design](DESIGN.md)

## What Separates Levels in Practice
Leaning Hire candidates build the breaker and the loop; Hire candidates get the duplicate key right under concurrency.

The top band adds honesty about timeouts: candidates who invent certainty ("just check if it went through") without a mechanism score lower than candidates who name the ambiguity and reconcile.
Use the probes to separate rehearsal from understanding; rehearsed answers break on the webhook-after-timeout probe.
Score what the loop does on a TIMEOUT, not what the diagram says it does.
Band thresholds steer the conversation; they are rubric artifacts, not measurements.
Weigh the hard gates above the dimensions; a gate failure ends the round regardless of polish.
