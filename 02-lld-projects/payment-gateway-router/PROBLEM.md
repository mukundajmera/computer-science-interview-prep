# Payment Gateway Router - Problem Statement

## Functional Requirements
- Multi-gateway routing: Support routing payments across Stripe, Razorpay, and Paypal.
- Routing strategies: Support dynamic routing based on gateway health and success rate.
- Idempotency key caching: Implement idempotency deduplication with conflict detection to avoid double charging.
- Circuit breaker: Implement per-gateway circuit breakers to stop traffic to unhealthy gateways.
- Automatic fallback: Provide automatic fallback mechanisms to alternative gateways on retryable failures (e.g. timeouts).
- Webhook event deduplication: Avoid processing duplicate webhook events from gateways.

## Non-Functional Requirements
- High Availability: The router must seamlessly failover when dependencies degrade.
- Low Latency: Gateway selection and idempotency checks must be fast.
- Thread-Safety: Idempotency, circuit breakers, and success rate calculation must be safe for concurrent execution.

## Core Entities
- `PaymentRequest`: Encapsulates transaction ID, idempotency key, amount, currency, and user ID.
- `PaymentResponse`: Encapsulates transaction status (SUCCESS, FAILED, TIMEOUT, CONFLICT), message, and gateway name.
- `PaymentGateway`: Interface for abstracting different providers (Stripe, Razorpay, Paypal).
- `RoutingStrategy`: Strategy interface for dynamically selecting the next gateway to attempt.
- `IdempotencyStore`: Stores states of transactions mapped by idempotency keys to handle duplicates.
- `CircuitBreaker`: Tracks and limits requests to gateways experiencing high failure rates.

## Why This Problem Is Hard
Payments punish the two mistakes other systems forgive: charging twice and charging never. Every design choice here exists to make the retry decision honest.

A timeout from a gateway is not a failed payment; it is an unknown payment. The interview turns on whether the candidate treats it that way.

## Clarifications Worth Asking Up Front
- Retryable versus definitive failures: TIMEOUT is retryable; a card-decline FAILED is not, and fallback must not mask a real decline.
- What a duplicate submission should see: the cached response when completed, CONFLICT when in progress.
- Whether webhook deduplication shares the idempotency store: it does, applied asynchronously.

## End-to-End Scenario
A client submits a payment with idempotency key K. The router locks K as IN_PROGRESS, picks the healthiest gateway, and gets a TIMEOUT.

The fallback loop tries the next gateway and succeeds. K becomes COMPLETED with that response, and every later resubmission of K returns it without a new charge.

Meanwhile the first gateway's failures push its circuit breaker to OPEN, so the strategy stops offering it until a HALF_OPEN probe succeeds.

## Explicitly Out of Scope
- Real provider SDKs and money movement: gateways are simulated adapters.
- Distributed deployments: one process, in-memory stores, thread-safety via standard library constructs.
- Reconciliation with bank settlement files: named as a follow-up, not implemented.

## Assumptions to State
- The router sees enough traffic for success-rate windows to be meaningful per gateway.
- Gateways are independent: one gateway's outage says nothing about the others.
- Clients retry with the same idempotency key, not a new one; a new key is a new payment by definition.

## How to Frame It in the Interview
Open with the state machine: IN_PROGRESS, COMPLETED, FAILED, and the CONFLICT response for collisions.

Then name the one rule everything else serves: never charge twice for one idempotency key, and never silently drop a charge attempt either.
