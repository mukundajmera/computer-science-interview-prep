# Tool Router — Interview Scoring Rubric

Use this rubric to evaluate design quality and implementation thinking consistently for the Tool Router project.

> Related: [PROBLEM](./PROBLEM.md) · [APPROACH](./APPROACH.md) · [DESIGN](./DESIGN.md)

---

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Identifies error handling cases, schema validation needs, and middleware execution order. |
| Domain model quality | 25% | Clean abstractions for `ToolDefinition`, `ParameterSchema`, `ToolRouter`, `Middleware`, and execution results. |
| Routing & Validation | 25% | Robust mapping of tool names to handlers, correct argument extraction, and reliable parameter validation. |
| Error Handling & Metrics | 20% | Structured error responses, resilient handler invocation, and accurate tracking of execution time and call counts. |
| Extensibility & Tests | 15% | Easy addition of tools and middleware without modifying core logic, comprehensive tests for edge cases. |

## Performance bands

- `1/5`: Monolithic router class using large switch/if-else statements, no middleware support, poor error handling, missing schema validation.
- `3/5`: Basic tool registry implemented, but middleware might be tightly coupled or error handling and metric tracking are incomplete.
- `5/5`: Clean Open-Closed architecture for tools and middleware, comprehensive parameter validation, strong typing/schema definitions, and thorough unit tests.

### Worked example: one call through the pipeline

A 5/5 candidate traces a single call end to end: the router looks up the tool by name, validates arguments against the declared `ParameterSchema` (missing or mistyped arguments fail before the handler runs), executes middleware in registration order, invokes the handler, and records execution time and call count whether the call succeeds or raises. A 3/5 trace validates and invokes but loses metrics on the error path; a 1/5 trace is an if-else on the tool name.

### What separates the bands

- **1/5 to 3/5:** the jump is a registry - tools are added by registering a `ToolDefinition`, not by editing a switch statement.
- **3/5 to 5/5:** the jump is Open-Closed middleware - new cross-cutting behavior (logging, auth, rate limiting) plugs in without touching router internals, and execution order is deterministic.
- **Error handling:** a 5/5 answer returns structured errors (unknown tool, invalid arguments, handler failure) that the caller can distinguish, instead of letting exceptions escape.
- **Testing:** strong answers test validation failures, middleware order, and metric accuracy on both success and failure paths.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
