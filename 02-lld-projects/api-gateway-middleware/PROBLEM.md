# Low-Level Design: API Gateway & Middleware Pipeline

> **See also:** [API Gateway](../api-gateway/PROBLEM.md) - this project focuses on the middleware filter-chain pipeline; the sibling covers the wider gateway, including backend routing and circuit-breaker fault tolerance.

## Problem Statement

Design a simple, extensible API Gateway module focusing on its middleware pipeline (Filter Chain) processing capabilities. 
The system should intercept incoming HTTP requests, process them sequentially through a series of configurable middleware filters, and route the request to a backend handler, returning the response back through the same filters.

The design must map the Filter Chain model and support common gateway functionality such as rate limiting, authentication, payload transformation, and circuit breaking. It should elegantly manage request/response mutation and short-circuiting logic.

## Key Requirements

1. **Middleware Pipeline Execution**: Implement a filter chain (Chain of Responsibility) that can sequentially execute logic before (pre-processing) and after (post-processing) a target handler.
2. **Short-Circuiting**: Middleware must be able to stop the execution chain early (e.g., return a 401 Unauthorized or 429 Too Many Requests) without invoking the downstream backend handler.
3. **Request/Response Objects**: A standardized context/object must be passed through the pipeline allowing filters to read and modify headers, body, or status codes.
4. **Target Routing**: The gateway should route the request to a simulated backend endpoint based on a defined mapping.
5. **Configurability**: Handlers and their associated filters should be dynamic and configurable.

## Constraints & Considerations

* **Architecture Patterns**: Expect to utilize the **Chain of Responsibility**, **Interceptor**, **Proxy**, and **Decorator** design patterns.
* **Extensibility**: It must be easy to add new middleware types (e.g., logging, caching) without altering the core pipeline engine.
* **Exception Handling**: The gateway must catch exceptions thrown in filters or backend handlers and return a structured 500 error rather than crashing.
* **Standard Libraries Only**: The simulation must be implemented purely using built-in standard libraries (Java 11+ / Python 3.8+). Do not use Spring, Flask, Node/Express, etc.

## Why This Is Hard
- The chain has two directions: filters wrap the handler, so post-processing runs in reverse order, and every exit path (success, short-circuit, exception) must traverse it correctly.
- Short-circuiting is easy to get subtly wrong: a rejected request that skips post-filters vanishes from logs and metrics exactly when operators need it most.
- The shared context object is a mutation free-for-all unless the design says who may write what, and when.

## Clarifications to Ask First
- Same filters for every route, or per-route chains? (Per-route is the natural follow-up; the chain builder should not preclude it.)
- What happens when a filter throws? (Structured 500, per the constraints; decide whether post-filters still run.)
- Blocking or async? (Blocking is the baseline; the design should name where async would change signatures.)
- Is the body always in memory? (Baseline yes; streaming is a known extension with real filter casualties.)

## End-to-End Scenario
1. A request arrives; the gateway builds a `RequestContext` and looks up the route for its path.
2. The chain for that route executes pre-filters in order: logging starts a timer, authentication checks the token, rate limiting counts the client.
3. Auth fails: the filter sets a 401 on the context and short-circuits; the backend handler is never invoked.
4. The response unwinds through the post-filters in reverse order, so the logging filter records status 401 and the elapsed time even for the rejected request.
5. Had auth passed, dispatch would call the mapped backend handler, and a thrown exception anywhere would surface as a structured 500 through the same unwind.

## Design Constraints
- Standard libraries only, Java 11+ or Python 3.8+; no web frameworks, per the constraints.
- One mutation surface: filters read and write only through the shared context object.
- New middleware is a new class implementing the filter interface; the pipeline engine never changes.
- Simulated backends: routing maps to handler functions, not live sockets.

## Out of Scope
- Async/reactive execution, streaming bodies, service discovery, and distributed rate limiting (all named follow-ups).
- Real HTTP parsing or network I/O; the gateway operates on request/response objects.

## How to Frame the Answer
Draw the chain as nested wrappers around the handler, then walk three exits through the drawing: success, short-circuit, exception. If all three unwind through the post-filters correctly, the design is right; the individual filters are just content.
