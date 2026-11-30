# API Gateway Architecture Approach

The gateway is a stateless reverse-proxy fleet: every node runs the same ordered filter chain, keeps no per-request state locally, and pushes all shared state (quota counters) to Redis. This approach walks the five subsystems in request order; [DESIGN.md](./DESIGN.md) holds the full contract and [PROBLEM.md](./PROBLEM.md) the requirements.

## 1. Routing & Connection Management
- **Reverse Proxy**: Utilize non-blocking I/O (e.g., Netty/Java or AsyncIO/Python) for connection pooling and efficient proxying. A small event-loop thread set handles tens of thousands of concurrent connections per node, so the fleet scales horizontally without thread-per-connection limits.
- **Protocol Conversion**: Terminate HTTP/2 at the gateway edge to leverage multiplexing, then route to internal microservices via HTTP/1.1 over pooled keep-alive connections. Down-conversion is safe because upstream pools are bounded and persistent; per-route timeouts cap how long a slow downstream can hold a pooled connection.
- **Routing Table**: Path and host prefixes resolve to downstream clusters via Service Discovery; the table lives in memory on each node and refreshes asynchronously, so lookups never block the request path.

## 2. Distributed Rate Limiting
- **Token Bucket**: Implemented via Redis Lua scripts to ensure atomic decrements across distributed gateway nodes. Keys are namespaced per client and tier, so Free and Pro tenants carry different limits.
- **Local Token Caching**: To reduce Redis roundtrips and latency, gateway nodes pre-fetch and cache small batches of tokens locally. This is the core trade-off: strict global precision is exchanged for a sub-millisecond hot path and survival of Redis outages, with overshoot bounded by capping batch size per tier.
- **Degraded Mode**: When Redis is unreachable, nodes consume their remaining local batches with tighter refill caps rather than failing open or closed; the gateway's own 99.99% availability target outranks quota strictness.

## 3. Security, Auth, and Edge Termination
- **JWT Validation**: Gateway verifies JWT signatures locally using public keys fetched and cached periodically from an Auth Service JWKS endpoint. Validation is pure local cryptography, which removes the identity provider from the hot path entirely.
- **mTLS & CORS**: Hardware/software load balancers in front of the gateway handle mTLS termination. Gateway manages CORS preflight headers and sanitizes incoming headers before forwarding, so callers cannot spoof internal identity metadata.
- **Revocation**: Sensitive routes may call the Auth Service for revocation checks; ordinary routes trust the cached JWKS plus short token expiry.

## 4. Resilience and Traffic Management
- **Circuit Breaking**: Implements the Netflix Hystrix state machine model (CLOSED, OPEN, HALF-OPEN) to prevent cascading failures to struggling backend services. The breaker trips on rolling failure-rate thresholds, sheds with fast `503`s while OPEN, and admits probe traffic in HALF-OPEN.
- **Retry & Shedding**: Employs retry budgets with exponential backoff and jitter for transient errors. Drops non-critical traffic when global load sheds, preserving capacity for checkout-class routes during bursts.
- **Timeouts**: Every hop carries an explicit deadline; downstream timeouts surface as `504`, connection refusals as `502`, keeping the error model mapped one-to-one to filter stages.

## 5. Filter Chain Model (Filter Pattern)
- Request lifecycle flows through an extensible pipeline: `AuthFilter -> RateLimitFilter -> RoutingFilter -> CircuitBreakerFilter`.
- Order is deliberate: authentication rejects unauthorized requests cheapest, rate limiting runs before any downstream work, and the circuit breaker wraps only the actual proxy execution.
- Each filter is independently configurable from the control plane, which is how new policy (e.g., request signing) rolls out without redeploys.


## Request Lifecycle

1. TLS/mTLS terminates at the load balancer; the request arrives at a node over HTTP/2.
2. `AuthFilter` verifies the JWT against cached JWKS keys and scrubs spoofable headers; failures exit with `401`.
3. `RateLimitFilter` consumes one token from the local batch (refilling from Redis via Lua when empty); exhaustion exits with `429`.
4. `RoutingFilter` resolves the path prefix to a downstream cluster from the in-memory table and picks a healthy instance.
5. `CircuitBreakerFilter` checks the breaker for that downstream; OPEN exits with `503` immediately.
6. Proxy execution forwards over a pooled HTTP/1.1 connection with the route's deadline; refusal maps to `502`, timeout to `504`.
7. Response headers are normalized, metrics emitted per stage, and the connection returns to the pool.

## Capacity Sketch

- At 100k peak QPS with the <10ms P99 added-latency budget, each filter must stay in the sub-millisecond range; that is why every per-request decision is local memory or local crypto.
- Non-blocking I/O lets a modest node count absorb the 15x burst pattern, with auto-scaling adding nodes because no state ties requests to machines.
- Redis traffic is a small fraction of request QPS thanks to batching, keeping the shared cluster well inside its headroom.

## Design Contract

- This approach implements the design contract in [DESIGN.md](./DESIGN.md): stateless nodes, the five-stage chain, local JWKS validation, and batched Redis rate limiting are non-negotiable; buffer sizes, thresholds, and pool widths are tunable.

## Failure Trace

- Two traces dominate the design: a Redis outage (rate limiting degrades to local batches, gateway stays up) and a downstream brownout (breaker trips, retries stay budgeted, `503`s shed load). Both are covered stage by stage in [PITFALLS.md](./PITFALLS.md).

## Beginner vs Staff

### Beginner
- Describes the gateway as "a proxy with rate limiting" and reaches for per-request Redis calls.
### Staff
- Leads with the latency budget, explains why every hot-path decision (JWKS cache, token batches, pooled connections) removes a network call, and states what each trade-off costs.
