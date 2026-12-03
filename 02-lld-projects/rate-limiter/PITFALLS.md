# Rate Limiter - Common Pitfalls

## Common pitfalls
1. Returning only `allow/deny` and omitting retry metadata.
2. Coupling policy lookup with per-key mutable algorithm state.
3. Ignoring fallback behavior during config/store failures.
4. Using wall-clock inconsistently at window boundaries.
5. Treating thread safety as a later optimization.

6. **Assuming v3 is thread-safe end to end.** What goes wrong: Java v3's per-key state updates are atomic (`AtomicReference` CAS loops), but Python v3's token bucket is unsynchronized like v1, and the client-state maps are plain `HashMap` / `dict` in every version of both languages, so two threads creating state for new keys race. How to notice: read the map declaration, not the algorithm. Fix: a concurrent map or a registry-level lock.
7. **Confusing exact and approximate windows.** Java v2's `SlidingWindowLog` stores every timestamp in a deque - exact, but memory grows with request count. Java v3's `SlidingWindowCounter` keeps two counters (32 bytes per client) but estimates the previous window's contribution; both Python files exist with the same design but fail to import. Fix: name the algorithm, the language, and its cost before claiming accuracy.
8. **Miscomputing the boundary weight.** The Java v3 counter (and the Python file, which fails to import) weighs the previous window by 1 - elapsed/windowSize: 30 s into a 60 s window counts the previous window at 0.5, not in full. Why it happens: the formula looks like it should decay linearly from 1 at the boundary, and it does - candidates just misread which side. Fix: compute one boundary example by hand.
9. **Check-then-consume without one atomic step.** In v1, `TokenBucket.tryAcquire` refills, checks, and decrements as separate steps - fine for v1's stated single-threaded use, wrong under contention. Java v3 fixes this per key with CAS loops; Python v3's token bucket stays unsynchronized like v1 (the only Python lock is in the unused `SlidingWindowCounterState`). Notice it by asking what two simultaneous `tryAcquire` calls on one key return.
10. **Treating retry metadata as exact.** The token bucket's denied response computes the wait from fractional tokens and carries it in `resetTimeMs` (Java v3 derives `retryAfterMs` from it; Python's 3-field result has no retry field at all); the Java v3 sliding counter's `retryAfterMs` is the time to the current window's end, an upper bound, since the weighted estimate can drop earlier. Fix: state what each algorithm's metadata means, per language.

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
