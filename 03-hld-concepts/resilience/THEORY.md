# Resilience: Theory for System Design Interviews

## What is it?

Resilience is a system's ability to keep serving its most important work while parts of it are slow, overloaded, or failing, and to recover without a human. It is about limiting the damage of a failure, not preventing every failure.

This folder holds a deep dive on [cascading failure defense](cascading-failure-defense.md): load shedding, graceful degradation, priority queues, Little's Law, and CoDel. The pattern catalog (circuit breakers, retries, bulkheads, timeouts) lives in [Resilience Patterns](../resilience-patterns/). This page ties them into one model you can reason with.

## Why do we need it?

Large outages are rarely one component dying. They are a small slowdown that spreads:

1. A dependency gets slower, not dead.
2. Callers wait longer, so threads and connections stay occupied.
3. Pools fill, new requests queue, clients time out and retry.
4. Retries multiply the load on the struggling dependency, and it never recovers.

Slow is worse than down, because a fast failure frees resources and a slow one holds them.

## How it works

### The defense layers

| Layer | Mechanism | What it protects |
|---|---|---|
| Per call | Timeout, bounded retries with exponential backoff and jitter | The caller's resources |
| Per dependency | Circuit breaker, bulkhead (separate pools per dependency) | One bad dependency from taking down everything |
| Per service | Concurrency limit, load shedding, priority queues | The service's own capacity |
| Per user journey | Graceful degradation, cached or default answers | The experience when a part is missing |
| Per fleet | Autoscaling with headroom, regional failover | Capacity and blast radius |

### Sizing with Little's Law

In-flight requests L equal arrival rate times time in system: L = lambda x W. A service handling 2,000 requests per second at 50 ms average has 2,000 x 0.05 = 100 requests in flight. If the dependency slows to 500 ms, the same traffic needs 1,000 in flight. A pool of 200 is exhausted within moments, so the concurrency limit should be set near measured capacity, and requests above it rejected immediately rather than queued.

### Retry arithmetic

If every layer retries 3 times and a request crosses 3 layers, one user action can become 3 x 3 x 3 = 27 calls at the bottom. Safer rules: retry at one layer only, cap retries with a budget (for example, retries may add at most 10 percent to request volume), use exponential backoff with jitter, and only retry idempotent operations.

### Load shedding and priority

When demand exceeds capacity, serving everyone slowly serves no one. Shed deliberately:

- Reject excess requests early and cheaply with a clear "try later" response.
- Shed by priority: drop analytics and prefetch before search, and search before checkout.
- Shed on queue wait time, not queue length (the idea behind CoDel), since an old request is probably already abandoned by its client.

### Worked example: slow inventory dependency

Checkout calls inventory. Inventory latency rises from 40 ms to 2 seconds. In order: (1) a 300 ms timeout on the call stops threads from piling up; (2) the circuit breaker opens after, say, 50 percent failures over a 10-second window; (3) a bulkhead keeps the inventory pool from consuming the payment pool; (4) checkout degrades to "reserve at fulfillment" using cached stock instead of failing; (5) low-priority traffic is shed. The breaker half-opens periodically with a few probe requests to test recovery.

## Trade-offs

| Decision | Option A | Option B |
|---|---|---|
| Timeouts | Short: fast failure, more false timeouts | Long: fewer false failures, resources held longer |
| Retries | More: masks blips, amplifies overload | Fewer: protects dependencies, surfaces blips |
| Degradation | Stale or default data: stays up, may be wrong | Hard error: always correct, down more often |
| Shedding | Aggressive: protects core, some users rejected | Conservative: serves more, risks collapse |

## When to use

Every network call, and every service that has an upstream caller it can hurt. The cost of timeouts and limits is tiny compared with an outage.

## When NOT to use

Do not retry non-idempotent writes without idempotency keys, and do not degrade silently where wrong data is worse than no data, such as account balances or medical dosing.

## Common pitfalls

- No timeout, or a timeout longer than the caller's own timeout.
- Retries at every layer, with no backoff or jitter, creating a retry storm.
- Health checks that report healthy while the service cannot do useful work.
- Queues with no bound, which turn overload into latency instead of errors.
- Never testing the failure paths, so the first test is the real outage.

## Key Takeaways

- Slow dependencies cause more outages than dead ones, so bound every wait.
- Size concurrency with Little's Law and reject above it.
- Retry in one place, with backoff, jitter, and a budget.
- Decide in advance what to degrade and what to protect.

## Related concepts

[Cascading Failure Defense](cascading-failure-defense.md), [Resilience Patterns](../resilience-patterns/), [Interview Q&A](INTERVIEW-QA.md), and [Observability](../observability/) for detecting the slowdown early.

## 📊 Diagrams

- [Layered defenses](./diagrams/layered-defenses.mmd) - shows a request passing a concurrency limiter and priority queue, then timeout, circuit breaker, and a per-dependency bulkhead, with a degraded fallback path.
