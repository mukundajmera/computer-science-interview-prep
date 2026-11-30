# API Gateway Comparison

Alternatives for each major decision in [DESIGN.md](./DESIGN.md). Every option named here is one the DESIGN names or directly rejects; the table shows why the chosen one wins for this contract (stateless nodes, <10ms P99, 100k peak QPS, 99.99% availability).

## Rate Limiting Mechanism

| Option | How it works | Latency on hot path | Strict global precision | Survives Redis outage | Verdict |
|:-------|:-------------|:--------------------|:------------------------|:----------------------|:--------|
| Redis Lua token bucket, per request | Atomic decrement in Redis per call | Network RTT per request | Yes | No | Rejected: latency + hard dependency |
| Local counters, no coordination | Each node counts independently | Zero | No (N x quota across N nodes) | Yes | Rejected: quota meaningless at scale |
| Redis Lua + bounded local batch (chosen) | Pre-fetch token batches, consume locally | Zero on hot path | Bounded overshoot | Yes, degraded mode | Best latency/precision trade-off |

## Authentication

| Option | How it works | Hot-path cost | Failure blast radius | Verdict |
|:-------|:-------------|:--------------|:---------------------|:--------|
| Central auth service per request | Synchronous token validation call | Full service RTT | Auth outage = global 401s | Rejected: bottleneck + SPOF |
| Local JWKS validation (chosen) | In-process signature check vs cached keys | ~sub-ms crypto | IdP outage invisible to hot path | Chosen: stateless and fast |
| Opaque tokens + introspection | POST token to IdP each call | Full IdP RTT | Same as central auth | Rejected for hot path; fine for revocation checks |

## Retry and Resilience

| Option | Behavior under brownout | Risk | Verdict |
|:-------|:------------------------|:-----|:--------|
| Unbounded retries | Multiplies load on a struggling downstream | Retry storm, pool exhaustion | Rejected |
| Retries with backoff + jitter only | Spreads retries but never stops them | Sustained over-load | Rejected alone |
| Circuit breaker + budgeted retries (chosen) | Fast-fails when failure rate crosses threshold; probes in HALF-OPEN | Brief `503` shedding window | Chosen: protects both gateway and downstream |

## Edge Protocol

| Option | Client benefit | Internal cost | Verdict |
|:-------|:---------------|:--------------|:--------|
| HTTP/1.1 end to end | None (head-of-line blocking) | Lowest | Rejected: wastes client-side multiplexing |
| HTTP/2 end to end | Multiplexing, header compression | Requires downstream H2 support + connection model rework | Deferred |
| HTTP/2 edge, pooled HTTP/1.1 upstream (chosen) | Multiplexing at the edge | Bounded pools handle down-conversion | Chosen: best client benefit for bounded internal cost |

## Deployment Model

| Option | Ops story | Config story | Verdict |
|:-------|:----------|:-------------|:--------|
| Sidecar per service host | Fine-grained, but fleet-wide filter policy is hard to keep consistent | Per-host | Rejected for a unified gateway contract |
| Central stateless cluster (chosen) | One auto-scaling fleet, single policy point | Control-plane push/pull | Chosen: matches DESIGN's stateless nodes |

## Design Contract

- The chosen column reproduces the design contract in [DESIGN.md](./DESIGN.md): batched Redis rate limiting, local JWKS, breaker-guarded retries, H2-to-H1.1 conversion, central stateless cluster.

## Failure Trace

- The Redis-outage column and the brownout row are the two failure traces that decide these tables; every rejected option loses on exactly one of them.

## Beginner vs Staff

### Beginner
- Picks the per-request Redis option because "strict is always better."
### Staff
- Shows that strict precision costs the P99 budget and an availability dependency, then quantifies the chosen option's bounded overshoot.
