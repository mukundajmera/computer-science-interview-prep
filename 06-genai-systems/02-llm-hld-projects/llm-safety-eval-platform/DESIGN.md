# Safety Evaluation Platform Design

> **Deprecated:** this legacy project has been consolidated into the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/). This document is kept for historical context; new work belongs in the successor project.

## How this differs from sibling
This platform serves real-time evaluation requests to block harmful prompt injections or outputs during inference, in contrast to offline benchmarking workflows.

## Legacy scope (historical)

- **Primary job:** real-time, inference-time safety evaluation: screen prompts and model outputs during serving and block harmful content.
- **Contrast:** the sibling platform (llm-evaluation-safety-platform) handled offline benchmarking; this one sat in the live request path, where latency and fail-open/fail-closed policy are first-order concerns.

## Architecture Diagrams

### System Flow
```mermaid
graph TD;
    A[Client request] --> B[Real-time safety evaluation];
    B -->|allow| C[LLM inference];
    B -->|block| D[Safe refusal response];
    C --> E[Output safety evaluation];
    E -->|allow| F[Stream response];
    E -->|block| D;
```

### Component Flow
```mermaid
graph TD;
    C1[Request intake] --> C2[Policy evaluation];
    C2 --> C3[Action: allow / block / flag];
    C3 --> C4[Decision audit log];
```

## Why it was consolidated

- Real-time safety checks and offline evaluation share judge models, policy definitions, and result schemas.
- The unified platform covers this project's scope as its online safety track, reusing the same judge infrastructure with the latency posture the request path requires.

## Migration notes

- Treat this directory as read-only reference material.
- The mermaid diagrams above replaced earlier placeholder diagrams ("System A" / "System C") that carried no information; they reconstruct the documented real-time flow only, and do not add new design decisions.
- Design questions about real-time safety should be answered from the successor's docs, not this file.

## Legacy operational posture (historical)

- **Latency:** evaluation sat in the request path, so the budget was per-request milliseconds, not batch hours.
- **Fail policy:** the block path returned a safe refusal; availability and safety traded explicitly at this layer.
- **Audit:** every decision was logged, since blocked content decisions need after-the-fact review.

## Interview value of this file

Use it to explain the real-time safety posture (latency budget, fail-open versus fail-closed, audit logging) and why that posture now lives as the online track of the unified platform rather than a standalone service.

## Cross-links

- [README](./README.md): deprecation notice and successor pointer.
- [Successor platform](../llm-eval-benchmark-platform/): where all current design work lives.

## What the successor covers

- Offline CI/CD regression evaluation against versioned golden test sets and Evol-Instruct synthetic tests
- LLM-as-a-Judge evaluation (with position swaps, self-consistency voting, and human agreement tracking) and RAG triad evaluators
- Asynchronous online traffic sampling (5% Kafka log sampling) with lightweight safety classifiers and hallucination detectors
- Red-teaming adversarial workloads, ELO model benchmarking, and CI/CD quality gates with human escalation

Note: synchronous inline request/output blocking is explicitly out of scope in the consolidated platform; see [Safety & Governance](../../00-concepts/safety-governance/) for inline guardrail patterns.

## 📊 Diagrams

This retired design has no separate diagram files. Its two Mermaid diagrams are inline under [Architecture Diagrams](#architecture-diagrams): the real-time request and response safety flow, and the policy evaluation and audit flow. For a current diagram, see the successor's [evaluation platform architecture](../llm-eval-benchmark-platform/diagrams/eval-architecture.mmd).
