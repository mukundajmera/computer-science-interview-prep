# Follow-Up Questions

1.  **How do you handle a scenario where the Judge LLM API is completely down during a critical CI deployment?**
    *   *Good Answer:* Graceful degradation. Fall back to smaller, self-hosted open-source judges (e.g., Llama-3-70B-Instruct) for critical gating. Alternatively, pause the CI pipeline or allow manual overrides by authorized personnel.

2.  **How do you evaluate the Evaluator?**
    *   *Good Answer:* We maintain a "meta-evaluation" dataset—a highly curated, human-annotated set of examples where we know the absolute ground truth. We periodically run our LLM-as-a-Judge against this meta-dataset and measure its correlation with human labels (e.g., Pearson/Spearman correlation).

3.  **Your platform samples 5% of production traffic. Users are complaining about data privacy. How do you address this?**
    *   *Good Answer:* Implement a strict PII scrubbing layer (using fast NER models like Presidio) *before* the data is logged to Kafka. Furthermore, allow tenants/users to opt-out of data collection, dynamically adjusting the sampling rules.

4.  **The synthetic data generator is creating test cases that are impossible for any model to answer. How do you detect and filter these?**
    *   *Good Answer:* Before adding synthetic cases to the Golden Registry, run a verification pass. Ask a strong model to answer the new question. If it fails, or if it indicates the question is malformed/unanswerable, discard the synthetic test case.

5.  **How do you prevent the judge from favoring longer, albeit lower-quality, answers? (Verbosity Bias)**
    *   *Good Answer:* Explicitly instruct the judge in the prompt to penalize unnecessary verbosity. Alternatively, enforce strict length constraints on the target models, or use a length-normalized scoring function post-evaluation.

## Level expectations

- **Mid-level**: graceful degradation when the judge is down, and verbosity/position bias named with at least one mitigation.
- **Senior**: meta-evaluation with a human-annotated set and correlation metrics, plus synthetic-case verification before registry admission.
- **Staff**: privacy architecture (scrub before logging, opt-out-aware sampling) and the governance story for who can override a failed gate.

## Interviewer probes to prepare

- *Probe*: "Your judge's correlation with human labels drops from 0.8 to 0.5 after a model upgrade. What breaks downstream?"
  - *Response*: Every gate and ELO delta that relied on the judge is now noise; pin judge versions, re-run the meta-dataset on any judge change, and quarantine decisions made on the degraded judge.
- *Probe*: "A tenant opts out of sampling. Your ELO tournament was relying on their traffic. What now?"
  - *Response*: Sampling rules must be consent-aware by construction; recompute the sampling plan and report the coverage change rather than silently keeping their data.

## Extension interactions

- Synthetic data generation interacts with contamination: mutated cases still derive from seed data, so leakage safeguards must cover the generator's seeds, not just the golden set.
- Semantic caching (from the rate-limit mitigation) interacts with judge versioning: a cached verdict is only valid for the judge prompt and version that produced it, so cache keys must include both.

## Questions to ask back

- "Who is authorized to override a failed evaluation gate, and is that logged?"
- "What correlation with human labels is acceptable before a judge can gate releases?"
- "Is the evaluation budget per release fixed, or does it scale with model risk?"
- "Which tenants' data is in scope for production sampling, and how is consent recorded?"

## Additional follow-ups to prepare

1. **How do you keep judge prompts themselves under test?**
   - *Answer strategy*: Judge prompts are versioned artifacts; every version runs against the meta-evaluation set before adoption, exactly like a model candidate.
2. **How would you detect that the golden set has leaked into a model's training data?**
   - *Answer strategy*: Canary items (unique, secret test cases) whose scores spiking indicates memorization; plus access controls separating eval storage from training pipelines.
3. **How do you compare two judges before switching?**
   - *Answer strategy*: Run both in shadow mode over the same sampled traffic, measure agreement with each other and with the human meta-set, and switch only with a documented delta.

## The thread connecting these questions

Every question is the same one in disguise: how do you keep trusting the measurement? Judge downtime, judge quality, privacy, synthetic data quality, and verbosity bias are all threats to the validity of the score, and strong candidates answer each with a validity-preserving mechanism, not an operational patch.

## Cross-links for deeper reading

- The COMPARISON file maps each mitigation here to the metric row it belongs to.
- The PITFALLS file shows what each question looks like when the answer is missing.
- The RUBRIC's Judge Uncertainty dimension is where these answers get scored.
