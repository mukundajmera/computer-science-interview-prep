# API Gateway

## Problem Statement
Design an API Gateway that acts as a single entry point for a microservices architecture. It handles reverse proxy routing, distributed rate limiting, security (auth/mTLS), and resilience (circuit breaking/retries).

---

## Requirements and Constraints

### Functional Requirements
1. **Reverse Proxy Routing**: Path/Host-based routing, HTTP/2 to HTTP/1.1 down-conversion.
2. **Distributed Rate Limiting**: Token Bucket algorithm with client-tier quotas (e.g., Free vs Premium) using Redis Lua scripts and local token caching.
3. **Security & Auth**: JWT validation (local public key verification via JWKS), mTLS termination, CORS handling, and header scrubbing.
4. **Resilience**: Circuit breaker (Netflix Hystrix pattern: CLOSED -> OPEN -> HALF-OPEN), retry budgets with exponential backoff and jitter, shedding non-critical traffic.

### Non-Functional Requirements
| Requirement | Target |
|---|---|
| Added Latency | < 10 ms P99 (excluding downstream) |
| Availability | 99.99% |
| Throughput | 100k peak QPS |

### Capacity Assumptions
- 10M DAU making an average of 50 API calls/day.
- 500M total requests per day.
- Avg QPS: ~6k QPS.
- Peak QPS (burst factor x15): ~90k-100k QPS.
- Bandwidth: 100k QPS * 2 KB avg payload = ~200 MB/s.

### Users and scope
- Downstream microservices sit behind the gateway; external clients (mobile, web, partner servers) call only the gateway edge.
- Free and Premium client tiers carry different rate quotas, so identity (who is calling) must be resolved before quota (how much is left).

### Example scenarios
1. **Free-tier burst**: a Free client spikes past quota. The node consumes its locally cached token batch, refills atomically from Redis via Lua when empty, and returns `429` once the bucket is dry; Premium traffic on the same node is unaffected because keys are namespaced per client and tier.
2. **Redis outage**: nodes stop refilling and degrade to their remaining local batches with tighter refill caps. The gateway stays up - its own availability target outranks quota strictness - at the cost of bounded quota overshoot.
3. **Downstream brownout**: a failing service trips its breaker from CLOSED to OPEN; requests shed immediately with fast `503`s instead of piling onto the sick service, and HALF-OPEN probe traffic decides when to close again.

### Key design challenges
- Keeping every per-request decision in local memory or local crypto: at 100k peak QPS with a sub-10 ms P99 added-latency budget, each filter stage must run in well under a millisecond, so no filter can afford a network call on the hot path.
- Trading strict global quota precision for a sub-millisecond hot path, with overshoot bounded by capping local token batches per tier.

### Out of Scope (Non-Goals)
- Detailed implementation of simulators in code.
- Admin UI/portal for routing configuration.
