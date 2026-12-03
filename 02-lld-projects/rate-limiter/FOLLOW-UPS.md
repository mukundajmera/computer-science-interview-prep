# Rate Limiter - Follow-Up Questions

## Follow-up questions
1. How would you implement weighted permit consumption without breaking old APIs?
2. How would you protect against hot-key amplification at the gateway layer?
3. How would you roll out policy changes safely across rolling deploys?
4. How would you design hybrid fail-open/fail-closed modes per endpoint tier?
5. How would you validate limiter fairness and false-throttle rates in production?

### Strong-answer outlines

**1. Weighted permit consumption without breaking old APIs.** Outline: add a parallel weighted path instead of changing `allowRequest`. Java v3 and Python v3 ship `WeightedPermitGate` with `tryAcquire(permits, timeoutMs)` and `release(permits)` (Java: `ReentrantLock` + `Condition`; Python: `threading.Condition`), so single-token callers are untouched. Trade-off: a blocking wait smooths bursts but ties up a caller thread; an immediate deny is simpler and shifts retry to the client.

**2. Protecting against hot-key amplification at the gateway.** Outline: keep contention per key. In v3 the per-client state updates atomically (Java `AtomicReference` CAS loops, Python `threading.Lock`), so one hot key never stalls others; a gateway can also shard keys across limiter instances. Trade-off: sharding splits a global limit into per-instance approximations.

**3. Rolling out policy changes safely.** Outline: config is already a runtime input (`RateLimitConfig` is constructor-injected in every version, both languages), so roll out with versioned snapshots and dual-read during the window. Trade-off: while old and new limits coexist, a client can get the sum of both, so overlapping deploys temporarily loosen enforcement.

**4. Hybrid fail-open/fail-closed per endpoint tier.** Outline: make the failure mode a per-policy choice, not a global one. Java v3's `RateLimiter` already splits two modes: a distributed path that delegates to a `DistributedQuotaStore` when one is configured and a local token-bucket path otherwise, which is where per-tier fallback hooks attach. Trade-off: fail-open preserves availability but can over-admit; fail-closed protects the resource but turns a store outage into a request outage.

**5. Validating fairness and false-throttle rates.** Outline: replay logged traffic against each algorithm offline. The v3 sliding window counter is approximate by design (previous window weighted by overlap), so measure how often it throttles earlier than an exact log would. Trade-off: the counter costs O(1) memory per client (32 bytes in both languages' accounting) while the exact v2 log costs memory proportional to request count.

## Variants and extensions
1. Tenant-aware quota hierarchies with inherited defaults.
2. Regional rate limits with reconciliation lag tolerances.
3. Adaptive rate limits driven by error budget or SLO pressure.
4. Pre-flight quota simulation endpoint for clients.

## Interviewer probes to prepare
- "What is the atomic unit of decision in your limiter?"
- "Where do you store state if this becomes distributed?"
- "How do you avoid noisy-neighbor starvation?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
