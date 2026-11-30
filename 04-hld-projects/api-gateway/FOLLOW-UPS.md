# API Gateway Follow-ups

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): stateless filter-chain nodes, local JWKS validation, Redis Lua token buckets with local batching, Hystrix-style circuit breaking, HTTP/2 edge with HTTP/1.1 upstream.

## Mid Level

1. **How do you handle configuration updates (new routes, new quotas) without restarting nodes?**
   *Direction: Configuration lives in a control plane, not in node files. Nodes poll or watch for config versions and hot-reload routing tables and quota maps; rollouts are versioned so a bad config can be rolled back. Beginners say "restart the fleet"; the expected answer is dynamic reload with versioning.*

2. **How do we prevent retry storms across the entire gateway?**
   *Direction: Three cooperating mechanisms: retry budgets (a cap on retry share of traffic), exponential backoff with jitter (desynchronizes retry waves), and circuit breakers (stop hammering a known-bad downstream entirely). Retries alone at 100k QPS guarantee a storm.*

3. **Why terminate HTTP/2 at the edge but speak HTTP/1.1 to downstreams?**
   *Direction: Clients get multiplexing and header compression at the edge; internally, HTTP/1.1 over pooled keep-alive connections is simpler and universally supported by microservices. The conversion cost is bounded by persistent upstream connection pools.*

4. **What does each error code in the model actually mean, and which filter emits it?**
   *Direction: `401` from Security (JWT invalid), `429` from Rate Limit (quota exhausted), `503` from Circuit Breaker (OPEN, fast-fail shedding), `502` from Proxy Execution (connection refused), `504` from Proxy Execution (downstream timeout). One code, one stage.*

## Senior Level

5. **Redis is down. What happens to rate limiting - and to the gateway?**
   *Direction: The gateway must not fail with Redis. Nodes fall back to locally cached token batches with conservative caps, trading quota precision for availability; the 99.99% availability requirement applies to the gateway itself. State the precision loss explicitly rather than claiming nothing changes.*

6. **How precise is the rate limit given local token batching, and where does the error come from?**
   *Direction: Not strictly precise. Nodes pre-fetch batches (e.g., 50 tokens), so quota enforcement has bounded overshoot: concurrent nodes can each hold unconsumed tokens, and a crashing node wastes its remainder. Bound it by capping batch size per tier; the trade-off - latency and Redis survival versus strict global precision - is deliberate.*

7. **Walk the circuit breaker through a downstream brownout, minute by minute.**
   *Direction: Timeouts accumulate; the rolling failure rate crosses threshold (e.g., 50%); breaker trips CLOSED -> OPEN and requests fast-fail with `503`, shedding load so the downstream can recover; after a cooldown, HALF-OPEN admits a probe trickle; success closes the breaker, failure re-opens it. Key point: the breaker protects the downstream and frees gateway resources simultaneously.*

8. **How do you keep the <10ms P99 added-latency budget while doing auth, rate limiting, and routing?**
   *Direction: Everything on the hot path is local: JWT verified in-process against cached JWKS, tokens consumed from local batches, routing from an in-memory map, proxying over pooled connections. Redis and Service Discovery are asynchronous maintenance paths, not per-request calls.*

9. **A premium tenant demands a strict, no-overshoot quota. Can the current design serve them?**
   *Direction: Yes, by paying latency: route that tenant's tier to per-request Redis Lua decrements (strictly atomic) instead of local batches, or size their local batch to 1. The architecture supports per-tier policy; the answer is a per-tenant cost/precision choice, not a redesign.*

## Staff Level

10. **Design the multi-region story: what changes for rate limiting and JWT validation across regions?**
    *Direction: JWT validation is already decentralized - JWKS caching works per region. Rate limiting is the hard part: a single Redis cluster becomes a cross-region latency and availability problem. Options: per-region quotas (split tenant quota by region weight, accepting looser global limits) or asynchronous quota reconciliation. Strict global real-time limiting across regions is not compatible with the latency budget - say so.*

11. **How does the gateway protect itself, not just downstreams?**
    *Direction: Self-protection layers: connection and heap bounds, per-route concurrency limits, load shedding of non-critical traffic under saturation, and backpressure to the L4/L7 balancer. A gateway that sheds nothing falls over at 15x burst exactly when it is needed most.*

12. **What would make you replace the custom gateway with Envoy (or vice versa)?**
    *Direction: Envoy brings xDS dynamic configuration and a mature filter ecosystem; custom brings exact-fit business logic like batched token pre-fetch and simpler operations for this design contract. The honest axis: operational maturity and team size versus fit and control. Beginners pick by brand; the expected answer weighs control-plane complexity against the specific filters the design needs.*

13. **How do you roll out a new filter (say, request signing) safely across the fleet?**
    *Direction: Behind a config flag, canary nodes first, with the error model extended deliberately (a new rejection code must not collide with existing stage semantics). Watch the P99 budget and false-rejection rate per stage; roll back by config version, not redeploy.*

## Design Contract

- Explores extensions to the design contract in [DESIGN.md](./DESIGN.md) without breaking it: filter order, statelessness, and the local-batch rate-limiting pattern are fixed.

## Failure Trace

- Questions 5 and 7 exercise the two core failure stories: Redis outage (degraded-precision rate limiting) and downstream brownout (breaker state machine). Expected answers include detection signals, not just state transitions.

## Beginner vs Staff

### Beginner
- Might answer configuration updates with simple polling, and resilience with "add retries".
### Staff
- Proposes event-driven push for config, budgets-plus-jitter-plus-breakers for retries, and frames strict-vs-batched quotas as a per-tenant economic decision.
