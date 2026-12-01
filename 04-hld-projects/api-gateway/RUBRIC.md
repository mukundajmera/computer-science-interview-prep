# API Gateway Rubric

Scored criteria for evaluating a candidate's design, calibrated to [DESIGN.md](./DESIGN.md). Each criterion lists what weak and strong answers look like. Score 0 (missing), 1 (weak), 2 (strong) per criterion; 10+ of 14 is a hire signal for senior.

## Criteria

1. **Filter-chain architecture.**
   - Weak: monolithic gateway or ad-hoc middleware with no stated order.
   - Strong: ordered chain (Security/Auth -> Rate Limit -> Routing -> Circuit Breaker -> Proxy Execution) with justification for the order - auth first to reject cheaply, rate limiting before proxying to protect downstreams.

2. **JWT validation at the edge.**
   - Weak: per-request calls to the identity provider or a central auth service.
   - Strong: local JWKS caching (~1 MB), in-process signature validation, background key refresh; identifies the hard-dependency trap.

3. **Distributed rate limiting under the latency budget.**
   - Weak: per-request Redis decrements, or purely local counters with no global view.
   - Strong: Redis Lua token bucket plus bounded local batch pre-fetch; states the precision trade-off and bounds the overshoot with per-tier caps.

4. **Resilience to downstream failure.**
   - Weak: retries as the whole answer, or no failure handling.
   - Strong: circuit breaker state machine (CLOSED/OPEN/HALF-OPEN), retry budgets with jittered backoff, fast `503` shedding, and the minute-by-minute brownout story.

5. **Statelessness and horizontal scale.**
   - Weak: session affinity, local routing tables, or state that couples requests to nodes.
   - Strong: no node-local state; Redis for shared counters, Service Discovery for routing, control plane for config; 15x bursts handled by auto-scaling.

6. **Error model discipline.**
   - Weak: generic 500s or codes reused across stages.
   - Strong: one code per stage (`401`/`429`/`503`/`502`/`504`) with the emitting filter named for each.

7. **Performance engineering of the proxy path.**
   - Weak: no connection management; fresh upstream connections per request.
   - Strong: pooled HTTP/1.1 upstream connections behind the HTTP/2 edge, per-route timeouts, quantified P99 added-latency budget (<10ms).

## Scoring Guide

- **0-5:** Design would not survive the stated load; missing the core distributed-systems moves.
- **6-9:** Solid skeleton but silent on at least one of: rate-limit precision trade-off, breaker mechanics, or the Redis-outage story.
- **10-14:** Interview-ready. Handles the failure traces quantitatively and frames strictness-vs-latency as a deliberate choice.

## Design Contract

- Rubric criteria map one-to-one to sections of [DESIGN.md](./DESIGN.md); a design that breaks the contract (filter order, statelessness, batched rate limiting) caps at 1 on the affected criteria.

## Failure Trace

- Criteria 3 and 4 are where failure reasoning shows up: candidates who have operated systems give detection signals and numbers; candidates reciting patterns stop at state names.

## Beginner vs Staff

### Beginner
- Scores 2 on criteria 1 and 5, loses points on 3 and 4.
### Staff
- Scores 2 across criteria and extends with multi-region quota reasoning and self-protective load shedding.

## Common Red Flags

- Proposes per-request Redis calls on the hot path and waves off the latency math.
- Describes the circuit breaker as "it stops retries" with no threshold, cooldown, or probe semantics.
- Treats the gateway as a single box; no horizontal-scaling or failover story.
- Cannot say which stage emits which error code in their own design.
