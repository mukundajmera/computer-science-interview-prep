# Payment Gateway Router - Code Walkthrough

## Class Map (v3-optimized, Java)
- `GatewayRouter`: the orchestrator; `routePayment(PaymentRequest)` runs the idempotency check, strategy selection, and fallback loop.
- `AbstractPaymentGateway`: shared adapter base; `recordMetrics(boolean success, double latency)`, `getSuccessRate()`, and `getAverageLatency()` are all synchronized, and it owns the per-gateway `CircuitBreaker`.
- `CircuitBreaker(failureThreshold, resetTimeoutMs)`: `allowRequest()`, `recordSuccess()`, `recordFailure()` drive the CLOSED / OPEN / HALF_OPEN state machine.
- `DynamicMetricsRoutingStrategy implements RoutingStrategy`: `route(List<PaymentGateway>, PaymentRequest)` filters and ranks candidates.
- Concrete adapters (`StripeGatewayAdapter`, etc.) wrap hypothetical provider SDKs behind the `PaymentGateway` interface.

## Walkthrough by Component
1. **PaymentRequest & PaymentResponse**: These objects encapsulate incoming transaction requirements and standardize outbound results. Statuses include SUCCESS, FAILED, TIMEOUT, and CONFLICT; CONFLICT exists solely for idempotency collisions.
2. **IdempotencyStore**: Uses an `IN_PROGRESS` lock logic to instantly fail conflicting concurrent requests. It caches the final `COMPLETED` or `FAILED` states to respond immediately to safely repeated requests.
3. **Gateway Adapters (`AbstractPaymentGateway`, `StripeGatewayAdapter`, etc.)**: These wrappers around hypothetical provider SDKs contain their own `CircuitBreaker` and success-rate tracking window.
4. **CircuitBreaker**: Manages the `CLOSED`, `OPEN`, and `HALF_OPEN` states. In our basic implementation, it opens after a fixed number of failures and resets after a defined timeout.
5. **GatewayRouter**: The orchestration layer.
   - It intercepts the request, checks the `IdempotencyStore`.
   - Iterates up to `N` times (where `N` is the number of gateways), calling the `RoutingStrategy` to select the best available gateway.
   - If a gateway returns a `SUCCESS`, the loop exits. If it fails with a retryable issue (like a `TIMEOUT`), the loop continues.
   - Finally, the response is pushed to the `IdempotencyStore` and returned.
6. **DynamicMetricsRoutingStrategy**: Filters out unavailable gateways (open circuit breakers) and ranks the rest by their tracked sliding-window success rates and latency.

## Correctness Invariants
- One idempotency key maps to at most one in-flight payment attempt; a second concurrent submission gets CONFLICT, never a second charge attempt.
- A TIMEOUT result is retryable against a different gateway, but the code and the interview answer both treat it as ambiguous, not as proof of failure.
- Circuit breaker state changes are synchronized, so the OPEN decision is made once even under a burst of failures.

## Failure Trace Worth Rehearsing
Stripe times out; the breaker records a failure; the strategy re-ranks; Razorpay succeeds; the idempotency store moves the key to COMPLETED with the Razorpay response. A client retry with the same key then returns that cached response without touching any gateway.

## Reading Order for the Code
1. Start with `AbstractPaymentGateway`: the metrics window and breaker wiring live here, not in the router.
2. Read `CircuitBreaker.allowRequest()` next: it is the gate every attempt passes through.
3. Finish in `GatewayRouter.routePayment`: idempotency first, strategy second, loop third.

## What to Point at in the Room
- The CONFLICT status: proof that concurrent duplicates were designed for, not patched later.
- The synchronized metrics methods: small, boring, and exactly where the races would live otherwise.
- The one-attempt-per-gateway loop bound: no gateway is tried twice for one request, which keeps fallback latency predictable.

## Interview Pacing (45 minutes)
- **0-10m:** Walk the sequence diagram once, naming the ambiguous-timeout rule.
- **10-25m:** Idempotency store states and the adapter/breaker pair.
- **25-35m:** The fallback loop and strategy ranking.
- **35-45m:** Concurrent duplicate-key trace and webhook dedup reuse of the same store.

## Complexity Notes
Idempotency lookup and breaker gating are O(1); strategy ranking is O(G log G) over G gateways, which is trivial at this scale.
Keep the trace concrete: one request, one key, two gateways, three states.
