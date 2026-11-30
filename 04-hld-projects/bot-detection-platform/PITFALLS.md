# Bot Detection Platform — Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the dual-lane architecture in [DESIGN.md](./DESIGN.md): Signal Ingest -> Feature Store -> Supervised + Anomaly lanes -> Decision Calibrator -> Remediation Orchestrator, with the Investigator Queue and Campaign Monitor closing the loop.

1. **Treating bot detection as static binary classification.**
   *Signal: catch rate decays week over week after each model ship; attackers adapt within days while the design assumes a fixed decision boundary.*
   *Fix: frame the system as adversarial from the first minute - dual-lane scoring, canary policy changes, and an adaptation loop with campaign-level metrics.*

2. **Omitting the novelty/anomaly detection lane.**
   *Signal: zero-day campaigns pass with low supervised risk scores; the first alert comes from a downstream product team, not the platform.*
   *Fix: run the Novelty/Anomaly Detector in parallel with the Supervised Risk Scorer and merge both through the Decision Calibrator, so unknown patterns get risk coverage before labels exist.*

3. **Hard-suspending on score only, ignoring confidence.**
   *Signal: a high-variance model version causes a spike of legitimate high-activity users suspended on shaky evidence; support tickets and trust metrics move together.*
   *Fix: calibrate risk AND confidence into the action ladder - `allow`, `limit`, `challenge`, `suspend` - and route high-risk-but-low-confidence accounts to the priority Investigator Queue instead of suspending.*

4. **No explicit false-positive cost model.**
   *Signal: threshold debates are unresolvable opinions; nobody can say whether tightening a rule is net-positive.*
   *Fix: state the FP guardrail up front (strict for trusted users), track bypass rate and post-action recovery rate, and let the canary rollback trigger fire on guardrail breach.*

5. **Missing reason codes and policy versioning.**
   *Signal: investigators cannot explain why an account was challenged; audit questions about a past decision are unanswerable because the deciding model version is unknown.*
   *Fix: every remediation carries reason codes (e.g., `velocity_spike`, `graph_anomaly`) and a `policy_version`, logged to the Audit + Timeline Store.*

6. **No investigator queue prioritization.**
   *Signal: critical review SLA (< 10 min) is missed for high-impact cases while investigators work a FIFO queue of low-risk noise.*
   *Fix: rank the queue by risk and impact so scarce human capacity aligns with the riskiest borderline cases.*

7. **No campaign-level metrics for adaptation.**
   *Signal: each account is scored in isolation; coordinated campaigns look like thousands of individually-unremarkable accounts.*
   *Fix: the Campaign Monitor aggregates over the Audit + Timeline Store and graph signals, and delayed signals feed back into the Feature Store.*

8. **Blocking sensitive user actions on synchronous investigator review or heavy offline models, which breaches the sub-200 ms online risk-gate latency target.**
   *Signal: p95 gate latency climbs past 200 ms during feature-store or model degradation; product teams start bypassing the gate.*
   *Fix: keep inline scoring focused on fast supervised and anomaly branches backed by precomputed account snapshots, and feed investigator outcomes asynchronously into model updates.*

9. **Deploying policy threshold or model changes globally without traffic-slice canaries and automated rollback triggers.**
   *Signal: a miscalibrated rule across 500M DAU suspends legitimate high-activity accounts within minutes, and detection comes from external complaints.*
   *Fix: canary policy updates on traffic slices and roll back automatically when false-positive guardrails breach.*

10. **Evaluating actions in isolation without maintaining an `AccountRiskTimeline` or correlating coordinated campaigns across devices and IPs.**
    *Signal: attackers evade single-request checks by spreading low-volume actions across many accounts; per-request scores stay below every threshold.*
    *Fix: combine historical snapshots, remediation logs, and botnet graph signals so slow-burn campaigns accumulate risk over time.*

## Quick Self-Check

- Both lanes score every sensitive action; neither lane alone can trigger `suspend`.
- Confidence, not just risk, gates irreversible actions.
- Every decision is replayable: score, confidence, reasons, policy version, timeline.
- The FP guardrail has an automated rollback path, not a dashboard someone must watch.

## Beginner vs Staff

### Beginner
- Ships one supervised model with a hard suspend threshold.
### Staff
- Designs for the adversary's next move: dual lanes, confidence-gated ladder, canary rollback, and campaign-level detection.
