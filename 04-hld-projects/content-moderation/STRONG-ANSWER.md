# Content Moderation — Strong Answer Outline (Time-Boxed)

Say: "I will design moderation as a risk pipeline with clear action thresholds, appeal paths, and feedback loops, not as a single classifier that silently decides everything."

This outline expands each segment with the specific moves a strong answer makes. All numbers trace to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## 0-6 min: Requirements
- Clarify modalities, policy goals, and precision guardrails.
- Fix the guardrails first: >= 95% precision for auto-delete, < 200ms P95 inference, 99.9% availability, and a policy-action set (delete, down-rank, human review) that is graduated rather than binary.
- Scope: applied ML moderation (classification + action policy), not a full governance platform. Harmful prevalence ~1% - say what that does to naive accuracy.

## 6-12 min: Estimation
- Compute event throughput + harmful prevalence + review budget.
- 1B posts/day = ~11.6K/s average, 40K/s peak (3.45x burst) - forces async, decoupled ingestion (Kafka + 202 Accepted).
- Distinguish attempts from stored flags: 99% benign, so persist rich payloads only for the ~10M/day flagged items (~100 GB/day hashing data) - storing everything is ~100 PB/day of images and unaffordable.
- Reviewer budget: humans cannot see 10M items/day, so the ambiguous band's width IS the reviewer queue size.

## 12-20 min: API + decision model
- Define evaluate/report/appeal contracts and decision lifecycle.
- `POST /evaluate` (async, idempotent by `content_id`), `GET /content/{id}/decision` with policy version + rationale, `POST /reports`, `POST /appeals`.
- Three tiers: auto-approve below the low threshold, auto-block above the high one or on exact-hash identity, human review for the ambiguous band and perceptual near-matches. Thresholds are illustrative and calibrated per category/model/policy version.
- Appeals: strongly consistent lifecycle (Submitted -> Under_Review -> Overridden / Upheld), halting deletion while open.

## 20-34 min: Architecture
- Walk ingestion, scoring, policy action, review queue, and feedback paths.
- Gateway (auth + Redis Lua rate limiting) -> Kafka -> modality workers: text (obfuscation normalization -> toxicity model), image (SHA-256 exact + PDQ perceptual), video (chunks, ~1 fps frames -> image path, audio -> text path).
- Decision Engine applies tiers; decisions stored with model version + policy version + rationale in PostgreSQL/CockroachDB, cached for the read path.
- Review workflow: priority queue by severity/virality, double-blind for contested cases, fatigue rotation, identity scrubbing.
- Failure stories: model timeout >500ms -> retry/DLQ with at-least-once re-evaluation; reviewer DB outage -> idempotent appeal retry; full ML outage -> human review or policy-chosen lockdown.

## 34-42 min: Deep dives
- Threshold calibration, class imbalance, drift/adversarial adaptation.
- Calibration: per-category precision/recall costs; stratified audits of auto-approved traffic because prevalence shifts break naive recall.
- Adversarial: text normalization for l33t/homoglyphs, perceptual hashes for altered media, campaign correlation for coordinated evasion.
- Rollout safety: shadow deployments + champion-challenger; immutable policy versions with targeted backfills; override patterns trigger rollback or retraining.

## 42-45 min: Wrap-up
- Re-state operating point and why it fits business harm constraints.
- Restate: prevalence -> tier structure, precision guardrail -> thresholds, reviewer scarcity -> priority queue, provenance -> appealable decisions.

## Numbers to Have on Call

- 1B posts/day, ~11.6K/s avg, 40K/s peak, ~1% harmful = ~10M flagged/day.
- < 200ms P95 inference, >= 95% auto-delete precision, < 2h review SLA for prioritized items.
- Storage filter: ~100 GB/day kept vs ~100 PB/day attempted - the number that justifies ingestion-layer filtering.

## Beginner vs Staff

### Beginner
- Pitches a classifier and treats moderation as solved by accuracy.
### Staff
- Pitches the pipeline around the classifier - tiers, reviewer economics, appeal lifecycle, audit trail - and knows the model is the component that will be wrong next week.
