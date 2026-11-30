# Bot Detection — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Mid level

1. **Why not just block on a high-confidence signal like a JA3 hash?**
   - **Expected direction:** Client fingerprints are noisy and version-dependent: NATs and shared devices put thousands of legitimate users behind one IP and browser build, and browser upgrades shift fingerprints overnight. Use them as weighted, decaying signals combined with others - never as deterministic block rules. The false-positive population is the constraint.

2. **What happens when Redis times out on the inline path?**
   - **Expected direction:** Fail open within the < 5ms budget: the gateway allows the request, the miss is logged asynchronously, and availability for legitimate users is preserved. Name the accepted cost - a few bot requests slip through - and the revisit trigger (attack-driven financial loss).

3. **How do challenge outcomes help the models?**
   - **Expected direction:** They are high-confidence labels. A passed MFA or CAPTCHA after a flag marks the prior session likely-human; a failed or abandoned challenge marks it likely-bot. These feed retraining alongside investigator labels - the challenge system doubles as a labeling machine.

4. **How do you keep telemetry collection privacy-safe?**
   - **Expected direction:** Purpose limitation and minimization by design: explicit consent/notice per jurisdiction, keystrokes mapped to generic categories (vowel/consonant/number/special) before transmission so no passwords or PII can be reconstructed, strict TTLs (raw behavioral data purged at 30 days; client fingerprints at ~24h). No silent fingerprinting.

## Senior level

1. **How do we detect bot campaigns, not just single accounts?**
   - **Expected direction:** Campaign graph clustering and shared infrastructure fingerprints - accounts sharing device fingerprints, subnets, TLS profiles, or timing patterns cluster into one campaign. Multi-dimensional rate limits (per IP AND per subnet AND per fingerprint) throttle a distributed botnet that per-IP limits miss. Campaign analysis stays async to protect inline latency.

2. **How do we avoid model poisoning via appeals?**
   - **Expected direction:** Separate trusted investigator labels from user-provided signals with weighting controls. Appeal text is untrusted input; only investigator-confirmed outcomes get full training weight, and sudden shifts in appeal-pass rates are themselves an attack signal to monitor.

3. **How do we evaluate detection quality with scarce labels?**
   - **Expected direction:** Stratified sampling (audit a random slice, not just flagged traffic, or recall is unmeasurable), delayed outcome proxies (challenge solve rates, downstream abuse reports), and periodic gold audits by investigators. ~1M investigator labels/day is the budget - spend it where model uncertainty is highest (active learning).

4. **How do we handle account takeovers vs synthetic accounts?**
   - **Expected direction:** Split remediation policies and feature families by abuse subtype. ATO shows as deviation from an established legitimate profile (new device, geojump, changed behavior cadence); synthetic accounts show as missing history and fabricated consistency. Same engine, different feature families and actions (step-up auth vs challenge).

## Interviewer probes to prepare
- "Your false-positive rate doubles overnight after a browser release - what fired, and what do you do in the first hour?"
- "A botnet rotates through 50,000 residential IPs, one request each - which of your limits still fires?"

## Staff level

1. **What changes at 10x scale?**
   - **Expected direction:** Redis memory for per-fingerprint rate limits becomes the wall - move to probabilistic counting (Count-Min Sketch) at the cost of slight inaccuracy. Cross-region profile replication lags, so regional clusters accept temporary staleness (more false negatives on failover) rather than synchronous writes that would blow the latency budget.

2. **How do we support region-specific policy?**
   - **Expected direction:** Policy versioning by jurisdiction with local enforcement bands - telemetry consent rules, retention TTLs, and allowed challenge types differ by region. The detection models can be global; the enforcement policy cannot be.

2. **How do we reduce compute cost at peak abuse spikes?**
   - **Expected direction:** Tiered scoring (cheap rules first, expensive models only for uncertain band), cached reusable risk features, and aggressive telemetry sampling - the DESIGN's cost answer is a randomized 10% sample unless the account is already flagged suspicious.

3. **Attackers adapt weekly - what is the operating model for drift?**
   - **Expected direction:** Treat drift as normal operations: monitor challenge solve rates and feature distributions for attack shifts, retrain on fresh investigator/challenge labels on a daily/weekly cadence, canary new models by cohort, and keep the heuristic fallback warm so a bad model rollout degrades to rules, not to chaos.
   - **Probe:** "A new headless browser leaks nothing your model knows - how long until you catch it, and what tells you?" (Catch it via downstream outcome shifts and campaign clustering before the per-request model fires.)

4. **When would you ever fail closed instead?**
   - **Expected direction:** Only on actions where a false negative is catastrophic - critical account changes, payout flows - and only with a low-friction proof path (MFA step-up) so legitimate users are inconvenienced, not excluded. The default stays fail-open; the exception is per-action, not global.

## Beginner vs Staff

### Beginner
- Answers with a better model for each question.
### Staff
- Answers with the feedback loop, the label economy, or the policy boundary the question is really probing - the model is assumed to be wrong on a schedule.
