# Bot Detection Platform — Follow-Ups

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): dual-lane scoring (supervised + anomaly), a Decision Calibrator merging risk and confidence, the staged ladder (`allow`, `limit`, `challenge`, `suspend`), the priority Investigator Queue, and the Campaign Monitor feedback loop.

## Mid Level

1. **How do you minimize false positives for power users?**
   *Direction: Confidence-aware remediation, not score-only thresholds. Power users can trigger high risk scores (velocity spikes look bot-like); the calibrator demands both high risk and high confidence before `suspend`, and borderline cases go to investigators. Trusted-user cohorts get stricter FP guardrails in the canary monitor.*

2. **How do you hotfix policy during an attack wave?**
   *Direction: Policy is data, not code: thresholds and rules are versioned (`policy_version`) and deployable without a model retrain. Ship through the same canary path - small traffic slice, guardrail watch, auto-rollback - even mid-incident, because a bad hotfix at 500M DAU is worse than a slow one.*

3. **How do you enforce idempotent remediation state transitions?**
   *Direction: Remediation actions are logged events keyed by account and policy version; applying `challenge` twice is a no-op. The orchestrator reads current state from the Account Risk Snapshot before writing a new action, so retries and duplicate events cannot double-escalate.*

4. **Why an investigator queue at all - why not just stricter automation?**
   *Direction: Labels are the scarce resource. Investigators resolve exactly the cases automation is worst at (high impact + low confidence) and their outcomes retrain the supervised lane. Stricter automation without the loop raises FPs and still misses novel campaigns.*

5. **What lives in the Feature Store versus what is computed inline?**
   *Direction: Precomputed account snapshots - rolling velocities, graph features, device reputation - live in the Feature Store, refreshed asynchronously; the online gate only reads them. Anything too slow to compute inline (graph clustering, campaign aggregation) is by definition offline and arrives as a delayed signal.*

## Senior Level

6. **How do you detect coordinated botnet campaigns?**
   *Direction: Per-account scoring misses coordination by design. The Campaign Monitor correlates across the Audit + Timeline Store and graph signals - shared devices, IPs, synchronized action timing - so the campaign surface gets scored even when each account looks mild. Botnet graph clustering is the named extension.*

7. **How do you evaluate with sparse delayed labels?**
   *Direction: Investigator labels arrive late and cover a biased sample (only queued cases). Track proxy metrics continuously - bypass rate, post-action recovery rate, challenge pass rate - and calibrate offline evaluation for selection bias. Say plainly that a single accuracy number is meaningless here.*

8. **How do you apply consistent policy across products?**
   *Direction: The calibrator and policy versions are shared infrastructure; products integrate at the Product Gate with the same risk/confidence contract. Per-surface tuning lives in policy config, not per-team models - the shared risk exchange extension pushes this further across surfaces.*

9. **What indicators trigger escalation to incident mode?**
   *Direction: Guardrail breaches, not vibes: FP rate crossing its bound, bypass rate spiking for a campaign signature, review queue depth threatening the < 10 min critical SLA, or an anomaly-lane volume surge. Each maps to a named response - rollback, tighten ladder thresholds, page investigators.*

10. **Walk through what happens when the anomaly lane and supervised lane disagree.**
   *Direction: That is exactly the calibrator's job. Novel campaigns produce high anomaly + low supervised scores; the calibrated output treats the combination as elevated risk with moderate confidence, which lands on `limit`/`challenge` or the investigator queue rather than hard suspension.*

## Staff Level

11. **Design the feedback loop end to end. Where can it poison itself?**
    *Direction: Investigator labels -> supervised retrain -> new scores -> new queue priorities. Poisoning paths: investigators only see pre-filtered cases (selection bias compounds), attackers probe to learn thresholds (label leakage), and delayed campaign signals arriving after the damage. Mitigations: random-sampling a slice of auto-allowed traffic for audit, canarying model versions like policy versions.*

12. **Where does this system fail at 10x scale, and what breaks first?**
    *Direction: The online gate scales horizontally (stateless scoring on precomputed snapshots); the first casualty is the human loop - investigator capacity does not scale with traffic. Queue prioritization and automation confidence thresholds must absorb the growth, which pushes more traffic to `challenge` (cheap, reversible) and reserves humans for the tail.*

13. **How would you grant one trusted partner (say, a payments surface) a stricter or looser policy without forking the platform?**
    *Direction: Policy is versioned configuration evaluated by the shared calibrator; a partner surface gets its own policy profile with its own guardrails and canary slices. The scoring lanes and audit store stay common - divergence lives in config, not code.*

## Beginner vs Staff

### Beginner
- Answers with model features and accuracy metrics.
### Staff
- Answers with the adversarial loop: who adapts, how fast, what it costs when they adapt first, and which guardrail trips first.

## How to Use This File

- Mid questions test whether the architecture's moving parts are understood.
- Senior questions test operating the system under adversarial pressure.
- Staff questions test whether the candidate can reason about the feedback loop as a system that can poison itself.

## Signals of a Strong Answer

- Names the trade-off being made, not just the mechanism.
- Quantifies with the DESIGN's own targets: sub-200 ms gate, < 10 min critical review SLA, 500M DAU class.
- Treats false positives as a first-class metric with an automated response.
