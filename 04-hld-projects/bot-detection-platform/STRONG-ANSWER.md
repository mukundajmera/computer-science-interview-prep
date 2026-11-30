# Bot Detection Platform — Strong Answer Outline

A model answer to "design a bot detection platform," in the structure an interviewer grades. Backed by [DESIGN.md](./DESIGN.md) and [architecture.mmd](./diagrams/architecture.mmd).

Say: "I will treat bot detection as an adversarial platform: collect multi-signal evidence, score risk in real time, keep humans in the feedback loop, and measure false positives as carefully as abuse blocked."

## Suggested Interview Narrative

1. **Framing:** adversarial objective and user-trust guardrails.
2. **Estimation:** high event throughput + low label density.
3. **API/Data model:** risk, confidence, reasons, and action timeline.
4. **Architecture:** signal ingest -> dual-path scoring -> calibrated remediation.
5. **Deep dives:** remediation ladder, campaign adaptation, investigator queue.
6. **Wrap-up:** abuse suppression vs collateral damage trade-off.

## Opening Frame

Say: "Two numbers shape everything. 500M DAU class with multi-billion behavioral events a day means the online gate gets well under its 200 ms p95 budget only if scoring reads precomputed snapshots. And investigator review can only ever cover a tiny fraction of traffic, so every design choice about humans is a capacity-allocation choice."

## The Decision Contract

Say: "Every evaluation returns four things: a risk score, a confidence, an action from a staged ladder - allow, limit, challenge, suspend - and reason codes with a policy version. The confidence is not decorative: it is what lets the system be aggressive on obvious cases and humble on borderline ones."

## Architecture in One Breath

Say: "Sensitive actions flow through Signal Ingest into a Feature Store of precomputed account features. Two lanes score in parallel - a supervised model for campaigns we know, an anomaly detector for patterns we have never seen - because either one alone has a blind spot the adversary will find. A calibrator merges risk and confidence; a remediation orchestrator applies the ladder step at the Product Gate and logs the full rationale. Borderline cases go to a priority investigator queue, and investigator labels plus delayed campaign signals close the loop back into both lanes."

## The Trade-offs, Priced

Say: "Three choices are worth defending. Dual lanes over supervised-only: we pay two pipelines to eliminate the novel-campaign blind spot. Staged ladder over immediate suspension: we accept some residual abuse during the reversible steps to keep collateral damage near zero. Priority queue over FIFO: we let low-risk cases age so the critical review SLA survives attack waves."

## Failure Story

Say: "The failure I design around is a miscalibrated policy deploy. A bad threshold across 500M DAU can suspend legitimate users in minutes, so every policy and model change ships as a traffic-slice canary with false-positive guardrails, and a breach triggers automatic rollback to the last-known-good policy - no human in the rollback path."

## What I Would Defer

Say: "Botnet graph clustering, device reputation integration, and cross-product risk exchange are the named extensions. I would defer all three: the dual-lane core with the campaign monitor delivers most of the value, and the extensions layer onto the timeline and graph signals the core already records."

## If Pushed on Evaluation

Say: "There is no single accuracy number. Labels are sparse, delayed, and biased toward cases the system already flagged. I would track bypass rate, post-action recovery rate, and challenge pass rate continuously, and randomly audit a slice of auto-allowed traffic so the label stream is not fully selected by the current policy."


## Ninety-Second Version

Say: "Signal ingest feeds a feature store; supervised and anomaly lanes score every sensitive action in parallel; a calibrator merges risk and confidence into a staged ladder from allow to suspend; borderline cases go to a priority investigator queue; every decision is logged with reason codes and a policy version, and policy changes ship as canaries with automatic rollback on false-positive guardrails."

## Numbers an Interviewer Might Probe

- Why precomputed snapshots: multi-billion events/day cannot be recomputed inside a 200 ms p95 gate.
- Why `challenge` is the workhorse action: reversible for users, expensive for attackers at scale.
- Why the queue is prioritized: the < 10 min critical SLA fails exactly when attack waves flood it.
- Why policy versioning matters: every past decision must be explainable by the exact policy that made it.

## Probes to Invite

- "What if the anomaly lane floods the queue?" - cap its share of queue capacity; its job is detection, calibration decides action.
- "How do you hotfix mid-attack?" - policy is versioned config, deployed through the same canary path.
- "What breaks at 10x?" - human review capacity first; the scoring path is stateless and horizontal.

## Beginner vs Staff

### Beginner
Say: "I would train a classifier on bot behavior and block high scores."
### Staff
Say: "I would build the decision contract and feedback loop first: dual scoring lanes, a confidence-gated ladder, reason-coded audit, and canary rollback - because the model is the component the adversary forces me to replace most often."
