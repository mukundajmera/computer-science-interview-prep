# Code Walkthrough: API Gateway & Middleware Pipeline

This walkthrough maps [`DESIGN.md`](./DESIGN.md) to the `v1-basic` Java and Python implementations, traces a request end to end, summarizes complexity, and outlines how `v2-extended` and `v3-optimized` will evolve.

## How This Project Differs from `api-gateway`

This repository also contains [`../api-gateway/`](../api-gateway/). Both projects model HTTP gateway behavior, but they focus on different architectural lenses:

- **`api-gateway`** models a gateway orchestrator where `ApiGateway` explicitly loops over split `preFilter` / `postFilter` hooks, owns a separate map of per-backend `CircuitBreaker` objects, and focuses on gateway features such as bounded bodies, retry eligibility, deadline propagation, and downstream cancellation.
- **`api-gateway-middleware`** focuses strictly on the **middleware pipeline** (Chain of Responsibility / Interceptor). Every cross-cutting concern—including `CircuitBreakerFilter`—implements the same single `Filter` contract (`doFilter(context, chain)`). Pre-processing, short-circuiting, and reverse-order post-processing all emerge naturally from recursive call-stack unwinding inside `FilterChain`, without the gateway hardcoding filter phases or circuit-breaker lookups.

## Class-by-Class Mapping (`DESIGN.md` to Code)

| Design Component | Java (`java/v1-basic/`) | Python (`python/v1-basic/`) | Responsibility |
|---|---|---|---|
| `RequestContext` | `RequestContext.java` | `context.py` (`RequestContext`) | Framework-agnostic request model (method, path, mutable headers, query params, body) with defensive copies on construction. |
| `ResponseContext` | `ResponseContext.java` | `context.py` (`ResponseContext`) | Mutable response model (status code, headers, body) populated by either a short-circuiting filter or the backend handler. |
| `HttpContext` | `HttpContext.java` | `context.py` (`HttpContext`) | Per-request wrapper pairing `RequestContext`, `ResponseContext`, and an attribute map for inter-filter metadata. |
| `Filter` | `Filter.java` | `filter_chain.py` (`Filter`) | Single-method interceptor contract (`doFilter` / `do_filter`) enabling pre-processing, short-circuiting, and post-processing. |
| `BackendHandler` | `BackendHandler.java` | `filter_chain.py` (`BackendHandler`) | Terminal endpoint contract (`execute`) invoked once all filters call `chain.doFilter(context)`. Python also accepts plain callables. |
| `FilterChain` | `FilterChain.java` | `filter_chain.py` (`FilterChain`) | Per-request cursor over an immutable snapshot of filters plus the target handler. Never shared across threads. |
| `AuthenticationFilter` | `AuthenticationFilter.java` | `authentication_filter.py` (`AuthenticationFilter`) | Checks the `Authorization` header against a set of valid tokens; returns HTTP `401` and omits `chain.doFilter` on failure. |
| `RateLimitingFilter` | `RateLimitingFilter.java` | `rate_limiting_filter.py` (`RateLimitingFilter`) | Thread-safe sliding-window log per client (`X-Client-Id` fallback to `Authorization` or `"anonymous"`) using an injectable millisecond clock; returns HTTP `429` when quota is exhausted. |
| `LoggingFilter` | `LoggingFilter.java` | `logging_filter.py` (`LoggingFilter`) | Records `REQUEST <METHOD> <PATH>` before calling `chain.doFilter` and `RESPONSE <METHOD> <PATH> -> <STATUS> (<ELAPSED>ms)` on stack unwind using an injectable clock. |
| `CircuitBreakerFilter` | `CircuitBreakerFilter.java` | `circuit_breaker_filter.py` (`CircuitBreakerFilter`) | Tracks consecutive downstream `5xx` responses or exceptions; transitions `CLOSED -> OPEN` at threshold, short-circuits with HTTP `503`, and probes `HALF_OPEN -> CLOSED` once `openDurationMs` elapses. |
| `Route` | `Route.java` | `route.py` (`Route`) | Pairs a URL path prefix with route-specific filters and a `BackendHandler`, enforcing path-segment boundaries (`/api/user` does not match `/api/users`). |
| `ApiGateway` | `ApiGateway.java` | `api_gateway.py` (`ApiGateway`) | Matches the longest prefix `Route` (returning structured `404` if unmatched), concatenates global + route filters into a fresh `FilterChain`, and converts uncaught exceptions into structured `500` JSON responses. |
| Demo Entry Point | `ApiGatewayMiddlewareDemo.java` | `demo.py` | Exercises happy path, `401`, `429` + clock recovery, `503` circuit opening, `404`, `500`, and recorded logs. |

## Worked Request Trace

Suppose `ApiGateway` has global filters `[LoggingFilter, AuthenticationFilter, RateLimitingFilter]` and route `/api/orders` with target `ordersHandler`. A client sends `GET /api/orders/42` with `Authorization: Bearer secret-token` and `X-Client-Id: client-1` at clock `t = 1000ms`:

1. **`ApiGateway.handle`**: Matches `/api/orders/42` to `Route("/api/orders")` via longest segment-safe prefix match. Creates a fresh `HttpContext` and `FilterChain([Logging, Auth, RateLimit], ordersHandler)`.
2. **`LoggingFilter` (pre)**: Captures `startMs = 1000`, appends `REQUEST GET /api/orders/42`, calls `chain.doFilter(ctx)`.
3. **`AuthenticationFilter` (pre)**: Looks up `Bearer secret-token` in `validTokens` (`O(1)`). Valid, so it calls `chain.doFilter(ctx)`.
4. **`RateLimitingFilter` (pre)**: Acquires the client lock for `client-1`, evicts timestamps `<= 0`, sees `0 < 2`, appends `1000`, sets `X-RateLimit-Remaining: 1`, and calls `chain.doFilter(ctx)`.
5. **`BackendHandler.execute`**: `FilterChain` reaches `index == filters.size()` and invokes `ordersHandler`, which sets status `200`, `Content-Type: application/json`, and body `{"service":"orders","path":"/api/orders/42"}`.
6. **Stack unwind (post-processing in reverse order)**:
   - `RateLimitingFilter` returns.
   - `AuthenticationFilter` returns.
   - `LoggingFilter` computes `elapsedMs = clock() - 1000` and appends `RESPONSE GET /api/orders/42 -> 200 (0ms)`.
7. **`ApiGateway.handle`**: Returns `ctx.getResponse()` to the caller.

If `AuthenticationFilter` rejects a missing token at step 3, it sets status `401` and returns without calling `chain.doFilter(ctx)`. `RateLimitingFilter` and `ordersHandler` never execute, while `LoggingFilter` still unwinds and logs `RESPONSE GET /api/orders/42 -> 401 (0ms)`.

## Complexity Notes

Let `R` be the number of registered routes, `P` the maximum route prefix length, `F` the number of filters on the matched pipeline, `C` the number of active rate-limited clients, and `L` the number of logged entries:

| Operation | Time Complexity | Space Complexity | Notes |
|---|---|---|---|
| Route matching (`ApiGateway.handle`) | `O(R * P)` | `O(1)` | Linear scan choosing longest segment-boundary prefix. |
| Pipeline dispatch (`FilterChain.doFilter`) | `O(F)` | `O(F)` | Recursive call stack gives reverse-order post-processing. |
| `AuthenticationFilter` | `O(1)` average | `O(T)` | Hash set lookup over `T` valid tokens. |
| `RateLimitingFilter` | `O(1)` amortized | `O(C * maxRequests)` | Each timestamp is enqueued once and evicted once. |
| `CircuitBreakerFilter` | `O(1)` | `O(1)` | Guarded state transitions; downstream runs outside the lock. |
| `LoggingFilter` | `O(1)` pre/post (`O(L)` copy in Java `CopyOnWriteArrayList`) | `O(L)` | Bounded in-memory log for simulation and test assertions. |

## Running the Demo and Tests

### Java (11+)

```bash
# Compile v1-basic into /tmp and run the demo
mkdir -p /tmp/api-gateway-middleware-j
javac -d /tmp/api-gateway-middleware-j 02-lld-projects/api-gateway-middleware/java/v1-basic/*.java
java -cp /tmp/api-gateway-middleware-j ApiGatewayMiddlewareDemo

# Compile and run JUnit 5 tests (requires junit-platform-console-standalone.jar)
mkdir -p /tmp/api-gateway-middleware-jt
javac -cp /path/to/junit-platform-console-standalone.jar:/tmp/api-gateway-middleware-j \
  -d /tmp/api-gateway-middleware-jt \
  02-lld-projects/api-gateway-middleware/java/tests/*.java
java -jar /path/to/junit-platform-console-standalone.jar \
  --class-path /tmp/api-gateway-middleware-j:/tmp/api-gateway-middleware-jt \
  --scan-class-path
```

### Python (3.8+)

```bash
# Run the demo
python3 02-lld-projects/api-gateway-middleware/python/v1-basic/demo.py

# Run tests with unittest or pytest
python3 -m unittest discover 02-lld-projects/api-gateway-middleware/python/tests -v
python3 -m pytest 02-lld-projects/api-gateway-middleware/python/tests -v
```

## What `v2-extended` and `v3-optimized` Add

- **`v2-extended`**: Ordered route pipelines. Every filter carries an explicit integer order, the gateway merges the global filters with a route's own filters once when the route is registered, and the merged list is frozen on the route. The tie-breakers are lower order first, global before route at the same order, and registration order inside one list. Route matching stays prefix-based on path-segment boundaries, so a lookup costs `O(R * P)` for `R` routes of maximum prefix length `P`.
- **`v3-optimized`**: A bounded response-cache filter in the same pipeline. It keeps at most `N` entries, gives each entry a time-to-live, evicts the least recently used entry when full, takes an injectable clock, and keys entries by method, path and the configured Vary-style headers. A hit writes the stored snapshot into the live response and returns without calling the rest of the chain, so the backend is skipped. Only `GET` and only `200` responses are stored.
