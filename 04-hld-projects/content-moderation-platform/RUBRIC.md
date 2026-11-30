# Content Moderation Platform — Scoring Rubric

Scored criteria for evaluating a candidate's design, calibrated to [DESIGN.md](./DESIGN.md). Score each dimension 0 (missing), 1 (weak), 2 (strong) against the signals below, then apply the weights. A senior-level hire signal is a weighted score at or above 70% with no zero on Architecture or Deep dives.

## Weighted Rubric

| Dimension | Weight | Strong Signal |
|---|---|---|
| Problem framing | 12% | objective + false-positive budget |
| Estimation | 10% | reviewer bottleneck included |
| API + decision contract | 13% | score, confidence, reasons, versioning |
| Data model | 15% | timeline/audit entities are explicit |
| Architecture | 20% | inference-calibration-enforcement split |
| Deep dives | 20% | queueing + drift + rollback details |
| Trade-offs + communication | 10% | decisions tied to risk and ops |

## What Weak vs Strong Looks Like

1. **Problem framing (12%)**
   - Weak: "classify bad content accurately" - a pure ML framing.
   - Strong: minimize harmful exposure under a false-positive budget, with irreversible actions held to a precision guardrail (auto-remove >= 95%).

2. **Estimation (10%)**
   - Weak: no numbers, or numbers with no design consequence.
   - Strong: derives ~11.6K eval/s average and ~35K at 3x peak from 1B items/day, then lands the punchline - at a 1% follow-up rate, downstream reviewer capacity is the real bottleneck, which forces queue prioritization and backpressure into the design.

3. **API + decision contract (13%)**
   - Weak: a label or a boolean per item.
   - Strong: risk score, confidence, action from the ladder, reasons, policy version - and can explain that confidence is what separates `demote` from `remove`.

4. **Data model (15%)**
   - Weak: decisions without history.
   - Strong: `ModerationEvent`, `ModelScore`, `PolicyDecision`, `ReviewTask`, `AuditRecord` as distinct entities; the audit timeline is append-only so every decision is replayable against the exact versions that made it.

5. **Architecture (20%)**
   - Weak: one "moderation service" doing everything inline.
   - Strong: the three-responsibility split - Inference produces scores, the Calibrator applies category thresholds with stricter confidence for irreversible actions, Enforcement propagates asynchronously. Near-threshold and timeout cases route to the prioritized review lane; the Drift Monitor canaries and rolls back thresholds.

6. **Deep dives (20%)**
   - Weak: "add humans for edge cases" with no queue mechanics.
   - Strong: exposure-based prioritization with SLA classes, backpressure that tightens auto-demote under saturation, drift metrics (precision@action, disagreement, breach rate), and the degraded-mode story for inference and enforcement outages.

7. **Trade-offs + communication (10%)**
   - Weak: lists options without choosing.
   - Strong: owns the DESIGN's three trade-offs - calibrated score+confidence over binary labels, explicit review lane over full automation, async enforcement over inline blocking - and prices each one.

## Score Bands

- **5/5:** clearly models action ladder, HITL, and safe rollout controls.
- **3/5:** workable architecture but weak calibration or feedback loop.
- **1/5:** single black-box classifier with no audit or escalation.

## Common Red Flags

- Same confidence bar for `demote` and `remove`.
- Review queue as an unbounded FIFO with no SLA thinking.
- No answer for "inference is down right now - what do posters see?"
- Threshold changes deployed globally with no canary or rollback path.

## Beginner vs Staff

### Beginner
- Scores 2 on framing and estimation, loses architecture and deep dives.
### Staff
- Scores 2 throughout and extends with re-evaluation backfill, regional overlays, and audit export design.
