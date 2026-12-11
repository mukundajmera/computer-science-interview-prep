# Common Pitfalls: API Gateway & Middleware

When designing an API Gateway middleware pipeline, candidates frequently make the following mistakes.

## 1. Tight Coupling in the Gateway
Instead of building a flexible chain, candidates might hardcode the middleware logic directly into the gateway's routing loop.
*   **Anti-Pattern**:
    ```java
    public void routeRequest(Request req) {
        if (!auth(req)) return 401;
        if (!rateLimit(req)) return 429;
        log(req);
        Response res = target.execute(req);
        return res;
    }
    ```
*   **Why it's bad**: This violates the Open/Closed Principle. Every time a new middleware is needed, or the order needs to change, the core gateway code must be modified and redeployed.

## 2. One-Way Filters (No Post-Processing)
Candidates often design filters that can only act *before* the backend handler executes.
*   **Anti-Pattern**: The `FilterChain` iterates through all filters, and only *then* calls the handler. The filters cannot inspect the final response.
*   **Correction**: The `doFilter` method should pass the `chain` itself. The filter calls `chain.doFilter()`, waits for it to return, and then executes its post-processing logic.

## 3. Ignoring State and Concurrency
Middleware like Rate Limiters and Circuit Breakers must maintain state (e.g., token buckets, failure counts) across multiple concurrent requests.
*   **Anti-Pattern**: Using standard `int` counters or `HashMap` in a multi-threaded environment.
*   **Correction**: State within singleton filters must use concurrency primitives (e.g., `ConcurrentHashMap`, `AtomicInteger`, or `threading.Lock`).

## 4. Poor Context Abstraction
Tying the system too closely to a specific transport protocol or framework implementation.
*   **Anti-Pattern**: Passing a raw socket or a mock `HttpServletRequest` through the chain.
*   **Correction**: Create a clean, framework-agnostic `HttpContext` object that encapsulates only the necessary data (headers, body, URI, status code).

## 5. Unhandled Exceptions Breaking the Chain
If a filter or the target handler throws an unexpected exception, it might crash the thread or the entire gateway if not caught properly.
*   **Correction**: The gateway engine (or a specialized top-level Error Filter) must wrap the execution chain in a `try/catch` and translate exceptions into standard 500 HTTP responses.

## 6. Treating Registration Order as the Design
Once filters can be registered from several places, the order they run in becomes an accident of who registered first.
*   **Anti-Pattern**: Concatenating a global list with a route list and hoping the result is sensible, so moving one line in startup code silently puts logging after the backend call.
*   **Correction**: Give every filter an explicit integer order and sort the merged list. Document the tie-breakers, because "same order" will happen: a stable sort plus a rule for global-before-route keeps the result predictable. v2 of this unit does exactly that and pins each rule with a test.

## 7. Rebuilding the Pipeline on Every Request
*   **Anti-Pattern**: Sorting the global and route filters inside the request path. The sort cost is small, but the real damage is that the pipeline can change between two requests to the same route whenever an operator registers a filter.
*   **Correction**: Merge and sort once, when the route is registered, and freeze the result on the route. A route then runs the same chain for its whole life, which is what makes an incident reproducible. The trade-off is deliberate: a filter added later does not apply to routes that already exist, so registration has to happen before the routes go live, or the routes have to be re-registered.

## 8. Assuming the Ordering Rules Cover Short-Circuits
*   **Anti-Pattern**: Believing that ordering alone guarantees authentication runs before anything expensive. Order only decides sequence; a filter that returns without calling `chain.doFilter` stops everything after it, so a cheap filter placed too early can mask the ones behind it.
*   **Correction**: Put authentication and rate limiting at low orders, keep logging at a higher order so it observes short-circuits, and test that a denied request never reaches the backend. A short-circuit also means post-processing in the filters that already ran still executes as the stack unwinds.

## 9. Duplicate or Missing Orders With No Visibility
*   **Anti-Pattern**: Two filters sharing an order by accident and nobody noticing, because the only evidence is a behaviour change in production.
*   **Correction**: Name every registration and log the merged pipeline when a route is registered. A duplicate order is legal, but it should be a decision an operator can see, not a surprise found during an incident.
