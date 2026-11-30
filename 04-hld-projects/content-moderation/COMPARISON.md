# Content Moderation — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table.

| System | Similarity | Key difference |
|---|---|---|
| [Bot Detection](../bot-detection/) | abuse prevention and adversarial environment | content-level classification vs account-level behavior detection |
| [Video Recommendations](../video-recommendations/) | ranking and policy constraints | safety enforcement objective vs engagement optimization objective |
| [LLM Safety & Eval Platform](../../06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/) | safety metrics and evaluation loops | app-level moderation runtime vs cross-app governance/control plane |

The sharpest contrast is with Bot Detection: that system judges who is acting; this one judges what was posted. They share feedback-loop and adversarial-drift patterns, but thresholds, modalities, and remediation levers differ.

## Processing Mode

| Option | Coupling | Latency behavior | Verdict |
|:-------|:---------|:-----------------|:--------|
| Synchronous evaluation | Ingestion blocked by inference | Simple request/response | Rejected at 40K posts/s peak |
| Asynchronous via Kafka, 202 Accepted (chosen) | Ingestion decoupled from scoring | Decision fetched via read path; eventual by design | Chosen: revisit only if a sub-100ms decision SLA is required |

## Hash Matching Strategy

| Option | Catches altered illicit images | False-block risk | Verdict |
|:-------|:-------------------------------|:-----------------|:--------|
| Exact hash only (SHA-256) | No - one pixel change defeats it | Low | Necessary but insufficient |
| Perceptual hash only (PDQ) | Yes | Meme formats and benign similarity | Insufficient alone - similarity is not proof |
| Exact auto-blocks, perceptual routes to review (chosen) | Yes | Bounded by the human-review band | Chosen per Deep Dive I |

## Human Review Routing

| Option | SLA behavior under attack | Fairness | Verdict |
|:-------|:-------------------------|:---------|:--------|
| FIFO | Viral harm waits behind trivia | Chronological | Rejected |
| Priority by severity + virality (chosen) | High-impact content reviewed first | Low-impact items may miss the < 2h SLA in severe spikes | Chosen: the trade-off is stated in the DESIGN; revisit if starvation becomes chronic |

## Model Rollout

| Option | Cost | Blast radius of a bad model | Verdict |
|:-------|:-----|:----------------------------|:--------|
| In-place rolling update | Baseline | Immediate production impact | Rejected |
| Shadow deployment + champion-challenger (chosen) | ~2x compute during evaluation | Zero - shadow scores are logged, not enforced | Chosen per Deep Dive C |

## Policy Change Mechanics

| Option | Auditability | Retroactive behavior | Verdict |
|:-------|:-------------|:---------------------|:--------|
| Mutable global config | Poor - past decisions unexplained | Silent re-interpretation | Rejected |
| Immutable policy versions + targeted backfills (chosen) | Every decision carries its policy version | Background re-evaluation only where needed | Chosen per Deep Dive H |

## Reuse guidance

- Reuse event stream + feedback labeling loop patterns.
- Keep policy engine separated from model-serving internals.
- Share observability primitives with safety/evaluation platforms.

## Beginner vs Staff

### Beginner
- Compares models by accuracy scores.
### Staff
- Compares by who bears each error: users (false blocks), the public (missed harm), reviewers (queue load), or the business (compute cost) - and picks the option that prices the right error.
