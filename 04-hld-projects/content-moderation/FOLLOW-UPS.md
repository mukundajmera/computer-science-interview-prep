# Content Moderation — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Mid level

1. **Why three tiers instead of one threshold?**
   - **Expected direction:** Because the two error types have very different costs and the score distribution is uncertain in the middle. Auto-approve the clearly safe, auto-block the clearly harmful (plus exact-hash identity), and spend scarce human review on the ambiguous band. The 0.15/0.85 values are illustrative - the design point is that thresholds are calibrated per category and policy version, not universal.

2. **How do we prioritize reviewer queues?**
   - **Expected direction:** Risk-weighted prioritization by exposure and confidence band - a viral post viewed a million times outranks a chronologically older low-reach item. Name the accepted cost: low-impact items can miss the < 2h review SLA during severe spikes, and that trade-off is deliberate.

3. **What protects reviewers?**
   - **Expected direction:** Fatigue rotation across content types, double-blind review for contested or high-impact cases, identity scrubbing from public records, and strict access controls - reviewer safety is an operational requirement, not a perk.

4. **What happens to an item when the ML engine is down?**
   - **Expected direction:** Nothing is dropped. The item stays unacknowledged in Kafka (or moves to a DLQ after retries), and is re-evaluated on recovery - at-least-once processing. The 500ms automated-decision SLA is violated for that item, and the degraded-mode policy decides between routing to human review and a temporary lockdown.

## Senior level

1. **How do we support policy differences by geography?**
   - **Expected direction:** Policy versioning by jurisdiction with audit-friendly decision traces. Every stored decision carries its policy version, so appeals are judged by the rules active when the content was posted, and regional policy changes deploy as new versions with targeted backfills - never a mutable global flag.

2. **How do we handle coordinated evasion attacks?**
   - **Expected direction:** Layered defenses: text normalization before inference (homoglyphs, l33t, whitespace tricks), perceptual hashing to catch altered versions of known-bad media that exact hashes miss, campaign-level correlation across accounts, and rapid threshold overrides as an operational lever while models catch up.

3. **How do we reduce false-positive appeal load?**
   - **Expected direction:** High-precision requirements before auto-removal (>= 95% per PROBLEM), staged demotion before deletion for ambiguous classes, and appeal-outcome analysis feeding threshold recalibration. Appeals are also a signal source: a spike in overturned decisions for one category localizes the calibration problem.

4. **How do we extend to video/audio?**
   - **Expected direction:** Split the extraction pipeline, not the policy: videos are chunked with sampled frames (~1 fps) routed through the image pipeline and audio routed through the text pipeline, with results aggregated before the shared Decision Engine. Distributed workers accept higher video latency for unbounded scale (50M videos/day in the DESIGN's workload).

## Interviewer probes to prepare
- "A new obfuscation slang bypasses your text model this week - walk the detection-to-fix timeline."
- "Regulators ask why a specific post was removed eight months ago - what can you show them?"

## Staff level

1. **How do we rollback a bad model release?**
   - **Expected direction:** Prevention first: shadow deployments and champion-challenger testing score live traffic without enforcing it, so regressions appear in logs before users see them. Rollback is then a promotion reversal, plus targeted re-evaluation of content decided under the bad version - possible because every decision records its model version.

2. **A viral post is reported 100,000 times in an hour - what breaks?**
   - **Expected direction:** The decision-status read path: cache expiry on the hot content key stampedes the database. Mitigate with request coalescing and probabilistic early expiration (Deep Dive G), and fast-path the content into the priority review queue since virality multiplies harm.

3. **How do we measure whether moderation is actually working?**
   - **Expected direction:** Per-policy metrics and operator dashboards (PROBLEM FR5): precision/recall per category calibrated against reviewer outcomes, prevalence trend, appeal overturn rate, review SLA compliance, and harmful-exposure estimates (views before removal), not just counts of deleted posts.
   - **Probe:** "Prevalence drops to 0.1% - did the system get better or did the measurement?" (Base-rate shift breaks naive recall estimates; stratified audits of auto-approved traffic are the only honest check.)

4. **How do appeals change model behavior?**
   - **Expected direction:** Overturned decisions are the highest-quality correction signal: they halt deletion immediately (strongly consistent appeal lifecycle: Submitted -> Under_Review -> Overridden / Upheld), feed retraining, and an override pattern that exposes a model flaw triggers rollback or retraining. Appeal volume per category doubles as a calibration dashboard.

5. **When should moderation move inline (synchronous)?**
   - **Expected direction:** Only when the product requires a decision before publication (e.g., a sub-100ms pre-post check becomes a hard requirement - the DESIGN's named revisit trigger for the async choice). Otherwise async-with-fast-read serves both scale and quality; inline adds coupling and forces weaker models.

## Beginner vs Staff

### Beginner
- Answers each question by naming a better model.
### Staff
- Answers by locating the scarce resource the question stresses - reviewer time, label quality, threshold calibration, or provenance - and showing the mechanism that protects it.
