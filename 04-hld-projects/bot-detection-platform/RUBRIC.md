# Bot Detection Platform — Scoring Rubric

Scored criteria for evaluating a candidate's design, calibrated to [DESIGN.md](./DESIGN.md). Score each dimension 0 (missing), 1 (weak), 2 (strong) against the signals below, then apply the weights. A hire signal at senior level is a weighted score at or above 70% with no zero on Architecture or Deep dives.

## Weighted Rubric

| Dimension | Weight | Strong Signal |
|---|---|---|
| Framing | 12% | adversarial lens + FP constraints |
| Estimation | 10% | event scale and label scarcity impact |
| API + decision contract | 13% | risk + confidence + reason codes |
| Data model | 15% | snapshots + actions + timeline |
| Architecture | 20% | dual-path scoring + calibrated actions |
| Deep dives | 20% | adaptation loop + queue policy |
| Trade-offs + communication | 10% | risk-aware choices with clear rationale |

## What Weak vs Strong Looks Like

1. **Framing (12%)**
   - Weak: "build a classifier for bots" - a static ML framing with a single accuracy target.
   - Strong: frames it as an adversarial, dynamic platform; names abuse impact and collateral damage as the two opposing costs and puts an explicit FP guardrail on trusted users.

2. **Estimation (10%)**
   - Weak: no numbers, or numbers without consequences.
   - Strong: uses 500M DAU class and multi-billion events/day to derive that the online gate must score from precomputed snapshots within the sub-200 ms p95, and that investigator capacity covers a tiny fraction of traffic - so queue prioritization is a design requirement, not a nicety.

3. **API + decision contract (13%)**
   - Weak: returns a score or a boolean.
   - Strong: returns risk, confidence, an action from the ladder, reason codes, and a policy version - and can explain why each field exists (calibration, auditability, rollback).

4. **Data model (15%)**
   - Weak: one table of scores.
   - Strong: distinguishes signal events, account risk snapshots, remediation actions, investigation tasks, and the risk timeline; explains that the timeline is what makes slow-burn campaigns visible and decisions replayable.

5. **Architecture (20%)**
   - Weak: one synchronous model in the request path.
   - Strong: dual lanes (supervised for known campaigns, anomaly for novel patterns) merged by a calibrator; staged remediation at the Product Gate; investigator queue and campaign monitor closing the loop. Justifies each hop with the constraint it serves.

6. **Deep dives (20%)**
   - Weak: hand-waves "we would tune thresholds".
   - Strong: walks the adaptation loop (bypass rate, post-action recovery, canary by traffic slice, automatic rollback on FP guardrail breach) and the queue policy (risk/impact ranking against the < 10 min critical SLA).

7. **Trade-offs + communication (10%)**
   - Weak: lists pros/cons without choosing.
   - Strong: makes the DESIGN's three named trade-offs and owns them: supervised+anomaly over supervised-only (coverage of unknown attacks), staged ladder over immediate suspension (collateral damage), priority queue over FIFO (scarce human capacity aligned to risk).

## Score Bands

- **5/5:** dynamic threat model, staged remediation, adaptation metrics.
- **3/5:** reasonable architecture but weak novel-attack handling.
- **1/5:** one static classifier with hard-ban defaults.

## Common Red Flags

- Proposes suspending on score alone with no confidence dimension.
- No answer for "how do you catch a campaign you have never seen before."
- Treats investigator review as a synchronous step in the user path.
- Cannot say what triggers a rollback, or says "monitoring" with no metric.

## Beginner vs Staff

### Beginner
- Scores 2 on Framing and Estimation, loses Architecture and Deep dives.
### Staff
- Scores 2 across the board and extends with feedback-loop poisoning risks and per-surface policy profiles.
