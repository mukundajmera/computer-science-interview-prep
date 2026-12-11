# Follow-Up Questions: API Gateway

If a candidate finishes the core design quickly, use these follow-up questions to test the depth of their knowledge.

## 1. Dynamic Routing & Discovery
**Question**: "Currently, the routing table is static. How would you modify the system to dynamically route requests based on service discovery (e.g., integrating with a service registry like Consul or Eureka)?"
*   **What to look for**: Introduction of a `ServiceLocator` or `RoutingStrategy` interface. The `ApiGateway` would query this component rather than a static map. Discussion on caching the routing table locally and subscribing to updates to avoid hitting the registry on every request.
*   **Expected direction**: the local cache is the load-bearing detail; a gateway that calls the registry per request has just moved the bottleneck and added a failure mode.

## 2. Global vs. Route-Specific Filters
**Question**: "Right now, every route executes the same filter chain. How would you design the system so that some filters apply globally (e.g., Logging), while others only apply to specific routes (e.g., Auth only on `/api/secure`)?"
*   **What to look for**: Splitting filter configuration. The `Route` object might contain a list of route-specific filters. The `FilterChain` builder would merge a list of global filters with the route-specific ones before execution.
*   **Expected direction**: the merge must have a defined order (globals first, route-specific after, or vice versa) and the chain should be built per route at config time, not reassembled per request.

## 3. Asynchronous / Non-Blocking Execution
**Question**: "This design uses blocking I/O (each request blocks a thread until the response is ready). How would you modify the filter chain to be fully asynchronous (reactive)?"
*   **What to look for**: Changing the return type of `doFilter` and target handlers from `void` (or `Response`) to `Future<Response>` (Java) or using `async/await` (Python). Discussing how threads are released back to the pool while waiting for backend I/O.
*   **Expected direction**: short-circuiting survives async unchanged (a failed filter completes the future immediately); the subtle part is exception propagation through the chain, which must still produce the structured 500.

## 4. Retries and Timeouts
**Question**: "How would you implement a retry mechanism and request timeouts within this architecture?"
*   **What to look for**: A `RetryFilter` or `TimeoutFilter`. 
    *   **Retry**: The filter loops around `chain.doFilter()`, catching specific exceptions (like 503s or IO errors) and retrying the chain a set number of times.
    *   **Timeout**: Wrapping the `chain.doFilter()` execution in a construct that interrupts the thread or cancels the future if it takes longer than $X$ milliseconds.
*   **Expected direction**: retry placement matters: a retry filter sits around everything downstream of it, so retries re-run later filters; and only idempotent, duplicate-eligible requests should retry. Timeouts compose with the circuit breaker, which should count them as failures.

## 5. Streaming Payloads
**Question**: "Currently, the `RequestContext` loads the entire body into memory. How would you handle uploading a 5GB file through the gateway?"
*   **What to look for**: Changing the `body` field from a `String` or `byte[]` to an `InputStream` (Java) or generator/iterator (Python). Recognizing that filters can no longer read the entire body without consuming the stream, requiring specific stream-cloning or chunk-based processing middleware.
*   **Expected direction**: this invalidates body-inspecting filters (logging, transformation) unless they process chunks; the candidate should name which filters survive streaming unchanged (auth, rate limiting) and which must be redesigned.

## 6. Rate Limiting Algorithms
**Question**: "What algorithm would you use for the rate limiting filter, and what are the trade-offs?"
*   **What to look for**: Token bucket (smooth bursts, simple state), sliding window log (precise, memory-heavy), or fixed window counters (cheap, boundary spikes). Per-client state keyed by API key or IP.
*   **Expected direction**: the choice is a burst-policy statement; the candidate should say what happens to a client at 2x the limit under each algorithm, not just name one.

## 7. Circuit Breaking at the Gateway
**Question**: "Where does circuit breaking fit in this pipeline, and what should it count as a failure?"
*   **What to look for**: A breaker placed around the backend dispatch (not the whole chain), counting only downstream failures (5xx, timeouts) and never gateway-generated rejections (401, 429). The OPEN state short-circuits like any filter, returning a structured error.
*   **Expected direction**: attribution is the whole answer: the backend pays only for its own failures, and the breaker is a filter with state, not a wrapper around the gateway.

## Variants and Extensions

The unit's [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) section "What `v2-extended` and `v3-optimized` Add" describes what those folders actually contain:
- `v2-extended` orders every filter by an explicit integer, merges the global and route filters once at registration, and freezes the result on the route.
- `v3-optimized` adds a bounded response-cache filter: a size cap with least-recently-used eviction, a per-entry TTL, an injectable clock, and a key of method, path and the configured Vary-style headers.

Neither folder changes route matching, and neither adds payload transformation. Those were sketched in an earlier version of this doc and were never built; they are not promises of work in progress.

## Probes Worth Volunteering
- Filter order is a security property: authentication before routing, rate limiting before expensive work, logging on every exit including short-circuits.
- The `RequestContext` is the only mutation surface: filters that share state outside it break the pipeline's reasonability.

## Mid vs Senior vs Staff
- **Mid** probes features: retries, timeouts, per-route filters, rate limiting algorithms.
- **Senior** probes the pipeline's semantics: async propagation, streaming bodies, filter merge order.
- **Staff** probes the operational edge: discovery caching, what breaks when the registry is down, and which filters must stay synchronous forever.

## Beginner vs Staff
A beginner answers each question with a new filter. A Staff candidate answers each by locating it in the pipeline: what runs before it, what it may short-circuit, what state it owns, and what it costs per request.
