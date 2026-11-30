# Content Moderation Platform — Follow-Ups

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): synchronous decide (Gateway -> Feature Fetch -> Inference -> Calibrator), asynchronous enforce, priority review queue, audit store, and the Eval + Drift Monitor with canary and rollback.

## Mid Level

1. **Why does every decision carry both a risk score and a confidence?**
   *Direction: The score says how harmful the content looks; the confidence says how sure the model is. The calibrator needs both because the action ladder is asymmetric - `demote` tolerates moderate confidence while `remove` demands high confidence to hold the >= 95% auto-remove precision guardrail.*

2. **Why is enforcement asynchronous while decisions are synchronous?**
   *Direction: The poster's path must stay inside the 300 ms p95 decision budget; propagation to feeds gets a separate 2-second budget. Splitting them means a slow serving surface degrades propagation, not posting - and the Async Enforcement Outage history shows content holds its last known state until enforcement catches up.*

3. **How do you ship stricter policy versions safely?**
   *Direction: Thresholds are versioned configuration. Ship as a canary, watch precision@action, disagreement rate, and policy breach rate per category, and roll back to the last-known-good policy profile on breach. Version tags on every decision make the before/after measurable.*

4. **What happens when the Inference Service times out?**
   *Direction: The Moderation Gateway owns the item's state; policy decides the fate - route to human review (default for high-impact categories) or retry. What it must never do is fail open silently or block the post path indefinitely.*

## Senior Level

5. **How does the design change for multilingual content?**
   *Direction: Per-language model quality varies, so calibration is per category AND per language; low-resource languages get lower confidence and therefore more review routing. Reviewer queues need language-skills-based assignment. The architecture is unchanged - the threshold tables and queue routing absorb the difference.*

6. **How do you resolve regional policy conflicts?**
   *Direction: Region-specific policy overlays are a named extension. Keep one global decision contract and let region profiles override category thresholds; audit records must capture which overlay decided. The hard part is governance (who approves an overlay), not plumbing.*

7. **What changes for low-latency live-chat moderation?**
   *Direction: The p95 budget tightens from 300 ms toward real time, so heavy features and some model tiers fall off the hot path - lighter models inline, full scoring async, and retroactive enforcement (delete + demote) accepting a small exposure window. State that exposure-vs-latency trade explicitly.*

8. **How do you avoid reviewer saturation during spikes?**
   *Direction: At 3x peak (~35K eval/s) the 1% follow-up rate produces review load beyond fixed staffing. Three levers in order: exposure-based prioritization so the worst is always first, SLA classes that degrade gracefully, and queue backpressure that temporarily tightens auto-demote - a deliberate, monitored shift of the FP/exposure balance, not an accident.*

9. **Which metrics trigger automatic rollback?**
   *Direction: Precision@action dropping under guardrail (auto-remove precision >= 95%), policy breach rate, and reviewer-model disagreement spikes per category - evaluated on the canary slice before global rollout, and continuously after.*

## Staff Level

10. **Re-evaluating old content after policy updates: how, at 1B items/day of history?**
    *Direction: Never synchronously. New policy versions apply to new decisions immediately; backfill re-evaluation is a batch/streaming job prioritized by exposure and category risk. The audit timeline records both decisions with their versions, so the item's history stays coherent.*

11. **How do you support transparent audit exports for regulators?**
    *Direction: The Audit Store is the source of truth: score, confidence, reasons, policy and model versions, human outcomes, final action per content ID. Exports are a query layer over it. The design requirement this imposes: never overwrite decisions, only append - the timeline is the audit.*

12. **Where is the adversary in this design?**
    *Direction: Evasion (obfuscation, coded language, edited media) shows up as drift and disagreement signals; coordinated abuse crosses into bot-detection territory, which is why the platforms share trust-tier signals. A staff answer connects content features to actor reputation rather than treating items as independent.*

13. **Design the reviewer console's information display. What do reviewers see and why?**
    *Direction: The item, the model's score/confidence/reasons, policy context for the category, and actor history - enough to decide fast and consistently. Reviewer decisions feed evaluation, so the console is also the labeling surface; its UX directly sets label quality and queue throughput.*

## Signals of a Strong Answer

- Separates inference, calibration, and enforcement as three responsibilities, not one "moderation service".
- Reasons about reviewer capacity as a scarce resource with queue economics.
- Names the trade-off each threshold choice moves: exposure vs precision vs latency.

## Beginner vs Staff

### Beginner
- Answers with "train a better model" for every question.
### Staff
- Answers with calibration, versioning, queue policy, and rollback - the model is one input to a decision system.
