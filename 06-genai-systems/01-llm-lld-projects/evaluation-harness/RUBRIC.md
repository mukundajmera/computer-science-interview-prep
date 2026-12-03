# Evaluation Harness — Interview Scoring Rubric

Use this rubric to evaluate design quality and implementation thinking consistently for the Evaluation Harness project.

> Related: [PROBLEM](./PROBLEM.md) · [APPROACH](./APPROACH.md) · [DESIGN](./DESIGN.md)

---

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies evaluation criteria (exact match, BLEU/ROUGE heuristic, semantic similarity), benchmark dataset schemas, and aggregation. |
| Domain model quality | 25% | Clean abstraction of `MetricEvaluator`, `BenchmarkDataset`, `EvaluationResult`, and `EvaluationHarness`. |
| Pipeline correctness | 25% | Accurate computation of precision, recall, F1, exact match, and handling of empty or edge-case outputs. |
| Reporting & Summary | 20% | Generates structured summary reports with breakdown by test case and overall pass/fail thresholds. |
| Extensibility & Tests | 15% | Uses Strategy pattern for new evaluation metrics, pluggable judge interfaces, zero third-party deps. |

## Performance bands

- `1/5`: Monolithic script doing simple string comparison without metric abstractions or report generation.
- `3/5`: Implements metric evaluator classes, but lacks clean aggregation, threshold gating, or robust edge-case handling.
- `5/5`: Extensible Strategy pattern for evaluators, comprehensive reporting with statistical summaries, threshold assertion runner.

### Worked example: metric math

A strong candidate computes one metric by hand: 8 of 10 predictions match expectations exactly, so exact match is 0.8; if the same run scores precision 0.75 and recall 0.6, F1 is 2 x 0.75 x 0.6 / (0.75 + 0.6) = 0.667. A 3/5 answer computes these but cannot say what happens on an empty prediction or empty reference; a 5/5 answer defines those edges explicitly instead of crashing or returning NaN, and states the convention chosen (for example, empty prediction scores zero, not skip).

### What separates the bands

- **1/5 to 3/5:** the jump is a `MetricEvaluator` abstraction with at least two real metrics and a dataset class decoupled from the runner.
- **3/5 to 5/5:** the jump is aggregation and gating - per-case results roll up into a summary report, and a pass/fail threshold can fail the run, not just print numbers.
- **Reporting:** a 5/5 report breaks results down by test case and by metric, so a regression is attributable to one case without re-running by hand.
- **Extensibility:** adding a metric is a new `MetricEvaluator`, not an edit to the harness loop; judges are pluggable interfaces so heuristic and model-graded evaluation share one path.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
