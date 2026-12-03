# Payment Gateway Router - Design

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Approach](APPROACH.md)
- [Code Walkthrough](CODE-WALKTHROUGH.md)
- [Rubric](RUBRIC.md)
- [Pitfalls](PITFALLS.md)
- [Follow-Ups](FOLLOW-UPS.md)

## System Architecture

The Gateway Router acts as a proxy between incoming payment requests and third-party gateways. Requests flow through the router, pass idempotency checks, get assigned a gateway via the routing strategy, and are monitored by circuit breakers.

### Components and responsibilities

- `GatewayRouter` owns the request lifecycle: idempotency check, gateway selection, the fallback loop, and writing the final state back.
- `PaymentGateway` is the adapter interface; `AbstractPaymentGateway` adds metrics recording, and concrete adapters (Stripe, Razorpay) each simulate one provider.
- `RoutingStrategy` picks the next gateway to try. The health-based strategy filters out gateways whose circuit breaker rejects traffic and picks the highest success rate; the dynamic metrics strategy (v2, v3) breaks ties by lower average latency.
- `IdempotencyStore` maps each idempotency key to IN_PROGRESS, COMPLETED, or FAILED plus the stored response, guarded by one lock (an `RLock` in Python).
- `CircuitBreaker`, one per gateway, stops traffic after repeated failures.

### Data flow

`routePayment` locks the idempotency key first: a completed key returns its cached response, an in-progress key answers CONFLICT. The router then loops over untried gateways, one attempt each, stopping at the first SUCCESS. TIMEOUT is retryable, so the loop moves on; the final response is stored under the key and returned. If every gateway fails or is unavailable, the router returns FAILED with no charge attempt left in flight.

### Data model

There is no database: the store is an in-memory map from key to (state, response), and each gateway keeps a sliding metrics window (10 samples in the Java v3 adapter) of successes and latencies. Breaker state is three fields: state, failure count, and last failure time.

### Scaling and failure handling

Everything is per-process and thread-safe through standard locks, so the unit scales by adding gateways, not by sharing state. A gateway that fails 3 times (the default threshold) opens its breaker for 5000 ms; the next request after that window runs as a HALF_OPEN probe, and a failure re-opens the breaker immediately.

### Trade-offs

Fallback on TIMEOUT risks a double charge when the first gateway actually succeeded; the design accepts this and expects reconciliation, because treating a timeout as a failure under-charges. An in-memory idempotency store is fast but loses dedup state on restart, which the out-of-scope list accepts for a single-process design.

### Worked numbers

With a 10-sample window, one failure after ten successes drops a gateway's success rate from 10/10 = 100% to 9/10 = 90%, so one timeout does not reroute traffic by itself. With 2 gateways and one timeout, one payment costs at most 2 gateway calls before a final answer, and a client retry with the same key costs 0 additional calls because the COMPLETED response is replayed.

## Class Diagram

```mermaid
classDiagram
    class GatewayRouter {
        -List~PaymentGateway~ gateways
        -RoutingStrategy routingStrategy
        -IdempotencyStore idempotencyStore
        +routePayment(PaymentRequest) PaymentResponse
    }
    class PaymentGateway {
        <<interface>>
        +processPayment(PaymentRequest) PaymentResponse
        +getSuccessRate() double
        +recordMetrics(boolean)
    }
    class RoutingStrategy {
        <<interface>>
        +route(List~PaymentGateway~, PaymentRequest) PaymentGateway
    }
    class IdempotencyStore {
        +lockOrCheck(String) boolean
        +getState(String) State
        +update(String, State, PaymentResponse)
    }
    class CircuitBreaker {
        +allowRequest() boolean
        +recordSuccess()
        +recordFailure()
    }
    GatewayRouter --> PaymentGateway
    GatewayRouter --> RoutingStrategy
    GatewayRouter --> IdempotencyStore
    PaymentGateway --> CircuitBreaker
```

## Sequence Diagram: Payment Routing with Fallback

```mermaid
sequenceDiagram
    participant Client
    participant Router
    participant IdempotencyStore
    participant RoutingStrategy
    participant Gateway1
    participant Gateway2

    Client->>Router: routePayment(PaymentRequest)
    Router->>IdempotencyStore: lockOrCheck(idempotencyKey)
    IdempotencyStore-->>Router: locked (IN_PROGRESS)
    
    Router->>RoutingStrategy: route([Gateway1, Gateway2])
    RoutingStrategy-->>Router: Gateway1

    Router->>Gateway1: processPayment()
    Gateway1-->>Router: TIMEOUT
    
    Router->>RoutingStrategy: route([Gateway2])
    RoutingStrategy-->>Router: Gateway2
    
    Router->>Gateway2: processPayment()
    Gateway2-->>Router: SUCCESS
    
    Router->>IdempotencyStore: update(COMPLETED, Response)
    Router-->>Client: PaymentResponse(SUCCESS, Gateway2)
```

## Circuit Breaker State Machine

```mermaid
stateDiagram-v2
    [*] --> CLOSED
    CLOSED --> OPEN : failures >= threshold
    OPEN --> HALF_OPEN : time >= resetTimeout
    HALF_OPEN --> CLOSED : success
    HALF_OPEN --> OPEN : failure
```
