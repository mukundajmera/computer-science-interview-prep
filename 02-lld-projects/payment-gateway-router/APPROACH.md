# Payment Gateway Router - Approach

## Entity Identification
- **Gateway Abstraction**: The core of the system uses the Adapter pattern via the `PaymentGateway` interface to standardize the behavior of various third-party gateways (Stripe, Razorpay, Paypal).
- **Routing Strategy**: A Strategy pattern defines `RoutingStrategy`. The v3 code implements `DynamicMetricsRoutingStrategy`, which filters out gateways whose circuit breakers reject traffic and picks among the rest using tracked metrics (success rate and average latency).
- **Idempotency Store**: A centralized store holding mappings from idempotency keys to states (IN_PROGRESS, COMPLETED, FAILED) and stored `PaymentResponse`s.
- **Circuit Breaker**: Implementing a state machine with CLOSED, OPEN, and HALF_OPEN states to gracefully fail when a gateway is unresponsive.

## Design Patterns Used
- **Adapter Pattern**: To standardize external payment providers.
- **Strategy Pattern**: To cleanly separate routing algorithms.
- **State Machine**: For managing both idempotency states and circuit breaker states.

## Request Flow (mirrors the DESIGN sequence diagram)
1. `routePayment(request)` first calls `IdempotencyStore.lockOrCheck(key)`.
2. A fresh key is marked IN_PROGRESS; a completed key returns the cached response; an in-progress key answers CONFLICT.
3. The routing strategy ranks the gateways; the router tries them in order, up to one attempt per gateway.
4. A retryable failure (TIMEOUT) moves to the next candidate; SUCCESS ends the loop.
5. The final outcome is written back to the idempotency store and returned to the client.

## Success Rate Tracking
Gateways track their successes and failures using a sliding window. This enables dynamic routing strategies to prioritize healthier gateways or failover entirely when the success rate dips below thresholds.
- In the v3 code, `AbstractPaymentGateway.recordMetrics(success, latency)` is synchronized, and `getSuccessRate()` reads the same window.
- `CircuitBreaker(failureThreshold, resetTimeoutMs)` gates traffic: OPEN rejects immediately, HALF_OPEN admits a probe.

## Thread-Safety Plan
- Idempotency: atomic lock-or-check, never get-then-put.
- Metrics: synchronized recording on the gateway adapter.
- Breaker state: synchronized transitions so two threads cannot both half-open a gateway.

## Time-Boxed Plan (45 minutes)
- **0-10m**: Requirements, entities, and the ambiguity rule (a timeout is not a failure).
- **10-25m**: Gateway adapter + circuit breaker + idempotency store skeletons.
- **25-35m**: `GatewayRouter` fallback loop with the strategy interface.
- **35-45m**: Concurrent duplicate-key test walk-through and the double-charge discussion.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Duplicate handling | Atomic lock-or-check with IN_PROGRESS | A second in-flight submission gets CONFLICT instead of a second charge. |
| Fallback trigger | Retryable statuses only (TIMEOUT) | A definitive decline must not be retried on another gateway. |
| Health signal | Sliding-window success rate + breaker | Recent behavior matters more than lifetime averages. |
| Provider coupling | Adapters own all SDK-shaped code | The router never imports a provider type. |

## Risks to Name Early
- Timeout ambiguity: failing over can double-charge; state it and describe reconciliation.
- Breaker flapping: HALF_OPEN probes must be limited, or a recovering gateway gets stampeded.
Anchor every claim to a named class; the design lives or dies on specifics.
