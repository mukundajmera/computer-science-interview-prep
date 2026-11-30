# Bot Detection Platform — Comparison

Alternatives for each major decision in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Every option named is one the DESIGN names or directly weighs; the chosen column reproduces its trade-off table.

## vs Content Moderation Platform

| Aspect | Bot Detection | Content Moderation |
|:---|:---|:---|
| Decision unit | account/session | content item |
| Primary features | behavior, graph, device | text/media/context |
| Main enforcement | challenge/throttle/suspend | demote/review/remove |

Same skeleton, different physics: both platforms score, calibrate, escalate to humans, and audit. The differences that matter in an interview are the decision unit (accounts accumulate history; content items are largely stateless per item) and the adversary (bots adapt their behavior across sessions; harmful content is usually visible in the item itself).

## vs Rate Limiting

| Aspect | Bot Detection | Rate Limiting |
|---|---|---|
| Decision basis | model-driven risk | fixed quota/fairness rules |
| Adaptation | campaign-aware | mostly threshold-based |
| Output | account risk actions | request-level allow/deny |

A rate limiter answers "too much?"; bot detection answers "real human?". Rate limiting is a component the ladder can invoke (`limit`), not a substitute: a botnet spreading low-volume actions across thousands of accounts never trips a per-account quota, which is exactly why graph and timeline signals exist.

## Detection Approach (the DESIGN's core trade-off)

| Option | Catches known campaigns | Catches novel patterns | Cost | Verdict |
|:-------|:------------------------|:-----------------------|:-----|:--------|
| Supervised only | Yes, with high precision | No - blind until labels exist | Lowest | Rejected: fragile against adaptation |
| Anomaly only | Poorly - no campaign memory | Yes | High FP noise | Rejected: unacceptable collateral damage |
| Supervised + anomaly (chosen) | Yes | Yes | Two lanes to operate | Chosen: merged calibration reduces blind spots |

## Remediation Strategy

| Option | Collateral damage | Attacker cost to bypass | Verdict |
|:-------|:------------------|:------------------------|:--------|
| Immediate suspension | High - one bad score removes a real user | Low - binary boundary to probe | Rejected |
| Staged ladder (chosen) | Low - reversible steps first (`limit`, `challenge`) | Higher - must pass challenges at scale | Chosen: confidence-aware steps match punishment to certainty |

## Investigator Routing

| Option | SLA behavior | Misuse risk | Verdict |
|:-------|:-------------|:------------|:--------|
| FIFO | Critical cases wait behind noise | Misses the < 10 min critical SLA under load | Rejected |
| Priority queue (chosen) | Scarce capacity aligns with risk and impact | Starvation of low-priority cases needs a bound | Chosen, with aging to prevent starvation |


## When the Adjacent System Is the Right Tool

- Pure volumetric abuse (credential stuffing at one endpoint): start with rate limiting; add bot detection when the adversary distributes.
- Single toxic post: content moderation; bot detection when the *actor* is the problem across posts.
- The platforms compose: a `suspend` from bot detection feeds the moderation platform's trust-tier thresholds.

## Beginner vs Staff

### Beginner
- Compares model architectures (gradient boosting vs neural) instead of system designs.
### Staff
- Compares decision contracts: what each option costs in collateral damage, attacker adaptation speed, and human capacity.
