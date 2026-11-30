# Diagrams
This directory contains cross-cutting Mermaid diagrams for the GenAI systems documentation.

| Diagram | Topic | Referenced From |
|---------|-------|-----------------|
| [`cross_cut_1.mmd`](./cross_cut_1.mmd) | End-to-end request path with input/output guardrails and governance | [Safety & Governance](../00-concepts/safety-governance/README.md) |
| [`cross_cut_2.mmd`](./cross_cut_2.mmd) | Token cost and latency budget pipeline (TTFT, TPOT, caching, routing) | [Token Economics: Cost & Latency](../00-concepts/token-cost-latency/README.md) |
| [`cross_cut_3.mmd`](./cross_cut_3.mmd) | LLMOps observability, OpenTelemetry spans, PII redaction, and drift alerts | [LLMOps & Observability](../00-concepts/llmops-observability/README.md) |
| [`cross_cut_4.mmd`](./cross_cut_4.mmd) | Multi-tenant isolation, prefix-cache keying, and budget-aware cascading | [Model Routing & Orchestration](../00-concepts/model-routing-orchestration/README.md) |
| [`cross_cut_5.mmd`](./cross_cut_5.mmd) | Offline CI/CD trust gates and online production evaluation feedback loop | [LLM Evaluation](../00-concepts/llm-evaluation/README.md) |
| [`gen_pat_agent.mmd`](./gen_pat_agent.mmd) | Agent loop pattern (Plan -> Act -> Observe -> Repeat) with iteration guard | [GenAI Design Patterns](../00-concepts/genai-design-patterns/README.md) |
| [`gen_pat_rag.mmd`](./gen_pat_rag.mmd) | RAG design pattern across offline indexing and online retrieval/generation | [GenAI Design Patterns](../00-concepts/genai-design-patterns/README.md) |
| [`kv_cache_paged.mmd`](./kv_cache_paged.mmd) | PagedAttention virtual-to-physical KV-cache block mapping and Copy-on-Write | [Streaming & KV-Cache](../00-concepts/streaming-kv-cache/README.md) |
| [`llm_eval_online.mmd`](./llm_eval_online.mmd) | Online LLM evaluation, telemetry sampling, judge scoring, and golden-set loop | [LLM Evaluation](../00-concepts/llm-evaluation/README.md) |
| [`llm_sys_cache.mmd`](./llm_sys_cache.mmd) | Multi-tier semantic cache and shared prefix/KV-cache request flow | [LLM-Oriented System Design](../00-concepts/llm-system-design/README.md) |
| [`lora_serve.mmd`](./lora_serve.mmd) | Multi-tenant LoRA serving with shared base VRAM, host RAM adapters, and BGMV | [Model Adaptation & LoRA](../00-concepts/model-adaptation-lora/README.md) |
| [`rag-eval-metrics.mmd`](./rag-eval-metrics.mmd) | RAG retrieval metrics (Recall@K, MRR, NDCG) and generation metrics (Faithfulness, Relevance) | [RAG Evaluation Metrics](../00-concepts/rag-architecture/RAG-EVALUATION.md) |
| [`rag_vector.mmd`](./rag_vector.mmd) | RAG vector indexing, metadata pre-filtering, ANN search, and reranking | [RAG Architecture](../00-concepts/rag-architecture/README.md) |
