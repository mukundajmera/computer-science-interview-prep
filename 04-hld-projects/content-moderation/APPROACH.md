# Design Approach for Content Moderation

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): 202-accepted Kafka ingestion -> specialized text/image/video workers -> a three-tier Decision Engine (auto-approve / auto-block / human review) -> PostgreSQL/CockroachDB decision store with audit trail, plus appeals and reviewer feedback loops.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify problem | 6 min | policy scope, modalities, guardrails, reviewer capacity |
| Estimation | 6 min | event volume, harmful prevalence, review queue size |
| API + state model | 8 min | evaluate/report/appeal contracts and decision lifecycle |
| Architecture | 13 min | ingestion, inference, policy action, feedback loop |
| Deep dives | 9 min | precision calibration, class imbalance, drift response |
| Wrap-up | 3 min | trade-offs, failure modes, next iteration |

## Suggested execution order

1. Lock business objective and precision guardrails.
2. Define decision states and policy actions.
3. Sketch online inference path + async enrichment path.
4. Add human-review and feedback ingestion loop.
5. Close with calibration/drift and abuse-evasion defenses.

## Framing: Thresholds Are the Product

Open with the decision structure, not the models: at 1% harmful prevalence, a naive classifier either misses most harm or floods reviewers. The answer is a three-tier policy - auto-approve below a low threshold, auto-block above a high one (or on exact-hash identity), human review for the ambiguous band and perceptual near-matches. The DESIGN is explicit that the 0.15/0.85 numbers are illustrative and must be calibrated per category, model, and policy version: scores are not universal probabilities. Precision >= 95% for auto-delete (PROBLEM) is the guardrail that sizes the thresholds.

## Estimation: Attempts vs Stored Flags

- 1B posts/day = ~11.6K/s average, 40K/s peak (3.45x burst). At < 200ms P95 inference, the pipeline must be concurrent and asynchronous from ingestion.
- The storage insight: 99% of attempts are benign, so persisting full multi-modal payloads for everything (~100 PB/day of images) is unaffordable - filter at ingestion, keep rich data only for the ~10M/day flagged items (~100 GB/day of hashing data, ~36 TB/year).
- Human review is the scarce resource: 10M flagged/day cannot all be reviewed, so the ambiguous band and priority queueing decide what humans see.

## API + State Model: Decisions With Provenance

- `POST /evaluate` (202 Accepted, async), `GET /content/{id}/decision` returning the decision with policy version and rationale, `POST /reports`, `POST /appeals`.
- Decisions are immutable, auditable records: model version, policy version, score band, reviewer ID when overridden. Appeals have their own strongly consistent lifecycle: `Submitted -> Under_Review -> Overridden / Upheld`, halting automated deletion while open.
- Idempotency by `content_id` throughout - retries must never double-evaluate or double-apply.

## Architecture: Modality Fan-Out, Policy Convergence

1. Gateway (TLS, auth, Redis Lua rate limiting) -> Ingestion -> Kafka.
2. Specialized workers: text (normalization for homoglyph/l33t obfuscation, then toxicity model), image (SHA-256 exact + PDQ perceptual hash), video (chunking, ~1 frame/s sampled frames -> image path, audio -> text path).
3. Decision Engine applies the three tiers; exact-hash matches block immediately, perceptual near-matches route to review - similarity is evidence, not proof.
4. Review workflow: priority queue by severity and virality (not FIFO), double-blind for contested cases, fatigue rotation, reviewer identity scrubbed.
5. Feedback: reports, appeals, and reviewer overrides feed retraining; an override that exposes a model flaw triggers rollback or retraining.

## Deep Dives to Prepare

- **Threshold calibration:** class-specific precision/recall costs; staged demotion before deletion for ambiguous classes.
- **Evasion handling:** text normalization, perceptual hashes catching altered illicit images that exact hashes miss.
- **Failure stories:** model timeout (>500ms) -> retry queue / DLQ with at-least-once re-evaluation; reviewer DB outage -> idempotent appeal retry, no lost or double overrides; full ML outage -> route to human review or policy-chosen lockdown.
- **Safe rollouts:** shadow deployments and champion-challenger testing so new models score live traffic without affecting decisions until promoted; policy versioning so old content is judged by the rules of its time.

## Wrap-Up

Restate: prevalence drives the tier structure, precision guardrails drive the thresholds, reviewer scarcity drives the queue, and provenance (model + policy version on every decision) makes the whole system appealable.

## Beginner vs Staff

### Beginner
- Designs a toxicity classifier with a delete button.
### Staff
- Designs the decision pipeline around the classifier - calibrated tiers, reviewer economics, appeal lifecycle, and rollback safety - because the model is never the hard part for long.
