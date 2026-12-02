# Evaluation Safety Platform Design

> **Deprecated:** this legacy project has been consolidated into the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/). This document is kept for historical context; new work belongs in the successor project.

## How this differs from sibling
This platform focuses on offline evaluation and benchmarking rather than online, real-time safety interventions. It provides deeper analytics and historical comparisons.

## Legacy scope (historical)

- **Primary job:** run offline evaluation suites against candidate models and record results for later comparison.
- **Contrast:** the sibling platform (llm-safety-eval-platform) handled real-time, inference-time safety checks; this one never sat in the request path.
- **Analytics focus:** historical score comparisons across model versions, suites, and judge configurations.

## Why it was consolidated

- Offline evaluation, online safety sampling, RAG triad scoring, and ELO benchmarking share the same judge infrastructure, worker pools, and result storage.
- Two platforms meant two judge integrations and two definitions of the same metrics; the unified platform keeps one of each.
- The successor covers this project's scope as its offline regression track.

## Where each concern lives now

| Legacy concern | Successor location |
| :--- | :--- |
| Offline evaluation runs | Regression/gating workflow of the benchmark platform |
| Historical comparisons | Result storage and comparison views of the benchmark platform |
| Judge configuration | Unified judge integration with versioned prompts |

## Migration notes

- Treat this directory as read-only reference material.
- When citing historical evaluation results, verify them against the successor platform's records before relying on them.
- Design questions about offline evaluation should be answered from the successor's docs, not this file.

## Legacy data model (historical)

- **Evaluation run:** one execution of a suite against a candidate model, identified by suite version and model version.
- **Result record:** per-example scores plus aggregate metrics, retained for historical comparison.
- **Judge configuration:** judge model, prompt, and rubric, versioned so historical runs remain interpretable.

## Legacy failure modes (historical)

- Judge API outage during a scheduled run: runs queued and retried; no partial results recorded as final.
- Metric drift across judge versions: mitigated by judge versioning, which the successor platform inherits.
- Cross-project metric drift with the sibling platform: the motivating problem for the consolidation.

## Interview value of this file

Use it to explain why offline evaluation platforms exist as a distinct concern (analytics depth, historical comparison) and why that concern no longer justifies a separate service once judge infrastructure is shared.

## Legacy component inventory (historical)

- **Suite runner:** executed an evaluation suite against a candidate model and recorded a run.
- **Result store:** retained per-run scores for historical comparison across model and suite versions.
- **Comparison views:** surfaced deltas between runs; the feature set that justified "deeper analytics" in the scope note.
- **Judge integration:** the shared component whose duplication across the two legacy platforms motivated the merge.

## Cross-links

- [README](./README.md): deprecation notice and successor pointer.
- [Successor platform](../llm-eval-benchmark-platform/): where all current design work lives.

## What the successor covers

- Versioned golden test set management (provenance, train/val/test splits, leakage controls, tenant privacy hashing) and Evol-Instruct synthetic generation
- LLM-as-a-Judge evaluation with position-bias mitigation, self-consistency voting, and RAG triad evaluators
- Automated ELO rating tournament benchmarking and CI/CD quality gates (cost limits, uncertainty/abstention, human escalation)
- Asynchronous online traffic sampling for safety monitoring and red-teaming adversarial workloads

## 📊 Diagrams

This retired design has no diagrams of its own and none were drawn for it, since its architecture now lives in the successor. See the successor's [evaluation platform architecture](../llm-eval-benchmark-platform/diagrams/eval-architecture.mmd).

## 📊 Diagrams

- [Legacy to successor map](./diagrams/legacy-to-successor-map.mmd) - shows the retired offline evaluation concerns and where each one now lives in the unified LLM Evaluation & Benchmark Platform.
