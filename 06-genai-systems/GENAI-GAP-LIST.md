# GenAI Track — Gap Analysis

> **Purpose:** Track folder-count completeness of every artifact in `06-genai-systems/` so contributors can pick up missing work quickly. Volatile provider/model/pricing/safety claims are tracked in [`../resources/GENAI-CURRENTNESS-LEDGER.md`](../resources/GENAI-CURRENTNESS-LEDGER.md) and checked with `python3 -B scripts/check_genai_currentness.py`.
>
> **Last updated:** 2026-11-28

## Status Legend

| Icon | Meaning |
|------|---------|
| ✅   | Done — content exists and is complete |
| 🔜   | Missing — directory or files not yet created |
| ⚠️   | Incomplete — exists but needs expansion |

---

## Gap Table

| Subsection | Item | File path | Status | Notes |
|---|---|---|---|---|
| **00-concepts** | agents-mcp-memory | `00-concepts/agents-mcp-memory/` | ✅ done | |
| **00-concepts** | fine-tuning-and-adaptation | `00-concepts/fine-tuning-and-adaptation/` | ✅ done | |
| **00-concepts** | genai-design-patterns | `00-concepts/genai-design-patterns/` | ✅ done | |
| **00-concepts** | inference-serving | `00-concepts/inference-serving/` | ✅ done | |
| **00-concepts** | llm-evaluation | `00-concepts/llm-evaluation/` | ✅ done | |
| **00-concepts** | llm-system-design | `00-concepts/llm-system-design/` | ✅ done | |
| **00-concepts** | llmops-observability | `00-concepts/llmops-observability/` | ✅ done | |
| **00-concepts** | ml-generalization | `00-concepts/ml-generalization/` | ✅ done | |
| **00-concepts** | model-adaptation-lora | `00-concepts/model-adaptation-lora/` | ✅ done | |
| **00-concepts** | model-routing-orchestration | `00-concepts/model-routing-orchestration/` | ✅ done | |
| **00-concepts** | prompting-tools-agents | `00-concepts/prompting-tools-agents/` | ✅ done | |
| **00-concepts** | rag-architecture | `00-concepts/rag-architecture/` | ✅ done | |
| **00-concepts** | rope-positional-embedding | `00-concepts/rope-positional-embedding/` | ✅ done | |
| **00-concepts** | safety-eval | `00-concepts/safety-eval/` | ✅ done | |
| **00-concepts** | safety-governance | `00-concepts/safety-governance/` | ✅ done | |
| **00-concepts** | streaming-kv-cache | `00-concepts/streaming-kv-cache/` | ✅ done | |
| **00-concepts** | token-cost-latency | `00-concepts/token-cost-latency/` | ✅ done | |
| **00-concepts** | vector-databases | `00-concepts/vector-databases/` | ✅ done | |
| **01-llm-lld-projects** | ai-safety-guardrails | `01-llm-lld-projects/ai-safety-guardrails/` | ✅ done | |
| **01-llm-lld-projects** | chunker-metadata-indexer | `01-llm-lld-projects/chunker-metadata-indexer/` | ✅ done | |
| **01-llm-lld-projects** | context-window-manager | `01-llm-lld-projects/context-window-manager/` | ✅ done | |
| **01-llm-lld-projects** | conversation-memory-store | `01-llm-lld-projects/conversation-memory-store/` | ✅ done | |
| **01-llm-lld-projects** | embedding-service | `01-llm-lld-projects/embedding-service/` | ✅ done | |
| **01-llm-lld-projects** | evaluation-harness | `01-llm-lld-projects/evaluation-harness/` | ✅ done | |
| **01-llm-lld-projects** | llm-request-orchestrator | `01-llm-lld-projects/llm-request-orchestrator/` | ✅ done | |
| **01-llm-lld-projects** | multi-agent-orchestrator | `01-llm-lld-projects/multi-agent-orchestrator/` | ✅ done | |
| **01-llm-lld-projects** | prompt-builder | `01-llm-lld-projects/prompt-builder/` | ✅ done | |
| **01-llm-lld-projects** | retriever-ranker | `01-llm-lld-projects/retriever-ranker/` | ✅ done | |
| **01-llm-lld-projects** | safety-filter-policy-engine | `01-llm-lld-projects/safety-filter-policy-engine/` | ✅ done | |
| **01-llm-lld-projects** | semantic-embedding-cache | `01-llm-lld-projects/semantic-embedding-cache/` | ✅ done | |
| **01-llm-lld-projects** | speculative-decoding-cache | `01-llm-lld-projects/speculative-decoding-cache/` | ✅ done | |
| **01-llm-lld-projects** | streaming-token-aggregator | `01-llm-lld-projects/streaming-token-aggregator/` | ✅ done | |
| **01-llm-lld-projects** | token-streaming-server | `01-llm-lld-projects/token-streaming-server/` | ✅ done | |
| **01-llm-lld-projects** | tool-router | `01-llm-lld-projects/tool-router/` | ✅ done | |
| **01-llm-lld-projects** | vector-store-inverted-index | `01-llm-lld-projects/vector-store-inverted-index/` | ✅ done | |
| **02-llm-hld-projects** | agentic-workflow-orchestrator | `02-llm-hld-projects/agentic-workflow-orchestrator/` | ✅ done | |
| **02-llm-hld-projects** | ai-coding-copilot | `02-llm-hld-projects/ai-coding-copilot/` | ✅ done | |
| **02-llm-hld-projects** | document-qa-rag | `02-llm-hld-projects/document-qa-rag/` | ✅ done | |
| **02-llm-hld-projects** | fine-tuning-pipeline | `02-llm-hld-projects/fine-tuning-pipeline/` | ✅ done | |
| **02-llm-hld-projects** | inference-serving-platform | `02-llm-hld-projects/inference-serving-platform/` | ✅ done | |
| **02-llm-hld-projects** | llm-eval-benchmark-platform | `02-llm-hld-projects/llm-eval-benchmark-platform/` | ✅ done | |
| **02-llm-hld-projects** | llm-evaluation-safety-platform | `02-llm-hld-projects/llm-evaluation-safety-platform/` | ✅ done | |
| **02-llm-hld-projects** | llm-inference-serving-engine | `02-llm-hld-projects/llm-inference-serving-engine/` | ✅ done | |
| **02-llm-hld-projects** | llm-safety-eval-platform | `02-llm-hld-projects/llm-safety-eval-platform/` | ✅ done | |
| **02-llm-hld-projects** | multi-tenant-chat-assistant | `02-llm-hld-projects/multi-tenant-chat-assistant/` | ✅ done | |
| **02-llm-hld-projects** | multi-tenant-enterprise-rag | `02-llm-hld-projects/multi-tenant-enterprise-rag/` | ✅ done | |
| **02-llm-hld-projects** | recommendation-feature-store | `02-llm-hld-projects/recommendation-feature-store/` | ✅ done | |
| **02-llm-hld-projects** | semantic-retrieval-platform | `02-llm-hld-projects/semantic-retrieval-platform/` | ✅ done | |
| **02-llm-hld-projects** | text-to-sql-assistant | `02-llm-hld-projects/text-to-sql-assistant/` | ✅ done | |
| **02-llm-hld-projects** | voice-assistant | `02-llm-hld-projects/voice-assistant/` | ✅ done | |
| **Framework docs** | GENAI-SD-FRAMEWORK.md | `GENAI-SD-FRAMEWORK.md` | ✅ done | |
| **Framework docs** | CLASSIC-VS-GENAI.md | `CLASSIC-VS-GENAI.md` | ✅ done | |
| **Framework docs** | PITFALLS.md | `PITFALLS.md` | ✅ done | |

---

## 2025-26 Staff-Level Gaps

| Task | Title | Path | Status | Notes |
|---|---|---|---|---|
| GENAI-001 | GENAI-001 — Register `semantic-retrieval-platform` in all indexes | `06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/` | ⚠️ | Listed in root/section READMEs and `CONTENT-MAP.md`; still unchecked with a warning marker in `06-genai-systems/README.md`. |
| GENAI-002 | GENAI-002 — Expand `semantic-retrieval-platform` to HLD-template parity | `06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/` | ✅ | Full HLD doc set, 6 diagrams, and Python reference implementation present. |
| GENAI-003 | GENAI-003 — Fix GAP-LIST truthfulness, empty `diagrams/`, duplicate eval HLDs | `06-genai-systems/diagrams/` | ⚠️ | 40 `.mmd` diagrams populated and duplicate eval HLDs deprecated to redirects; first Gap Table still omits `ai-search-engine`. |
| GENAI-004 | GENAI-004 — Add inline Mermaid diagrams to all 11 concept docs | `06-genai-systems/00-concepts/` | ✅ | Inline Mermaid diagrams present in all 18 concept READMEs. |
| GENAI-005 | GENAI-005 — Deepen RAG architecture to staff level | `06-genai-systems/00-concepts/rag-architecture/` | ✅ | Includes `README.md`, `ADVANCED-RAG.md`, and `RAG-EVALUATION.md`. |
| GENAI-006 | GENAI-006 — New concept: LLM inference serving | `06-genai-systems/00-concepts/inference-serving/` | ✅ | Includes `README.md` and `INTERVIEW-QA.md`. |
| GENAI-007 | GENAI-007 — New concept: agents, MCP/A2A and memory architectures | `06-genai-systems/00-concepts/agents-mcp-memory/` | ✅ | Includes `README.md` and `INTERVIEW-QA.md`. |
| GENAI-008 | GENAI-008 — New concept: fine-tuning vs RAG vs prompting | `06-genai-systems/00-concepts/fine-tuning-and-adaptation/` | ✅ | Includes `README.md` and `INTERVIEW-QA.md`. |
| GENAI-009 | GENAI-009 — Deepen guardrails and prompt-injection security | `06-genai-systems/00-concepts/safety-governance/` | ✅ | Includes `README.md` and `PROMPT-INJECTION-AND-GUARDRAILS.md`. |
| GENAI-010 | GENAI-010 — New concept: LLMOps, observability, multi-tenancy and cost budgets | `06-genai-systems/00-concepts/llmops-observability/` | ✅ | Includes `README.md` and `INTERVIEW-QA.md`. |
| GENAI-011 | GENAI-011 — New HLD: LLM inference serving platform | `06-genai-systems/02-llm-hld-projects/inference-serving-platform/` | ⚠️ | Core docs and `INTERVIEW-GUIDE.md` exist; missing `diagrams/`, `PITFALLS.md`, and `RUBRIC.md`. |
| GENAI-012 | GENAI-012 — New HLD: fine-tuning / model-training pipeline | `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/` | ✅ | Includes `PROBLEM.md`, `DESIGN.md`, `APPROACH.md`, and `diagrams/architecture.mmd`. |
| GENAI-013 | GENAI-013 — New HLD: AI search engine (Perplexity-like) | `06-genai-systems/02-llm-hld-projects/ai-search-engine/` | ✅ | Full 6-doc HLD pack and 3 Mermaid diagrams present. |
| GENAI-014 | GENAI-014 — New HLD: text-to-SQL / analytics assistant | `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/` | ⚠️ | All 6 Markdown docs exist; missing `diagrams/` subfolder with `.mmd` sources. |
| GENAI-015 | GENAI-015 — New HLD: guardrails / AI gateway | — | 🔜 | No HLD directory exists yet. |
| GENAI-016 | GENAI-016 — New HLD: recommendation system with feature store | `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/` | ✅ | Full 8-doc HLD pack and 3 Mermaid diagrams present. |
| GENAI-017 | GENAI-017 — New HLD: image/video generation service | — | 🔜 | No HLD directory exists yet. |
| GENAI-018 | GENAI-018 — New HLD: real-time voice assistant | `06-genai-systems/02-llm-hld-projects/voice-assistant/` | ⚠️ | Folder, 5 docs, and 3 diagrams exist, but docs are brief stubs (7–46 lines) missing full template sections. |
| GENAI-019 | GENAI-019 — New HLD: GPU cluster scheduling for AI workloads | — | 🔜 | No HLD directory exists yet. |
| GENAI-020 | GENAI-020 — Add semantic-cache and token-budget LLD projects | `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/` | ⚠️ | `semantic-embedding-cache/` exists; missing a dedicated token-budget LLD project. |
| GENAI-021 | GENAI-021 — Add `v2-extended` tracks to key LLD projects | `06-genai-systems/01-llm-lld-projects/` | ✅ | 8 core LLD projects include `v2-extended` and `v3-optimized` tracks. |
| GENAI-022 | GENAI-022 — Document how to run GenAI tests and add an aggregate runner | `06-genai-systems/AGENTS.md` | ⚠️ | Per-project test commands are in `AGENTS.md`; missing README test docs and an aggregate runner script. |
| GENAI-023 | GENAI-023 — Add INTERVIEW-QA / INTERVIEW-GUIDE to every concept and HLD | `06-genai-systems/` | ⚠️ | Present in 5/18 concepts and 5/16 HLDs; missing from 13 concepts and 11 HLDs. |

## Summary

| Subsection | Total | ✅ Done | 🔜 Missing | ⚠️ Incomplete |
|---|---|---|---|---|
| 00-concepts | 18 | 18 | 0 | 0 |
| 01-llm-lld-projects | 17 | 17 | 0 | 0 |
| 02-llm-hld-projects | 15 | 15 | 0 | 0 |
| Framework docs | 3 | 3 | 0 | 0 |
| 2025-26 Staff-Level Gaps | 23 | 12 | 3 | 8 |
| **Total** | **76** | **65** | **3** | **8** |

## Completed This Session

1. ✅ **embedding-service** — Full LLD project with PROBLEM.md, DESIGN.md, APPROACH.md, v1-basic Python implementation (43 tests passing)
2. ✅ **tool-router** — Full LLD project with PROBLEM.md, DESIGN.md, APPROACH.md, v1-basic Python implementation (57 tests passing)
3. ✅ **evaluation-harness** — Full LLD project with PROBLEM.md, DESIGN.md, APPROACH.md, v1-basic Python implementation (63 tests passing)
4. ✅ **llm-safety-eval-platform** — APPROACH.md expanded from 91 to 775 lines
