# API Gateway Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the five-stage filter chain in [DESIGN.md](./DESIGN.md): Security/Auth -> Rate Limit -> Routing -> Circuit Breaker -> Proxy Execution, on stateless nodes with Redis for distributed state.

## Common Mistakes

- **Not caching JWKS keys locally.** Validating JWTs with a network call to the identity provider on every request.
  *Signal: P99 added latency blows past the 10ms budget; an IdP slowdown becomes a gateway outage - a hard dependency on the hot path.*
  *Fix: fetch and cache JWKS public keys locally (~1 MB), refresh in the background, and validate signatures in-process.*

- **Global rate limiting with per-request Redis calls.** Every request blocks on a remote token-bucket decrement.
  *Signal: Redis CPU saturates near peak; at 100k QPS the network round-trip alone eats the latency budget and Redis becomes the system bottleneck.*
  *Fix: keep atomicity with Redis Lua scripts but pre-fetch batches of tokens to local memory; consume locally, refill asynchronously.*

- **Leaving local token-bucket pre-fetch batches unbounded.** Fetching oversized token batches into gateway memory.
  *Signal: quota overshoot across nodes beyond acceptable drift, or large wasted quota when a node crashes holding unconsumed tokens.*
  *Fix: cap local batch sizes per client tier (Free vs Pro), balancing the <10ms P99 budget against acceptable quota drift.*

- **Retrying downstream failures without circuit breaking or jittered backoff.** Synchronized retries at 100k peak QPS multiply load on an already-struggling service.
  *Signal: a slow downstream gets *more* traffic as it degrades; thread pools and connection pools exhaust gateway-wide - the classic retry storm.*
  *Fix: trip a Hystrix-style circuit breaker to OPEN once the rolling failure rate crosses the threshold (e.g., 50%), fast-fail with `503`, and retry only within a budget with exponential backoff and jitter.*

- **Skipping header scrubbing in the Security/Auth filter.** Forwarding raw client headers downstream.
  *Signal: callers spoof internal identity or routing metadata that downstream services trust (e.g., injected `X-Internal-*` or user-ID headers).*
  *Fix: strip and rewrite internal headers at the gateway edge before the Routing Filter executes.*

- **Neglecting HTTP/1.1 connection pooling during HTTP/2 down-conversion.** Opening a fresh TCP connection upstream for each multiplexed HTTP/2 stream.
  *Signal: ephemeral port exhaustion and connection churn at peak; added latency breaches the 10ms P99 target while downstreams look healthy.*
  *Fix: maintain bounded, persistent upstream connection pools with explicit per-route timeouts that return `504` on expiry.*

- **Storing routing or session state on gateway nodes.** Local in-memory routing tables or session affinity.
  *Signal: nodes cannot auto-scale during 15x bursts; instance restarts lose state and produce per-node behavior differences that are brutal to debug.*
  *Fix: keep nodes stateless - distributed state in Redis, downstream resolution through Service Discovery, configuration pushed or pulled from a control plane.*

- **Not shedding non-critical traffic during load spikes.** Treating every route as equally important when the system is saturated.
  *Signal: critical checkout/auth routes degrade at the same rate as analytics pings; the gateway dies serving everything instead of surviving on what matters.*
  *Fix: classify routes by criticality; under overload, shed low-priority traffic first (fast `503`s) to protect the critical path.*

- **Making the Auth Service a synchronous per-request dependency.** Centralized token validation calls for every request.
  *Signal: the auth service becomes both a bottleneck and a single point of failure; its outage is a global 401 storm.*
  *Fix: decentralized validation - local JWT signature checks against cached JWKS; reserve auth-service calls for revocation checks on sensitive routes only.*

## Design Contract

- Adheres to the design contract for distributed rate limiting and the filter-chain order in [DESIGN.md](./DESIGN.md); the architecture diagram is [architecture.mmd](./diagrams/architecture.mmd).

## Failure Trace

- Redis unavailability must not take the gateway down: nodes fall back to locally cached token batches with tighter caps and conservative refill, accepting looser quota precision while Redis recovers - availability of the gateway itself is the 99.99% requirement.

## Beginner vs Staff

### Beginner
- Might not implement caching, or uses a centralized Auth Service per request.
### Staff
- Recognizes the core trade-off of local token caching - slight loss of strict global precision for latency - and can bound the drift with batch caps per tier.

## Quick Self-Check

Before calling a gateway design done, confirm:

- JWT validation happens in-process against cached keys.
- Rate limiting survives both Redis latency and Redis outage.
- Retries are budgeted, jittered, and behind a breaker.
- Every node can be killed and replaced without behavior change.
- The error model (`401`/`429`/`502`/`503`/`504`) maps to exactly one filter stage each.
