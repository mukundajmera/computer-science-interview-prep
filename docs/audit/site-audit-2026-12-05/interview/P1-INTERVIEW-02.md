# P1-INTERVIEW-02 — Interview mode pages

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-02-F01 | All 14 pages listed below | 4 | P1 | Evidence JSON: `pages[*].level_badges_shown: []`, `level_badge_count: 0` (all records). The session page renders only `InterviewStepper` and `SolutionReveal` (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`); unlike the curated GenAI HLD items, it does not display their `difficulty: "advanced"` metadata (`apps/portal/src/components/interview/interview-data.ts:616-711`). | Show a visible difficulty badge on each session page and derive it from the problem metadata. Proposed level is Advanced for all pages (see proposals). |
| P1-INTERVIEW-02-F02 | All 14 pages listed below | 6 | P1 | Evidence JSON: `prev_next_links: []`, `has_previous: false`, `has_next: false` on all 14 records. `breadcrumb: true` shows a section return path, but the only Previous/Next controls in the page source navigate interview steps, not neighboring problem pages (`apps/portal/src/components/interview/InterviewStepper.tsx:168-189`). | Add previous/next problem links in the GenAI HLD sequence, retaining the breadcrumb to return to Interview Mode. |
| P1-INTERVIEW-02-F03 | All 14 pages listed below | 5 | P2 | `apps/portal/src/components/interview/interview-data.ts:616-711` puts all 14 GenAI HLD problems in one uninterrupted list, all `advanced`; evidence JSON records no page-level order/navigation. The sequence moves from RAG/chat to agents/evaluation/retrieval, then back to enterprise RAG/search and serving/fine-tuning topics without indicating prerequisites. | Label these as independent practice prompts or provide a learner-facing progression: Document Q&A (RAG) → Semantic Retrieval → AI Search / Enterprise RAG → application cases (chat, copilot, Text-to-SQL, voice) → evaluation / orchestration / recommendation → fine-tuning and inference-serving infrastructure. Link prerequisite concepts for readers who need them. |

Affected pages: `/interview/genai-hld/agentic-workflow-orchestrator/`; `/interview/genai-hld/ai-coding-copilot/`; `/interview/genai-hld/ai-search-engine/`; `/interview/genai-hld/document-qa-rag/`; `/interview/genai-hld/fine-tuning-pipeline/`; `/interview/genai-hld/inference-serving-platform/`; `/interview/genai-hld/llm-eval-benchmark-platform/`; `/interview/genai-hld/llm-inference-serving-engine/`; `/interview/genai-hld/multi-tenant-chat-assistant/`; `/interview/genai-hld/multi-tenant-enterprise-rag/`; `/interview/genai-hld/recommendation-feature-store/`; `/interview/genai-hld/semantic-retrieval-platform/`; `/interview/genai-hld/text-to-sql-assistant/`; `/interview/genai-hld/voice-assistant/`.

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/genai-hld/agentic-workflow-orchestrator/` | — | Advanced | Orchestration requires reasoning about agent/tool failure and production-scale workflow design; curated metadata marks it advanced (`interview-data.ts:637-641`); its coach answer estimates scale (`solutions/genai-hld-agentic-workflow-orchestrator.md:9-38`). |
| `/interview/genai-hld/ai-coding-copilot/` | — | Advanced | Production copilot design covers scale and strict data/security isolation (`interview-data.ts:630-634`; `solutions/genai-hld-ai-coding-copilot.md:19-33`). |
| `/interview/genai-hld/ai-search-engine/` | — | Advanced | Web-scale retrieval, latency budgets, freshness, safety, and resilience require multiple system-design prerequisites (`interview-data.ts:672-676`; `solutions/genai-hld-ai-search-engine.md:9-17, 62`). |
| `/interview/genai-hld/document-qa-rag/` | — | Advanced | The design combines token/cost budgets, ingestion and query paths, retrieval, safety, and evaluation (`interview-data.ts:616-620`; `solutions/genai-hld-document-qa-rag.md:9-58`). |
| `/interview/genai-hld/fine-tuning-pipeline/` | — | Advanced | LoRA training assumes model adaptation, GPU scheduling, checkpointing, evaluation gates, and tenant isolation (`interview-data.ts:679-683`; `solutions/genai-hld-fine-tuning-pipeline.md:9-24`). |
| `/interview/genai-hld/inference-serving-platform/` | — | Advanced | Multi-tenant GPU fleet design includes prefill/decode, KV cache, availability and tail-latency targets (`interview-data.ts:686-690`; `solutions/genai-hld-inference-serving-platform.md:9-19`). |
| `/interview/genai-hld/llm-eval-benchmark-platform/` | — | Advanced | This is a multi-component evaluation platform with scale, data, metrics, and CI/CD concerns (`interview-data.ts:644-648`; `solutions/genai-hld-llm-eval-benchmark-platform.md:9-38`). |
| `/interview/genai-hld/llm-inference-serving-engine/` | — | Advanced | High-throughput model serving and capacity/latency trade-offs are senior-level system design (`interview-data.ts:658-662`; `solutions/genai-hld-llm-inference-serving-engine.md:9-32`). |
| `/interview/genai-hld/multi-tenant-chat-assistant/` | — | Advanced | The design combines chat, RAG/model integration, and cross-tenant data isolation (`interview-data.ts:623-627`; `solutions/genai-hld-multi-tenant-chat-assistant.md:9-31`). |
| `/interview/genai-hld/multi-tenant-enterprise-rag/` | — | Advanced | Enterprise-scale RAG adds multi-tenant isolation and retrieval SLAs (`interview-data.ts:665-669`; `solutions/genai-hld-multi-tenant-enterprise-rag.md:9-32`). |
| `/interview/genai-hld/recommendation-feature-store/` | — | Advanced | Requires offline/online feature architecture, point-in-time correctness, ranking and latency budgeting (`interview-data.ts:693-697`; `solutions/genai-hld-recommendation-feature-store.md:9-29`). |
| `/interview/genai-hld/semantic-retrieval-platform/` | — | Advanced | A retrieval platform combines vector search, scale/capacity estimation, and low-latency serving (`interview-data.ts:651-655`; `solutions/genai-hld-semantic-retrieval-platform.md:9-33`). |
| `/interview/genai-hld/text-to-sql-assistant/` | — | Advanced | Production Text-to-SQL needs schema retrieval, safe query generation/execution, tenant isolation, and capacity planning (`interview-data.ts:700-704`; `solutions/genai-hld-text-to-sql-assistant.md:9-32`). |
| `/interview/genai-hld/voice-assistant/` | — | Advanced | Real-time streaming ASR/LLM/TTS, barge-in and tight latency budgets involve concurrency and failure-mode trade-offs (`interview-data.ts:707-711`; `solutions/genai-hld-voice-assistant.md:9-32`). |

## Not checked

- I did not independently revisit the live pages in a browser; the supplied rendered Playwright crawl is treated as the live-page observation, as instructed.
- No external links were present in the evidence (`link_counts.external: 0` for every page), so external-host behavior was not applicable. The supplied link checker reports `broken_or_blocked_links: []` for all pages.
- Check 2 was considered satisfied: although coach answers are separate source documents, the page fetches their reveal route and injects its `[data-reveal-content]` into the current page (`apps/portal/src/components/content/RevealPanel.tsx:51-71`), rather than requiring navigation. The interactive steps contain prompts and tips (`InterviewStepper.tsx:129-145`).
- Check 1 had no reported rendering defects: all 14 records show HTTP 200, one H1, no raw Markdown, zero unrendered Mermaid blocks, no overflow at either viewport, and no console errors. The reported `headings_with_no_body` entry is the first step title; source shows the step prompt and tips following it (`InterviewStepper.tsx:129-145`), so I did not treat that detector entry as an empty section.
- Check 3 had no reported dead or blocked links in the supplied crawl. Check 7 was assessed from the rendered text and source: the step prompts and coach answers use interview/system-design terminology; emoji labels alone did not indicate a childish tone.
