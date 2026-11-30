# Comparison: Evaluation Strategies

## 1. Metric Methodologies

| Strategy | Pros | Cons | Use Case |
| :--- | :--- | :--- | :--- |
| **Traditional NLP (ROUGE/BLEU)** | Extremely fast, zero cost, deterministic. | Ignores semantic meaning; penalizes valid paraphrasing. | Exact match tasks, simple extraction. |
| **LLM-as-a-Judge (Zero-Shot)** | High correlation with human judgment, adaptable. | Expensive, slow, susceptible to prompt biases. | General Q&A, summarizing, RAG triad. |
| **LLM-as-a-Judge (Few-Shot/Chain-of-Thought)** | Highest accuracy, provides rationale for scores. | Very high token consumption, higher latency. | Critical offline CI/CD gating, complex reasoning tasks. |
| **Trained Classifiers (e.g., BERT models)** | Fast, relatively cheap, focused. | Narrow scope (e.g., only detects toxicity, not general quality); requires training data. | Online traffic sampling for specific safety guardrails. |

## 2. Benchmarking Frameworks

| Approach | Pros | Cons | When to choose |
| :--- | :--- | :--- | :--- |
| **Static Golden Sets (e.g., MMLU)** | Standardized, easy to compare across industry. | Models suffer from data contamination (they trained on the test set). | Baseline industry comparisons. |
| **Synthetic Dynamic Sets (Evol-Instruct)** | Prevents overfitting, scales infinitely. | Requires compute to generate; synthetic data may contain hallucinations. | Continuous red-teaming and robust regression testing. |
| **ELO Tournament (A/B testing)** | Reflects relative performance dynamically over time. | Requires continuous evaluation compute; A/B comparisons can be noisy. | Monitoring production model drift and comparing candidate models. |

## How to choose

- **Default stack**: traditional NLP metrics for deterministic tasks, LLM-as-a-Judge (zero-shot) for open-ended tasks, few-shot/CoT judging reserved for CI gating where the cost buys a release decision.
- **Never alone**: a single metric methodology is a red flag. The table rows are complements: cheap deterministic metrics run everywhere, expensive judged metrics run where the decision is expensive.
- **Contamination pressure decides the framework**: if the model provider trains on public data, static golden sets decay; pair a static baseline with synthetic dynamic sets for regression, and ELO for relative drift.

## Combining the rows

- Online guardrails: trained classifiers on sampled traffic, because latency and cost rule out judging every request.
- Offline release gating: few-shot/CoT judge on the golden plus synthetic sets, because a wrong ship/no-ship call costs more than the tokens.
- Production monitoring: ELO tournaments on sampled A/B traffic, because relative drift matters more than absolute scores.

## What the tables do not settle

- Judge prompt design: the same judge model with a different prompt is effectively a different metric; version judge prompts like code.
- Meta-evaluation cadence: any judge choice is only as good as its last correlation check against human labels (see FOLLOW-UPS, "evaluate the evaluator").
- Cost ceilings: the right row depends on the evaluation budget per release; that number must come from the product, not the platform team.

## Common pairing mistakes

- Using ROUGE/BLEU to gate generative tasks: valid paraphrases score as failures, and teams learn to distrust the gate.
- Using ELO for absolute regression detection: ELO is relative; a field-wide quality drop can leave rankings unchanged.
- Using zero-shot judging for CI gating: no rationale, higher variance, and harder to debug a failed gate.

## Scenario recommendations

| Scenario | Metric methodology | Framework |
| :--- | :--- | :--- |
| Pre-merge CI on a code-assistant model | Traditional NLP + few-shot judge on reasoning tasks | Static golden + synthetic regression set |
| Weekly production health check | Zero-shot judge on sampled traffic | ELO tournament against last week's model |
| Safety guardrail on live chat | Trained classifier | Online sampling, no offline framework |
| New model provider evaluation | LLM-as-a-Judge (few-shot) + human spot checks | Static golden for comparability, synthetic for freshness |

## Reading the trade-offs honestly

- Speed and cost pull toward deterministic metrics; validity pulls toward judged ones. Every healthy platform runs both and knows which decisions each one gates.
- Dynamic sets fight contamination but import generator hallucinations; the verification pass in the FOLLOW-UPS file is the admission control.
- ELO reflects relative standing only; anchor it or drift hides.

## Cross-links

- The RUBRIC scores whether a candidate can make these choices and defend them.
- The PITFALLS file catalogs what goes wrong when one row is used for every job.
