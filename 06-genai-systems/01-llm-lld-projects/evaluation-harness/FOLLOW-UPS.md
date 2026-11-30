# Evaluation Harness - Follow-Up Questions

## Follow-up questions
1. How would you integrate LLM-as-a-judge for semantic evaluation alongside rule-based metrics?
2. How do you mitigate position bias and verbosity bias when using LLMs as judges?
3. How would you run evaluations in parallel across large benchmark suites of 100k+ examples?
4. How do you implement automated regression detection in a CI/CD pipeline?
5. How would you compute human-agreement correlation (e.g. Cohen's Kappa) for evaluation metrics?

## Variants and extensions
- Multi-turn conversation evaluation (evaluating dialog consistency across turns).
- Tool-calling evaluation (AST matching for function arguments and execution outputs).
- Cost, latency, and throughput benchmark harness.

## Interviewer probes to prepare
- "Why use the Strategy pattern for different evaluation metrics? How does this make testing easier?"
- "How do you handle rate limits and retries when calling external LLM APIs for evaluation?"
- "What is the memory overhead of storing all evaluation results in memory, and how would you optimize it for large datasets?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Expected direction per question

1. **LLM-as-a-judge**: wrap the judge behind the same metric interface as rule-based scorers (the Strategy pattern the probes mention), so a suite can mix exact-match, token-overlap, and judged scores. The key design point: judge calls are model calls, so they inherit rate limits, retries, and cost accounting.
2. **Position and verbosity bias**: swap presentation order across runs and penalize score variance; use rubric-anchored judgments instead of open "which is better" prompts; report bias metrics alongside the headline score.
3. **Parallel evaluation at 100k+**: shard the dataset, evaluate shards concurrently with per-worker rate limiting, and write results incrementally to storage rather than accumulating in memory (the existing probe about memory overhead points here).
4. **CI regression detection**: pin a baseline score per metric per suite, fail the pipeline on a drop beyond tolerance, and keep tolerances per metric because deterministic and non-deterministic tasks need different thresholds.
5. **Human-agreement correlation**: sample a labeled subset, compute Cohen's Kappa between the metric and human labels, and treat low agreement as a metric bug, not a data problem.

## Level expectations

- **Mid-level**: normalization before scoring, defensive precision/recall bounds, mock-based offline evaluation.
- **Senior**: judge-bias mitigations and incremental result writing at scale.
- **Staff**: metric validity as its own evaluation problem (human-agreement studies), and CI tolerances as a product decision.

## Interviewer probes to prepare

- *Probe*: "Your judge flips its verdict when you swap answer order. What do you report?"
  - *Response*: Report both orders and the variance; a metric that flips on presentation is measuring bias, not quality.
- *Probe*: "Suite passes locally but CI flakes. First suspect?"
  - *Response*: Non-deterministic tasks scored with zero tolerance, or live judge calls hitting rate limits; both are harness bugs, not model bugs.

## Questions to ask back

- "Which tasks are deterministic, and which need tolerance bands?"
- "Is the judge budget bounded per suite run?"
- "Do results need to be comparable across harness versions?"

## Extension interactions

- LLM-as-a-judge composes with parallel sharding, but judge rate limits become the shard-count ceiling.
- Regression detection depends on determinism: tolerances only mean something if normalization and judge prompting are pinned.
- Multi-turn evaluation multiplies state; the harness needs per-turn transcripts stored incrementally, not one growing in-memory object.
