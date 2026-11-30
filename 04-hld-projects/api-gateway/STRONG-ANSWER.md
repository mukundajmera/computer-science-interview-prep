# API Gateway Strong Answer

A model answer to "design an API gateway," spoken in the structure an interviewer grades: opening frame, contract, the hard trade-offs, and failure traces. Backed by [DESIGN.md](./DESIGN.md) and [architecture.mmd](./diagrams/architecture.mmd).

## Overview
Say: "I will design an API Gateway handling 100k peak QPS, terminating mTLS, validating JWTs via locally cached JWKS, and enforcing distributed rate limits via Redis."

Then frame the axes before drawing anything: "The two constraints that drive every choice are the <10ms P99 added-latency budget and 99.99% availability of the gateway itself. That means no per-request network calls on the hot path - every auth, quota, and routing decision has to be satisfiable from node-local memory."

## Design Contract
Say: "The architecture adheres strictly to the design contract with a stateless Filter Chain intercepting HTTP/2 traffic and routing to HTTP/1.1 microservices, as outlined in [DESIGN.md](./DESIGN.md) and [architecture.mmd](./diagrams/architecture.mmd)."

Walk the chain in order and justify the order: "Auth runs first because rejecting unauthorized traffic is the cheapest exit. Rate limiting runs before any downstream work so abusive clients never consume backend capacity. The circuit breaker wraps only proxy execution, so its state machine measures real downstream health, not policy rejections."

## The Trade-offs, Stated as Costs
Say: "For rate limiting I use Redis Lua token buckets for atomicity, but nodes pre-fetch bounded batches of tokens into local memory. That gives a sub-millisecond hot path and keeps the gateway alive through Redis outages. The cost is bounded quota overshoot - concurrent nodes can each hold unconsumed tokens - which I cap by tier, small for Free, larger for Pro."

Say: "For auth, JWTs are verified in-process against cached JWKS keys. The cost is that key rotation and revocation propagate on the cache refresh interval, which I bound with short token expiry; sensitive routes can still call the Auth Service synchronously."

## Failure Trace
Say: "In a failure trace where a downstream service times out, the Circuit Breaker filter will transition from CLOSED to OPEN, shedding traffic with 503s. It will later transition to HALF-OPEN to test recovery."

Extend it: "While the breaker is OPEN, retries stop entirely - that is what protects the downstream. In HALF-OPEN, a probe trickle decides the next state: success closes the breaker and restores traffic gradually; failure re-opens it for another cooldown. Meanwhile per-route deadlines cap how long any request can occupy a pooled connection, so one slow service cannot drain the fleet's pools."

Second trace: "If Redis itself fails, rate limiting does not fail closed. Nodes fall back to consuming their remaining local token batches with conservative refill, accepting looser quota precision. The gateway's availability requirement outranks quota strictness - I would rather slightly over-serve than take the edge down."

## Error Model
Say: "Each stage owns exactly one client-visible code: `401` from auth, `429` from rate limiting, `503` from an open breaker, `502` for connection refused, `504` for downstream timeout. One code per stage makes dashboards and client retry behavior unambiguous."

## What I Would Defer
Say: "I would defer HTTP/2 all the way to downstreams and strict global rate limiting across regions. Both are real improvements, but neither fits the latency budget or the availability target without per-tenant or per-region quota compromises - I would rather ship the bounded-overshoot model and revisit with traffic data."


## Request Walkthrough, Compressed
Say: "A request hits the load balancer, where mTLS terminates, and arrives at a gateway node over HTTP/2. The auth filter verifies the JWT locally and strips spoofable headers. The rate-limit filter spends one token from the node's local batch. Routing resolves the path to a cluster from the in-memory table. The breaker check either fast-fails or lets proxy execution forward the request over a pooled HTTP/1.1 connection under a per-route deadline."

Say: "Notice what did not happen: no Redis call, no IdP call, no Service Discovery call. Those all happen asynchronously - refilling token batches, refreshing JWKS keys, refreshing the routing table - so a slow dependency degrades freshness, never request latency."

## Sizing, Out Loud
Say: "At 100k peak QPS, even one network round-trip per request per filter would exceed the entire latency budget by itself, and Redis would need to absorb 100k ops per second. Batching collapses Redis traffic to refill frequency, which is orders of magnitude lower, and keeps the shared cluster comfortably inside headroom during the 15x burst."

Say: "Statelessness is what makes the burst story work: any node can serve any request, so auto-scaling only needs capacity headroom, not state migration."

## If Pushed on Precision
Say: "If an interviewer asks whether quotas are exact, the honest answer is no - they are bounded. With batch size B per node, worst-case overshoot is roughly B times the node count per refill window, which I keep small for Free tiers and tolerate for Pro. If a tenant truly needs strict enforcement, I route that tier to per-request Redis decrements and let them pay the latency."


## Probes to Invite, Not Fear

A strong answer invites follow-ups because each one has a prepared landing:

- "What if a node crashes holding tokens?" - that quota is simply wasted; refill windows bound the loss.
- "How do you roll out a new filter?" - config-flagged, canary nodes first, rollback by config version.
- "Why not Envoy?" - a real option; the custom build buys the exact batching filter and a smaller operational surface for this contract.
- "How do you observe the chain?" - per-stage metrics and the one-code-per-stage error model make the failing stage identifiable from dashboards alone.

## Beginner vs Staff
### Beginner
Say: "The API Gateway proxies requests to backend services."
### Staff
Say: "The gateway uses Redis Lua scripts for atomic token bucket operations, but relies on a local token batch cache to meet the <10ms P99 latency target by avoiding Redis network round-trips on every request."

The staff answer is not more components - it is the same components with every network call accounted for and every trade-off priced.

## Closing Line
Say: "The design is a stateless filter chain where every hot-path decision is local, shared state degrades gracefully, and failures shed load instead of amplifying it - that is how the gateway itself meets 99.99%."
