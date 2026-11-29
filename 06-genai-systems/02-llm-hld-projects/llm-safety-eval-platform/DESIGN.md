# Safety Evaluation Platform Design (Deprecated)

This legacy folder previously tracked a standalone design for real-time safety evaluation during inference.

Its evaluation and safety monitoring scope has been consolidated into the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) ([DESIGN.md](../llm-eval-benchmark-platform/DESIGN.md)).

The consolidated platform covers:
- Offline CI/CD regression evaluation against versioned golden test sets and Evol-Instruct synthetic tests
- LLM-as-a-Judge evaluation (with position swaps, self-consistency voting, and human agreement tracking) and RAG triad evaluators
- Asynchronous online traffic sampling (5% Kafka log sampling) with lightweight safety classifiers and hallucination detectors
- Red-teaming adversarial workloads, ELO model benchmarking, and CI/CD quality gates with human escalation

Note: Synchronous inline request/output blocking is explicitly out of scope in the consolidated platform; see [Safety & Governance](../../00-concepts/safety-governance/) for inline guardrail patterns.
