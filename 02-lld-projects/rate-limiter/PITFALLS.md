# Rate Limiter - Common Pitfalls

## Common pitfalls
1. Returning only `allow/deny` and omitting retry metadata.
2. Coupling policy lookup with per-key mutable algorithm state.
3. Ignoring fallback behavior during config/store failures.
4. Using wall-clock inconsistently at window boundaries.
5. Treating thread safety as a later optimization.

6. **Assuming v3 is thread-safe end to end.** What goes wrong: per-key state updates are atomic in v3 (Java `AtomicReference` CAS loops, Python `threading.Lock`), but the client-state maps are plain `HashMap` / `dict` in every version of both languages, so two threads creating state for new keys race. How to notice: read the map declaration, not the algorithm. Fix: a concurrent map or a registry-level lock.
7. **Confusing exact and approximate windows.** The v2 `SlidingWindowLog` stores every timestamp in a deque - exact, but memory grows with request count. The v3 `SlidingWindowCounter` keeps two counters (32 bytes per client in both languages' accounting) but estimates the previous window's contribution. Fix: name the algorithm and its cost before claiming accuracy.
8. **Miscomputing the boundary weight.** The v3 counter weighs the previous window by 1 - elapsed/windowSize: 30 s into a 60 s window counts the previous window at 0.5, not in full. Why it happens: the formula looks like it should decay linearly from 1 at the boundary, and it does - candidates just misread which side. Fix: compute one boundary example by hand.
9. **Check-then-consume without one atomic step.** In v1, `TokenBucket.tryAcquire` refills, checks, and decrements as separate steps - fine for v1's stated single-threaded use, wrong under contention. v3 fixes this per key with CAS loops (Java) or a lock (Python). Notice it by asking what two simultaneous `tryAcquire` calls on one key return.
10. **Treating retry metadata as exact.** The token bucket's denied response computes the wait from fractional tokens (time for one token to refill); the sliding counter's `retryAfterMs` is the time to the current window's end, an upper bound, since the weighted estimate can drop earlier. Fix: state what each algorithm's metadata means.

## Why these fail interviews
- They hide product-impacting behavior under load.
- They produce brittle code when policies grow.
- They under-specify contracts needed by API consumers.

## Mitigations
- Standardize result envelope with limit/reset/retry fields.
- Keep policy engine and algorithm state store separated.
- Define fallback mode at design time, not incident time.
- Add same-key concurrent access tests.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Concurrency in LLD](../../00-theory/system-design-fundamentals/concurrency-in-lld.md)
