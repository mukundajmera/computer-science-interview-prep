# Rate Limiter System

## Problem statement
Design an interview-grade rate limiter that enforces per-client request limits with clear metadata, predictable behavior under concurrency, and a path from single-node to distributed enforcement.

## Requirements and constraints

### Functional requirements
1. Evaluate `allow`/`deny` decisions per client key and policy.
2. Support multiple algorithms (`TokenBucket`, `SlidingWindowLog`, `SlidingWindowCounter`).
3. Return structured result metadata (`remaining`, `retry_after`, `reset_at`).
4. Support endpoint-specific overrides and safe default policy behavior.
5. Allow policy composition across scopes (global, tenant, client, endpoint).

### Non-functional requirements
- Constant-time hot-path decisions for common policies.
- Thread-safe updates for shared client state in `v3-optimized`.
- Memory-aware state model for high-cardinality keyspaces.
- Deterministic behavior for local tests.

### Constraints and assumptions
- In-memory state for LLD scope; no external datastore required for core versions.
- Single-process monotonic clock assumption in local implementation.
- Config and algorithm selection are runtime inputs, not compile-time forks.
- Failure behavior must be explicit (`fail-open`, `fail-closed`, or hybrid).

## Core entities
| Entity | Responsibility |
|---|---|
| `RateLimiter` | Primary API for request evaluation |
| `RateLimitAlgorithm` | Strategy contract for limit computation |
| `RateLimitConfig` | Policy parameters and defaults |
| `RateLimitResult` | Decision + metadata returned to caller |
| `ClientState` | Per-key mutable state used by algorithm |

### Concrete example scenarios

1. **Token bucket burst (v1-v3, both languages).** With a custom config of capacity 10 and refill 5 tokens/second (0.005 per ms; note `per_second(5)` would build capacity 5, not 10), 10 requests at once drain the bucket and are all allowed; the 11th is denied with a wait of about (1 - 0) / 0.005 = 200 ms for one token to refill. After 2 idle seconds the refill adds 0.005 x 2000 = 10 tokens, so the bucket is full again at its capacity of 10.
2. **Sliding window counter at a boundary (Java v3; the Python v3 file carries the same formula but fails to import, so this behaviour is unreachable in Python).** Window 60 s, limit 100; the previous window saw 80 requests and we are 30 s into the current one, so the previous window weighs 1 - 30/60 = 0.5 and the estimate is 80 x 0.5 + current count. With 55 requests in the current window the estimate is 95, so the next request is allowed as number 96; the estimate is an approximation, not an exact count.
3. **Weighted permits (v3, both languages).** A gate with 10 permits where a write costs 3 admits three writes (9 permits); a fourth write blocks in `tryAcquire(3, timeoutMs)` until a release or the timeout returns false.

## Concurrency and scarcity expectations
- Updates for the same key are serialized or made atomic.
- No over-admission during concurrent check/update operations.
- Scarce resources (tokens/permits/window budget) are released or refilled safely.

## Scoring rubric
See [RUBRIC.md](./RUBRIC.md).

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Variants and extensions
1. Weighted request cost (e.g., read=1, write=3).
2. Burst-sensitive endpoint policies with custom cooldown behavior.
3. Hybrid local + remote quota enforcement.
4. Dynamic config rollout with versioned snapshots.

## Version roadmap
| Version | Scope |
|---|---|
| `v1-basic` | Token bucket + basic allow/deny |
| `v2-extended` | Multi-algorithm strategy + richer result contract |
| `v3-optimized` | Concurrency-safe updates + memory-efficient counters |

## Cross-links
- [Concurrency in LLD](../../00-theory/system-design-fundamentals/concurrency-in-lld.md)
- [Strategy pattern](../../01-design-patterns/behavioral/strategy/)
- [Factory method pattern](../../01-design-patterns/creational/factory-method/)
- [Movie Ticket Booking project](../movie-ticket-booking/)
- [Job Scheduler project](../job-scheduler/)
