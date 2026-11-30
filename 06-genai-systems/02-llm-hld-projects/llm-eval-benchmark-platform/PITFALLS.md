# Common Pitfalls & Mistakes

1.  **Treating LLM-as-a-Judge as Infallible:**
    *   *Mistake:* Blindly trusting a single zero-shot response from a judge model.
    *   *Correction:* Acknowledge position bias and verbosity bias (LLMs prefer longer answers), and implement swapped-order evaluation and self-consistency voting to address judge uncertainty. Concrete counterexample: Returning simple metrics without variance boundaries or swap checks in the worker code.

2.  **Ignoring Rate Limits & Costs:**
    *   *Mistake:* Designing a system that hammers the OpenAI API with 10,000 concurrent evaluation requests during a CI run.
    *   *Correction:* Implement robust rate limiting, exponential backoff, circuit breakers on workers, and use semantic caching. Concrete counterexample: Implementing synchronous blocking calls `eval = await judge_api.evaluate(batch)` without retry or backoff wrappers.

3.  **Conflating Online Serving with Offline Eval:**
    *   *Mistake:* Putting the evaluation engine directly in the synchronous request path for user traffic.
    *   *Correction:* Ensure online monitoring uses asynchronous log tailing/sampling to avoid impacting user latency.

4.  **Static Test Data Overfitting & Leakage:**
    *   *Mistake:* Using a fixed set of 1,000 prompts for a year, or exposing eval datasets to the training pipeline.
    *   *Correction:* Implement synthetic data generation (Evol-Instruct) to continuously mutate and expand the test surface area. Concrete counterexample: Failing to isolate the test registry storage or implement leakage safeguards, meaning `model.train(datasets.load('all'))` accidentally ingests the eval set.

5.  **Forgetting RAG-Specific Nuances:**
    *   *Mistake:* Evaluating a RAG system as a single black box using only Q&A accuracy.
    *   *Correction:* Break it down using the RAG Triad. You must evaluate the retriever (did it find the right docs?) separately from the generator (did it stick to the docs?).

## Additional pitfalls to prepare

1. **Judge version drift.** *Signal:* gate outcomes shift after a judge provider upgrades its model, with no change in the candidates. *Fix:* pin judge model and prompt versions, and re-validate against the meta-evaluation set on every change. *Validation:* a fixture replaying the meta-dataset across judge versions with a correlation threshold.
2. **Cached verdicts surviving judge changes.** *Signal:* identical inputs return stale scores after a prompt fix. *Fix:* cache keys include judge model, prompt version, and rubric hash. *Validation:* a cache test asserting misses after a prompt bump.
3. **ELO treated as an absolute metric.** *Signal:* all models degrade together and the dashboard looks fine. *Fix:* pair ELO with absolute anchored scores on a fixed probe set. *Validation:* a drill where a known-bad model is injected and the absolute track alarms.
4. **PII scrubbing after logging instead of before.** *Signal:* raw prompts with personal data land in Kafka topics. *Fix:* scrub at the edge before the log write, per the privacy follow-up. *Validation:* a log-topic audit fixture asserting no scrubbable entities.

## The pattern underneath

Every pitfall here is a validity bug, not a scale bug: the platform keeps running, but its measurements stop meaning what the team thinks they mean. Judge bias, judge drift, stale caches, leaked test sets, and unscrubbed logs all corrupt the signal silently. The defense is treating measurement integrity as a first-class feature with its own tests.

## Review cues

- Does the candidate name judge biases before being asked, with mitigations attached?
- Are rate limits and judge cost part of the architecture or an operations footnote?
- Is the online path provably asynchronous?

## Recovery moves

- If the design trusts one judge call, ask for the swap-order and self-consistency story.
- If the test set is static, ask how contamination is detected.
- If RAG evaluation is black-box accuracy, ask for the triad breakdown.

## Pre-submission checklist

- [ ] Judge bias mitigations implemented (swap order, self-consistency).
- [ ] Workers have rate limiting, backoff, and circuit breakers.
- [ ] Online monitoring is fully asynchronous.
- [ ] Eval data isolated from training pipelines.
- [ ] RAG evaluated as retriever + generator, not one score.
- [ ] PII scrubbed before logging; sampling is consent-aware.

## Level expectations

- **Mid-level**: judge bias + rate limiting named with concrete corrections.
- **Senior**: online/offline separation and leakage safeguards designed, not bolted on.
- **Staff**: measurement validity owned end to end, with meta-evaluation and versioned judges.
