# Content Moderation Platform — Approach

A 45-minute plan for the interview, then the reasoning order that keeps the design honest. The full architecture is in [DESIGN.md](./DESIGN.md); requirements in [PROBLEM.md](./PROBLEM.md).

## 45-Minute Flow

| Phase | Time | Expected Outcome |
|---|---|---|
| Scope and objectives | 6 min | Action ladder + precision constraints |
| Estimates | 5 min | Throughput and reviewer bottleneck |
| API + data model | 8 min | Explicit decision contract |
| Architecture | 12 min | Inference -> calibration -> enforcement |
| Deep dives | 10 min | HITL queueing, drift rollback |
| Wrap-up | 4 min | Trade-offs + next-scale bottleneck |

## Recommended Sequence

1. Set objective: minimize harmful exposure under false-positive budget.
2. Separate fast online path from slower review/feedback loops.
3. Define actions and thresholds before drawing components.
4. Show end-to-end traceability: score -> decision -> enforcement -> audit.
5. Deep dive on queue policy and safe policy rollout.

## Framing: The Asymmetric Cost Function

Open with: "Moderation errors are not symmetric. A missed harmful post costs exposure; a wrongful remove costs trust and is irreversible in effect. So the design goal is not accuracy - it is minimizing harmful exposure under a false-positive budget, with auto-remove held to at least 95% precision."

Name the constraints up front: p95 decision latency under 300 ms, action propagation under 2 seconds, 99.9% availability, 1B items/day class.

## Estimation: Find the Real Bottleneck

- 1B items/day is ~11.6K evaluations/second average, ~35K at 3x peak - large but tractable for a stateless inference path.
- The binding constraint is downstream: if 1% of items need follow-up, reviewer capacity - which does not scale with traffic - decides what the platform can actually moderate. That single observation earns the priority queue, SLA classes, and backpressure later.

## API + Data Model: Contract Before Boxes

Draw the evaluate request/response first: risk score, confidence, action, reasons, policy version. Then the entities: `ModerationEvent`, `ModelScore`, `PolicyDecision`, `ReviewTask`, `AuditRecord`. Emphasize that the audit record is append-only - re-evaluation after policy updates adds new decisions rather than rewriting history.

## Architecture: Three Responsibilities, Not One Service

1. **Inference** produces risk and confidence per item - stateless, horizontally scaled, inside the 300 ms p95.
2. **Calibration** maps scores to the action ladder with category-specific thresholds - higher confidence demanded for `remove` than for `demote`; near-threshold and timeout items route to the review lane.
3. **Enforcement** applies the action asynchronously, propagating to serving surfaces within 2 seconds, so the post path never waits on feeds.

Around them: the Priority Review Queue feeding the Reviewer Console, the Audit Store recording everything, and the Eval + Drift Monitor canarying threshold updates and rolling back to last-known-good policy profiles.

## Failure Story to Tell Proactively

Walk the degraded mode before being asked: "If the Inference Service fails, the Gateway - which owns item state - routes items to review or retries per policy. If enforcement fails, content holds its last known state until the lane catches up. Neither failure blocks posting, and neither silently fails open."

## Deep Dives: Pick Two

- **Queue economics:** exposure-based prioritization, SLA classes, and backpressure that tightens auto-demote when queues saturate.
- **Drift and rollback:** precision@action, disagreement rate, and policy breach rate per category, with canaries on every threshold change.

## Wrap-Up

Restate the safety-vs-latency/cost trade-off, then name the next-scale bottleneck: reviewer capacity and label quality, not inference throughput.

## Beginner vs Staff

### Beginner
- Draws a model in a box and an arrow to a database.
### Staff
- Draws the three-responsibility split and spends the time on calibration, queue policy, and rollback - where moderation platforms actually fail.
