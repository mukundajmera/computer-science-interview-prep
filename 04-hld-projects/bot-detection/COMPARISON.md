# Bot Detection — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table.

| System | Similarity | Key difference |
|---|---|---|
| [Content Moderation](../content-moderation/) | abuse reduction and policy actions | account-level behavior vs content-level semantics |
| [Rate Limiting](../../03-hld-concepts/rate-limiting/) | abuse throttling controls | coarse traffic control vs model-driven account risk |
| [Metrics Monitoring](../metrics-monitoring/) | streaming signals + alerting | operational metrics vs adversarial detection objective |

The sharpest contrast is with Content Moderation: that system judges what was posted; this one judges who is acting. Signals, latency budgets, and remediation levers differ - keep the policies separate even where the ML infrastructure is shared.

## Timeout Behavior on the Critical Path

| Option | Availability impact | Security impact | Verdict |
|:-------|:--------------------|:----------------|:--------|
| Fail-closed (block on timeout) | A Redis wobble blocks legitimate users | Maximal | Rejected: FP cost is the expensive error |
| Fail-open under < 5ms budget (chosen) | Users unaffected; bot may pass | Missed evaluation, logged async | Chosen: revisit if attack-driven financial loss grows |

## Inline Enforcement Store

| Option | Atomic check-and-increment | Latency | Verdict |
|:-------|:---------------------------|:--------|:--------|
| Cassandra counters | Not atomic at this latency | Too slow inline | Rejected for the inline path (kept for history) |
| Redis Lua sliding logs (chosen) | Atomic via Lua scripts | Sub-millisecond | Chosen: revisit if fingerprint cardinality makes memory prohibitive (Count-Min Sketch is the named fallback) |

## Client Fingerprinting

| Option | Cost | Stability | Verdict |
|:-------|:-----|:----------|:--------|
| Deep packet inspection | High, middlebox-heavy | N/A | Rejected |
| JA3/JA4 TLS + HTTP/2 + canvas/WebGL (chosen) | Cheap at load balancer | Noisy, version-dependent, evadable | Chosen as WEIGHTED SIGNALS, never deterministic rules; revisit as Encrypted Client Hello spreads |

## Remediation Policy

| Option | False-positive experience | Bot friction | Verdict |
|:-------|:--------------------------|:-------------|:--------|
| Binary allow/block | Blocked users with no recourse | Low for sophisticated bots | Rejected |
| Risk-based graduated actions (chosen) | Low-friction challenge first; appeal path | Rising cost per attempt | Chosen: PoW, CAPTCHA-class, MFA are distinct controls selected by risk, not a rigid ladder |

## Detection Timing

| Option | First-request protection | Latency cost | Verdict |
|:-------|:-------------------------|:-------------|:--------|
| Deep ML inline | Best | Violates the < 5ms budget | Rejected |
| Lightweight inline + async heavy ML (chosen) | "First-hit" window accepted | None on the hot path | Chosen: the trade-off is stated, not hidden |

## Reuse guidance

- Reuse stream processing, risk-state storage, and alerting patterns.
- Keep campaign-level analysis async to protect online latency.
- Isolate enforcement policy from model implementation details.

## Beginner vs Staff

### Beginner
- Compares models by accuracy.
### Staff
- Compares by error economics: what a false positive costs vs a false negative, who pays the latency, and which decision each option moves inline or async.
