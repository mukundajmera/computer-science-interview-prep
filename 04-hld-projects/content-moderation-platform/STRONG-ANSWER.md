# Content Moderation Platform — Strong Answer Outline

A model answer to "design a content moderation platform," in the structure an interviewer grades. Backed by [DESIGN.md](./DESIGN.md) and [architecture.mmd](diagrams/architecture.mmd).

Say: "I will separate real-time enforcement from slower policy review and model improvement, because a platform needs fast protection, explainable actions, and measurable policy quality."

## Suggested Interview Narrative

1. **Requirements:** action ladder + precision guardrail for irreversible actions.
2. **Estimation:** throughput plus limited reviewer capacity.
3. **API/Data model:** explicit score-confidence-decision contract with audit timeline.
4. **Architecture:** inference -> calibrator -> enforcement + review lane.
5. **Deep dives:** queue prioritization, drift detection, staged rollback.
6. **Wrap-up:** safety vs latency/cost trade-off and 10x bottleneck.

## Opening Frame

Say: "The cost function is asymmetric: a missed harmful post costs exposure, a wrongful removal costs trust and is effectively irreversible. So the objective is minimizing harmful exposure under a false-positive budget - with auto-remove precision held at 95% or better - inside a 300 ms p95 decision budget and a 2-second propagation budget."

## The Two Numbers That Matter

Say: "1B items a day is about 11.6K evaluations per second, 35K at 3x peak - the inference path handles that horizontally. The number that actually shapes the design is the 1% follow-up rate: reviewer capacity is fixed and human, so the review queue - not the model - is the scarce resource the whole system is organized around."

## The Decision Contract

Say: "Every item gets a risk score, a confidence, an action from the ladder - allow, demote, review, remove - reasons, and a policy version. Confidence is what makes the ladder safe: demotion tolerates moderate confidence, but removal demands high confidence per category, and anything near the threshold goes to humans."

## Architecture in One Breath

Say: "Content enters the Moderation Gateway, which owns the item's state. The synchronous path fetches features, runs inference for risk and confidence, and the calibrator applies category thresholds to pick a ladder action. Enforcement is asynchronous, propagating to serving surfaces within 2 seconds. Near-threshold items and inference timeouts go to a priority review queue ranked by expected exposure and severity. Everything - machine decisions and human outcomes - lands in an append-only audit store, which feeds an eval and drift monitor that canaries threshold changes and rolls back to last-known-good policy profiles."

## The Trade-offs, Priced

Say: "Three choices to defend. Score-plus-confidence calibration over binary labels: we pay a threshold-management burden to stop flipping coins on irreversible actions. An explicit review lane over full automation: we spend scarce human capacity exactly where model confidence says it matters. Async enforcement over inline blocking: we accept a bounded last-known-state window to keep the post path inside its latency budget."

## Failure Story

Say: "If inference fails, the gateway routes items to review or retries per category policy - it never silently fails open and never hangs the poster. If enforcement fails, content holds its last known state until the lane recovers. If a threshold deploy drops precision below guardrail, the drift monitor rolls it back automatically."

## What I Would Defer

Say: "Real-time chat moderation with tighter p99, region-specific policy overlays, and trust-tier thresholds for repeat actors are the named extensions. The first two are configuration and latency-budget work on this same skeleton; the third is where this platform composes with bot detection's actor reputation."

## Ninety-Second Version

Say: "Decide synchronously, enforce asynchronously, escalate uncertainty, audit everything. Inference scores risk and confidence; a calibrator applies per-category thresholds with a stricter bar for removal; a priority review queue spends scarce reviewer capacity on the highest-exposure borderline cases; and a drift monitor canaries every policy change with automatic rollback."

## Probes to Invite

- "Why not review everything?" - at 1% follow-up, reviewer capacity is already the bottleneck; full review is orders of magnitude beyond it.
- "How do you ship a stricter policy?" - versioned thresholds, canary slice, guardrail metrics, last-known-good rollback.
- "What about old content when policy changes?" - async re-evaluation backfill prioritized by exposure; the audit timeline keeps both versions' decisions coherent.


## Numbers an Interviewer Might Probe

- Why 300 ms decides the sync/async split: inference plus calibration fit inside it; propagation to feeds does not, so it gets its own 2-second budget.
- Why near-threshold routing is the precision mechanism: the 95% auto-remove guardrail is met by declining to automate the cases most likely to be wrong.
- Why audit is append-only: re-evaluation after policy updates must not rewrite history, or rollback targets and regulator exports become unverifiable.

## Signals This Answer Is Landing

- The interviewer stops asking "what about scale" - the estimation already answered it.
- Follow-ups move to queue policy and drift, which are the prepared deep dives.
- No one has to ask where humans fit; the queue was in the opening frame.

## Beginner vs Staff

### Beginner
Say: "I would train a classifier to detect harmful content and remove it."
### Staff
Say: "I would build the decision system around the model: calibrated thresholds per category, a staged ladder that reserves irreversible actions for high confidence, a prioritized human lane, and append-only audit with canary rollback - because model quality changes monthly, and the platform's job is to make that safe."
