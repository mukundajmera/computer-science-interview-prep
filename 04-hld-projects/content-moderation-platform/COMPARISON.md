# Content Moderation Platform — Comparison

Alternatives for each major decision in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Every option named is one the DESIGN names or directly weighs; the chosen column reproduces its trade-off table.

## vs Bot Detection Platform

| Aspect | Content Moderation | Bot Detection |
|:---|:---|:---|
| Unit of decision | content item | account/session |
| Core signals | text/media/context | behavior/graph/device |
| Main actions | allow/demote/review/remove | allow/limit/challenge/suspend |

The skeleton is shared - score, calibrate, escalate, audit - but the state differs: a content item is largely self-contained, while an account accumulates history. That is why moderation calibrates per item category and bot detection leans on timelines and graph signals. The platforms compose: actor trust tiers from bot detection become moderation threshold inputs.

## vs Video Streaming

| Aspect | Content Moderation | Video Streaming |
|---|---|---|
| Main risk | policy/safety mistakes | playback/ingest latency |
| Hot path | inference + policy decision | segment delivery via CDN |
| Human loop | reviewer workflow | mostly SRE/content ops |

Streaming's failures are measured in rebuffering; moderation's in harmful exposure and wrongful removal. Streaming optimizes a latency distribution; moderation optimizes an asymmetric cost function where one error class (bad `remove`) is far more expensive than another.

## Decisioning (core trade-off)

| Option | Risk control | Explainability | Verdict |
|:-------|:-------------|:---------------|:--------|
| Binary label only | Poor - no way to treat borderline cases differently | Low | Rejected: forces coin-flip irreversible actions |
| Score + confidence calibration (chosen) | Fine-grained - per-category thresholds, stricter for `remove` | High - thresholds are inspectable policy | Chosen: better risk control per the DESIGN |

## Escalation Path

| Option | Edge-case safety | Cost / latency | Verdict |
|:-------|:-----------------|:---------------|:--------|
| Full auto moderation | Low - model errors become user-facing harm | Lowest | Rejected: unsafe for edge cases |
| Review everything | Highest | Impossible - reviewer capacity is the bottleneck | Rejected: does not scale past a fraction of traffic |
| Explicit review lane (chosen) | High for near-threshold and high-impact items | Bounded by queue prioritization | Chosen: safer for edge cases |

## Enforcement Updates

| Option | Post-path latency | Consistency story | Verdict |
|:-------|:------------------|:-------------------|:--------|
| Inline blocking everywhere | Breaks the 300 ms p95 decision budget | Strong but costly | Rejected: couples post latency to every serving surface |
| Async side effects (chosen) | Post path stays light; propagation within 2 s | Last-known-state holds until enforcement catches up | Chosen: protects post-path latency |

## Failure Handling

| Option | Inference outage behavior | Exposure risk | Verdict |
|:-------|:---------------------------|:--------------|:--------|
| Fail open | Everything publishes unmoderated | Unbounded | Rejected |
| Fail closed | Posting stops platform-wide | Zero, but availability dies | Rejected as blanket policy |
| Policy-defined degraded mode (chosen) | Timeout routes to review or retry per category | Bounded and auditable | Chosen per the named failure histories |

## Beginner vs Staff

### Beginner
- Compares model types; treats the platform as a model wrapper.
### Staff
- Compares decision contracts and failure postures - what each option costs in exposure, precision, and reviewer capacity.
