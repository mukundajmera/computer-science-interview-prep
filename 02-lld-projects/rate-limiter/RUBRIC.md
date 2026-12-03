# Rate Limiter - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Identifies key dimensions (scope, key, fallback mode, metadata) |
| API contract quality | 20% | Returns stable, rich decision contract |
| Algorithm architecture | 25% | Clean strategy/factory split with testable algorithm units |
| Correctness and concurrency | 25% | No over-admission under contention; atomic state updates |
| Extensibility and communication | 15% | Clear local-to-distributed evolution path |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: "limit requests per user." Solid: asks about keys, scopes, fallback mode, and metadata. Strong: also asks which algorithm properties matter (burst allowance vs exactness) and notes the versions here answer differently - v1 single-threaded token bucket, v2 exact log, v3 approximate counter.
- **API contract quality.** Weak: returns a boolean. Solid: returns allowed, remaining, reset, and retry-after, as the v2/v3 `RateLimitResult` builder does in both languages. Strong: states what each field means per algorithm, including that retry metadata is exact for the bucket and an upper bound for the counter.
- **Algorithm architecture.** Weak: one class with if/else per algorithm. Solid: a strategy interface plus factory, as v2/v3 ship (`RateLimitAlgorithm`, `RateLimiterFactory`). Strong: adds a new algorithm (say fixed window) without touching the limiter, and explains the weighted-permit gate as a separate scarcity primitive.
- **Correctness and concurrency.** Weak: "synchronize everything." Solid: identifies per-key atomicity - Java v3 CAS loops on `AtomicReference`, Python v3 `threading.Lock` per state. Strong: also catches that the client-state maps are plain `HashMap`/`dict` in every version, so key creation itself races, and proposes the fix.
- **Extensibility and communication.** Weak: "put it in Redis." Solid: walks v1 to v3 as single-threaded, multi-algorithm, then concurrency- and memory-hardened. Strong: grounds the distributed step in Java v3's existing split between the local token-bucket path and the `DistributedQuotaStore` delegation, naming the language for each claim.

## Performance bands
- `1/5`: hard-coded limiter with boolean-only output.
- `3/5`: working limiter with one algorithm and partial metadata.
- `5/5`: race-safe design, clean boundaries, and practical scale/failure tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Movie Ticket Booking rubric](../movie-ticket-booking/RUBRIC.md)
