# Evaluation Safety Platform Design (Deprecated)

This legacy folder previously held a placeholder design for offline LLM evaluation and historical benchmarking.

All content has been consolidated into the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) ([DESIGN.md](../llm-eval-benchmark-platform/DESIGN.md)).

The consolidated platform covers:
- Versioned golden test set management (provenance, train/val/test splits, leakage controls, tenant privacy hashing) and Evol-Instruct synthetic generation
- LLM-as-a-Judge evaluation with position-bias mitigation, self-consistency voting, and RAG triad evaluators
- Automated ELO rating tournament benchmarking and CI/CD quality gates (cost limits, uncertainty/abstention, human escalation)
- Asynchronous online traffic sampling for safety monitoring and red-teaming adversarial workloads
