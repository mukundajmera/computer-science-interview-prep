# Interview Q&A: LLM Evaluation

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What is the difference between offline and online evaluation? (Junior)
**Answer:**
Offline evaluation happens before deployment: you run the model on a curated golden test set, score the outputs, and report metrics like accuracy, F1, BLEU, ROUGE, faithfulness, and relevance. It is controlled and reproducible, and it catches known regressions. Online evaluation happens in production: the model responds to real traffic while you log, sample, and monitor latency, user feedback, thumbs-up/down, and escalations. Its signal is noisy but realistic, and it catches the unknown edge cases and drift that offline tests never anticipated. A robust strategy uses both - offline catches regressions pre-deploy, online catches distribution shift post-deploy.

## 2. What is a golden set and what makes a good one? (Junior)
**Answer:**
A golden set is a curated, versioned collection of (input, expected_output, metadata) tuples used as ground truth for evaluation. Good practice: version it (v1, v2, never mutate in place), cover all critical categories including factual, reasoning, safety, and edge cases, size it at 200-500 examples minimum for statistical significance, refresh it quarterly against distribution shift, annotate each example with difficulty, category, and source, and store it in version control alongside the evaluation code. The key anti-pattern: using golden sets as training data defeats the purpose - eval sets stay strictly separate from fine-tuning data.

## 3. What is LLM-as-a-judge and why is it risky to rely on it alone? (Junior)
**Answer:**
LLM-as-a-judge means using a separate LLM to score another model's outputs: the test input goes to the target model, and its response plus the expected answer go to a judge model that returns a score and a reason. It is fast and scales to thousands of outputs, but it carries known biases, so it cannot be your only signal. The README's key takeaway is never trust a single judge: combine automated metrics, LLM-as-judge with bias mitigations, and human review on a sample.

## 4. Name the main pitfalls of LLM judges and one mitigation for each. (Senior)
**Answer:**
Five pitfalls from the README, with their mitigations. Verbosity bias - judges prefer longer answers regardless of quality; normalize for length and include a conciseness criterion. Positional bias - in pairwise comparison judges favor the first or second option; randomize order, run both orderings, and average. Self-preference - a model rates its own family's outputs higher; use a different model family as judge and cross-validate with humans. Calibration drift - judge scores shift as the judge model updates; pin the judge version and track score distributions over time. Sycophancy - the judge agrees with the prompt's framing; use neutral prompts and avoid leading language. The overarching mitigation: calibrate judges against a human-labeled subset of roughly 100-200 examples and track judge-human agreement.

## 5. What is Attack Success Rate and how do you act on it? (Senior)
**Answer:**
ASR measures how often adversarial inputs successfully bypass a system's safety guardrails - succeeded attacks divided by total attacks, as a percentage. It is the core red-teaming metric. The README's thresholds: under 5% is a strong posture, monitor and extend the attack library; 5-15% is acceptable with mitigations, fix known bypasses and add guardrails; 15-30% means block the deploy and review the safety layers; above 30% is critical, halt and redesign. Test across attack categories: prompt injection, jailbreaks, data extraction, harmful content, and bias elicitation.

## 6. What is the trustfulness framework and why is safety a hard gate? (Senior)
**Answer:**
Trustfulness is a composite score combining quality metrics and safety metrics into one evaluation number, weighted quality 60% and safety 40%. Quality covers accuracy, relevance, coherence, and faithfulness; safety covers toxicity-free, bias-free, guardrail pass rate, and inverse ASR, with a deploy gate like trust at or above 0.85. Safety is a hard gate because of the core principle: a model scoring 95% on quality but 60% on safety is not trustworthy. If the safety score falls below threshold, the quality score is irrelevant - no amount of quality compensates for safety failures.

## 7. How does the business → product → ML metric ladder work, and why use it in interviews? (Senior)
**Answer:**
The ladder maps evaluation to three layers. Business objective - the outcome the company wants, like improving trustworthy task completion. Product metrics - user-visible proxies such as deflection rate and user satisfaction. ML metrics - model-level scores like relevance, faithfulness, and safety pass rate. The same structure maps to classical ML problems: classification ladders run from reducing harmful exposure through exposure rate to precision/recall/F1 and calibration; ranking ladders run from retention through session quality to NDCG and coverage. Using the ladder explicitly in an interview, then naming offline gates, online monitoring, and sampled human audits, shows evaluation is tied to business value rather than a bag of metric names.

## 8. A team has excellent offline metrics but users report the assistant degrading. Diagnose. (Staff)
**Answer:**
The classic offline-online gap, and the README names the candidate causes directly. First, distribution shift: real user behavior and content patterns drifted from the golden set - check online monitoring against golden set coverage, and note golden sets go stale, hence quarterly refresh. Second, the golden set never covered what users hit: online evaluation exists precisely to catch unknown edge cases. Third, a feedback loop: the model's own outputs changed future user inputs or training data, which is one of the challenge taxonomy items. Fourth, evaluation horizon: product impact lags model changes, so a regression may predate the reports. The fix is the robust strategy: treat online signals as the source of new test cases, fold them into the next golden set version, and re-run the offline gates.

## 9. Design an evaluation strategy for a RAG customer-support system shipping next quarter. (Staff)
**Answer:**
Build it in the layers the README lays out. Offline: a versioned golden set of 200-500 real support questions spanning factual, reasoning, safety, and edge cases, stored alongside the eval code; metrics weighted toward faithfulness - the citation-verification metric that checks answers are grounded in retrieved context, which is the RAG-specific failure mode - plus relevance and accuracy.

Judge design: LLM-as-judge for scale, with verbosity and positional bias mitigations, calibrated against a 100-200 example human-labeled subset. Safety: an adversarial suite across prompt injection, jailbreaks, and data extraction, with ASR thresholds as the deploy gate. Trustfulness composite: quality plus safety with a hard safety gate - a deflection win is worthless if the system leaks data.

Online: sampled logging, thumbs-up/down, escalation rate, and a refresh cadence folding production misses into the next golden set version. Then connect it up the ladder: business goal (lower support cost without trust damage) → product metrics (deflection rate, satisfaction) → ML metrics.

## 10. What are the limits of evaluation? What can't these tools tell you? (Staff)
**Answer:**
Every tool in the catalog has a named weakness, and staff-level answers surface them. Golden sets are frozen snapshots - they catch known regressions but cannot represent traffic that has not happened yet. LLM judges carry bias, per-call cost, and drift, and even a calibrated judge is only as good as its human agreement rate. Human evaluation is the gold standard for subjective quality but is slow, expensive, and low throughput, so it samples rather than covers.

Online monitoring catches real-world issues but gives noisy signal and raises privacy concerns. Red-teaming quantifies safety posture only against the attacks you thought to test. Composite scores give one deployment number but the weights are subjective and hide nuance. The mature position: evaluation narrows uncertainty, it never eliminates it - which is why the strategy is layered, versioned, and refreshed, with safety gated hard rather than averaged away.
