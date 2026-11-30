# Content Moderation Platform — Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the pipeline in [DESIGN.md](./DESIGN.md): Moderation Gateway -> Feature Fetch -> Inference (risk + confidence) -> Decision Calibrator -> async Enforcement, with the Priority Review Queue and the Eval + Drift Monitor closing the loop.

1. **Treating moderation as only model accuracy, not policy risk.**
   *Signal: offline metrics look great while feed complaints, regulator questions, or press incidents accumulate - the model is accurate against the wrong target.*
   *Fix: frame the objective as minimizing harmful exposure under a false-positive budget; policy thresholds and their guardrails are first-class design outputs, not model afterthoughts.*

2. **Using one binary action instead of a staged action ladder.**
   *Signal: every borderline decision is a remove/keep coin flip; precision failures are all irreversible.*
   *Fix: use the ladder - `allow`, `demote`, `review`, `remove` - so reversible steps absorb uncertainty and `remove` is reserved for high-confidence violations.*

3. **Ignoring reviewer throughput and queue overload.**
   *Signal: review SLA breaches during traffic spikes; queue age grows monotonically while high-exposure items wait behind easy ones.*
   *Fix: prioritize by expected exposure and severity with SLA classes, and add backpressure - temporarily tighten auto-demote when the queue saturates.*

4. **No policy/model version tracking in decisions.**
   *Signal: a bad outcome cannot be attributed - nobody can say which model or policy version decided, so rollback target is guesswork and audit exports are meaningless.*
   *Fix: record model version, policy version, score, confidence, and reasons on every `PolicyDecision` in the Audit Store.*

5. **Missing rollback strategy for threshold updates.**
   *Signal: a stricter threshold ships globally; auto-remove precision drops below the 95% guardrail and discovery comes from user complaints hours later.*
   *Fix: canary threshold updates, watch precision@action and policy breach rate, and keep last-known-good policy profiles for fast rollback.*

6. **Coupling heavy enforcement work directly in the post path.**
   *Signal: p95 decision latency climbs past the 300 ms budget; posting feels slow and product teams lobby to skip moderation.*
   *Fix: decide synchronously, enforce asynchronously - the Enforcement Service updates serving surfaces within the 2-second propagation budget while the poster's path stays light.*

7. **No metric plan for disagreement and drift.**
   *Signal: reviewer-model disagreement drifts upward for weeks before anyone notices; a policy category silently rots.*
   *Fix: the Eval + Drift Monitor tracks precision@action, disagreement rate, and policy breach rate per category, with alerts wired to rollback.*

8. **Failing to calibrate separate score and confidence thresholds per policy category, applying the same cutoff to reversible demotions and irreversible removals.**
   *Signal: auto-remove precision varies wildly by category; irreversible mistakes concentrate in the categories with the noisiest models.*
   *Fix: require higher confidence for `remove` than `demote` and route near-threshold items to the human review lane to preserve precision guardrails.*

9. **Leaving the synchronous moderation gateway without a defined timeout or degraded-mode policy when the Inference Service or async enforcement lane fails.**
   *Signal: an inference outage becomes a posting outage - or worse, an unmoderated free-for-all - depending on which engineer's default wins that day.*
   *Fix: keep the Moderation Gateway as state owner, route timed-out items to retry or human review per policy, and let async enforcement reconcile from last known state without blocking posts.*

10. **Using FIFO reviewer queues without exposure-based prioritization or backpressure controls during 3x traffic peaks (~35K eval/s).**
    *Signal: during a viral event the highest-harm items sit in queue while reviewers clear trivia; the 1% follow-up rate overwhelms fixed reviewer capacity.*
    *Fix: prioritize review tasks by expected exposure and severity with strict SLA classes, and tighten auto-demote thresholds temporarily when reviewer queues saturate.*

## Quick Self-Check

- `remove` requires strictly more confidence than `demote`, per category.
- A timed-out inference has a policy-defined fate, not an accidental one.
- Every decision is replayable: score, confidence, versions, reasons.
- Precision below 95% on auto-remove has an automated response.

## Beginner vs Staff

### Beginner
- Debates model architectures and accuracy percentages.
### Staff
- Debates calibration, queue economics, and which failures are reversible.
