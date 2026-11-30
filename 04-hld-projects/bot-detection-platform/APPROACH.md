# Bot Detection Platform — Approach

A 45-minute plan for the interview, then the reasoning order that keeps the design honest. The full architecture is in [DESIGN.md](./DESIGN.md); requirements in [PROBLEM.md](./PROBLEM.md).

## 45-Minute Flow

| Phase | Time | Expected Outcome |
|---|---|---|
| Framing | 6 min | adversarial objective + FP guardrails |
| Estimates | 5 min | event scale + label scarcity |
| API + model | 8 min | risk-action contract |
| Architecture | 12 min | dual-path scoring and orchestration |
| Deep dives | 10 min | remediation ladder + adaptation loop |
| Wrap-up | 4 min | trade-offs + first 10x bottleneck |

## Recommended Sequence

1. Define success as reduced abuse impact under controlled collateral damage.
2. Separate online gate checks from deeper offline analysis.
3. Merge supervised and anomaly outputs through calibrated policy.
4. Explicitly model investigator queue prioritization.
5. Close with campaign adaptation and rollback triggers.

## Framing: Say the Quiet Part First

Open by naming the problem shape: "This is an adversarial system, not a classification problem. The adversary adapts, labels are sparse and delayed, and the cost function is asymmetric - a false positive against a trusted user costs more than a missed bot on a low-impact action." That framing earns the dual-lane architecture later; without it, dual lanes look like over-engineering.

Set the guardrails explicitly: sub-200 ms p95 on the online risk gate, strict false-positive tolerance for trusted users, < 10 min critical review SLA.

## Estimation: Two Numbers That Drive the Design

- **Scale:** 500M DAU class, multi-billion behavioral events/day. Consequence: the online gate cannot afford per-request heavy computation - scoring must read precomputed snapshots.
- **Label scarcity:** investigator review covers a tiny fraction of traffic. Consequence: humans are the bottleneck resource, so the queue must be prioritized by risk and impact, and every human decision must feed back as training signal.

## API + Data Model: Contract Before Boxes

Draw the evaluate request/response before any architecture: risk score, confidence, action, reason codes, policy version. Each field justifies a downstream component - confidence justifies the calibrator, reason codes justify the audit store, policy version justifies canary rollback.

Then the data model: `RiskSignalEvent` (raw evidence), `AccountRiskSnapshot` (current state), `RemediationAction` (what was done), `InvestigationTask` (human work), `AccountRiskTimeline` (the replayable story).

## Architecture: Walk One Request End to End

1. A sensitive action emits an event to Signal Ingest; the request path reads the account's precomputed features from the Feature Store.
2. Both lanes score: the Supervised Risk Scorer matches known campaigns; the Novelty/Anomaly Detector flags never-seen behavior.
3. The Decision Calibrator merges risk and confidence into one decision.
4. The Remediation Orchestrator applies the ladder step at the Product Gate and logs rationale to the Audit + Timeline Store.
5. Borderline cases enter the priority Investigator Queue; investigator labels and delayed campaign signals feed back into the lanes.

## Deep Dives: Pick Two and Go Deep

- **Remediation ladder:** why `challenge` is the workhorse - cheap, reversible, and expensive for attackers to pass at scale - while `suspend` demands high risk AND high confidence.
- **Adaptation loop:** canary policy changes by traffic slice, watch bypass rate and post-action recovery rate, roll back automatically when FP guardrails breach.

## Wrap-Up

State the standing trade-off (abuse suppression vs collateral damage), then name the first thing that breaks at 10x: human review capacity, not the scoring path.

## Beginner vs Staff

### Beginner
- Spends 30 minutes on model choice and features.
### Staff
- Spends the time on the decision contract and the feedback loop, and treats the model as a replaceable component inside them.
