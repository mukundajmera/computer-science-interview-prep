# P2-GENAI-02 Findings

- Task ID: P2-GENAI-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-02.md`
- Live site reachable: yes. Fetched `/genai/concepts/rope-positional-embedding/` on 2026-12-06; it corroborates the source findings (miscased `Rope Positional Embedding` title, raw `$$...$$` and `$...$` TeX rendered as literal text). All other evidence is from `main` source (commit b33d8103). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured with a browser; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 15 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 15 findings in all. No Phase 1 count failed to reproduce; small line-set differences are noted in the F02, F03 and F05 rows.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-02-F01 | CONFIRMED | Mechanism confirmed in source: `apps/portal/src/content/registry.ts:302` (`title: slugToTitle(concept)`), `apps/portal/src/lib/utils.ts:2-7`, `apps/portal/src/components/content/ContentArticlePage.tsx:66` (`<h1>{title}</h1>`). All 8 READMEs open with a `# ` heading at line 1 (`# LLM-Oriented System Design`, `# LLMOps, Observability, Multi-Tenancy, and Cost Budgets`, `# ML Generalization in System Design`, `# Model Adaptation and LoRA`, `# Model Routing & Orchestration`, `# Prompting, Tools & Agents`, `# RAG Architecture`, `# Rotary Position Embedding (RoPE)`), so each page renders two `<h1>`s. Live fetch shows the miscased `Rope Positional Embedding` title. Crawl `h1_count: 2` values not re-measured. |
| P1-GENAI-02-F02 | CONFIRMED | `apps/portal/src/content/loader.ts:181-196` chains `remarkParse` + `remarkGfm` + `remarkRehype` with no math plugin. `rope-positional-embedding/README.md` has `$`/`$$` math at lines 18, 20, 23, 25, 33, 36, 38, 40, 42, 45, 47, 83, 84, 89, 122, 133, 134 as cited (line 89 is inline `$10000$`). The live page renders the `$$ \langle f(q, m), f(k, n) \rangle = g(q, k, m - n) $$` block as literal TeX. |
| P1-GENAI-02-F03 | CONFIRMED | `model-adaptation-lora/README.md` has math at lines 19, 22, 25-29, 32, 34, 44, 50, 52, 54, 58, 60, 68, 98, 99 as cited, plus three more occurrences at 21, 78 and 80 beyond Phase 1's list. Same missing-plugin mechanism (`loader.ts:181-196`). |
| P1-GENAI-02-F04 | CONFIRMED | `ml-generalization/README.md:52,58` use `$P(X)$` and `$P(Y|X)$` inline; literal `$` renders because `loader.ts:181-196` has no math plugin. |
| P1-GENAI-02-F05 | CONFIRMED | `llmops-observability/README.md` has 23 consecutive blank lines at 378-400 (Phase 1 said 379-400, i.e. 22). `### Diagram` at 447-449 links `../../diagrams/cross_cut_3.mmd`, duplicated by `## 📊 Diagrams` at 503-507, which lists 3 `.mmd` files. The 5 inline Mermaid blocks are at 31, 83, 125, 475, 491, matching Phase 1's ranges. |
| P1-GENAI-02-F06 | CONFIRMED | All 10 cited H2 headings go straight into an H3 with no intro sentence: `llm-system-design/README.md:27,179,253`, `ml-generalization/README.md:74`, `model-adaptation-lora/README.md:36`, `model-routing-orchestration/README.md:22`, `prompting-tools-agents/README.md:19,235,318`, `rag-architecture/README.md:25`. |
| P1-GENAI-02-F07 | CONFIRMED | All 8 concept folders contain `INTERVIEW-QA.md`; `## ` Q&A counts are 10 each for `llm-system-design`, `ml-generalization`, `model-adaptation-lora`, `model-routing-orchestration`, `prompting-tools-agents`, `rag-architecture`, `rope-positional-embedding` and 15 for `llmops-observability` — 85 total, matching Phase 1. `apps/portal/src/app/genai/concepts/[concept]/page.tsx:46-66` renders only `concept.markdownFile` (the README), and no page links the QA file. |
| P1-GENAI-02-F08 | CONFIRMED | `rag-architecture/README.md:345-346` links `ADVANCED-RAG.md` (373 lines) and `RAG-EVALUATION.md` (371 lines) — 744 lines of material — plus the omitted 45-line `INTERVIEW-QA.md`, all matching Phase 1. `resource-links.ts` maps only README under `00-concepts/<concept>/`, so these 4-segment paths return null and `rewritePortalHref` falls back to `githubSourceHref` (`resource-links.ts:400-403`), sending readers to GitHub. |
| P1-GENAI-02-F09 | CONFIRMED | The 22 `../../diagrams/*.mmd` links reproduce exactly at the cited lines: `llm-system-design/README.md:320-321`, `llmops-observability/README.md:449,505-507`, `ml-generalization/README.md:168-169`, `model-adaptation-lora/README.md:134-135`, `model-routing-orchestration/README.md:201,209,213-215`, `prompting-tools-agents/README.md:386`, `rag-architecture/README.md:388-389`, `rope-positional-embedding/README.md:154,161,165-166`. `resource-links.ts:281-308` has no `diagrams` branch under `06-genai-systems`, so all 22 fall through to `return "/genai"` (line 307). |
| P1-GENAI-02-F10 | CONFIRMED | `llm-system-design/README.md:203,219,220,290-292` and `prompting-tools-agents/README.md:269,353-356` link named projects (`Prompt Builder`, `AI Copilot HLD`, `RAG-Based Enterprise Search`, `Tool Router`, `Agentic Workflow System`, `Conversational AI Chatbot`) to the generic `../../01-llm-lld-projects/` or `../../02-llm-hld-projects/` roots, which rewrite to `/genai` (`!third` branch in `resource-links.ts`). The target project dirs exist (`prompt-builder`, `tool-router`, `ai-coding-copilot`, `agentic-workflow-orchestrator`, `multi-tenant-chat-assistant`). |
| P1-GENAI-02-F11 | CONFIRMED | `registry.ts:304` hardcodes `difficulty: "advanced"` for every `genaiConcept`, so all 8 pages show `advanced`. The intermediate proposals are assessed in the level table. |
| P1-GENAI-02-F12 | CONFIRMED | `loader.ts:86` (`listDirs(...).sort()`) plus `registry.ts:296` produce strict alphabetical order across all 20 concepts; `/genai/` and `PrevNext` inherit it. The contradictions with the learning order at `00-concepts/README.md:32-47` hold: `rag-architecture` sorts 14th but is learning-order #1; `prompting-tools-agents` sorts 13th but is #3; `model-adaptation-lora` sorts 11th but its track sits after `fine-tuning-and-adaptation` (unregistered, so absent) and before `dpo-preference-optimization` (#16). Crawl `prev_next_links` order not re-measured. |
| P1-GENAI-02-F13 | CONFIRMED | Same mechanism as P1-GENAI-01-F46: `Breadcrumb.tsx:20` runs segments through `slugToTitle` (`Genai`, miscased concept names) and `route-manifest.ts:160-188` never registers `/genai/concepts`, so the `Concepts` crumb is unlinked plain text. Crawl `has_previous`/`has_next` values not re-measured. |
| P1-GENAI-02-F14 | CONFIRMED | `llmops-observability/README.md` has 39 `## ` headings: 35 numbered sections plus an unnumbered template tail starting at 451 (`## When to Use This Stack`). Four separate conclusion sections confirmed: `## 17. Final Thoughts on LLMOps` (244), `## 24. Final Summary` (326), `## 28. Conclusion on Cost Management` (360), `## 35. Final Architectural Considerations` (443). Filler transitions at 250 (`Below is an exhaustive look...`), 365 (`To truly master LLMOps...`) and 445 (`As the field matures...`). |
| P1-GENAI-02-F15 | CONFIRMED | `model-routing-orchestration/README.md:12` (`"What's 2+2?"`), 131 (`"What time is it in Tokyo?"`), 133 (`"Translate 'hello' to French"`) and `prompting-tools-agents/README.md:61-62` (`"If a train travels 60 mph for 2.5 hours"`) confirmed verbatim. |

## New findings

None beyond the Phase 1 list for these 8 pages.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-02-F02 | `/genai/concepts/rope-positional-embedding/` | P0 | `apps/portal/src/content/loader.ts` (math plugin) or the README (plain math) |
| P1-GENAI-02-F01 | all 8 pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) and acronym casing via `registry.ts` / `utils.ts` |
| P1-GENAI-02-F03, F04 | 2 concept pages | P1 | `apps/portal/src/content/loader.ts` (math plugin) |
| P1-GENAI-02-F07, F08 | all 8 pages + `/genai/concepts/rag-architecture/` | P1 | `apps/portal/src/app/genai/concepts/[concept]/page.tsx` and `registry.ts` (render `INTERVIEW-QA.md`, `ADVANCED-RAG.md`, `RAG-EVALUATION.md`); `resource-links.ts` for internal routing |
| P1-GENAI-02-F09, F10 | all 8 pages | P1 | `apps/portal/src/content/resource-links.ts` (`.mmd` and parent-folder resolution); the Markdown links for F10 |
| P1-GENAI-02-F11 | 3 concept pages | P1 | `apps/portal/src/content/registry.ts` (per-unit difficulty) |
| P1-GENAI-02-F12 | all 8 pages | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order) |
| P1-GENAI-02-F14 | `/genai/concepts/llmops-observability/` | P1 | `06-genai-systems/00-concepts/llmops-observability/README.md` (consolidate 35 sections, one conclusion) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/concepts/llm-system-design/` | advanced | advanced | advanced (token-cost math, 70B KV-cache sizing, three serving architectures) | Yes |
| `/genai/concepts/llmops-observability/` | advanced | advanced | advanced (multi-tenant cost attribution, quota consistency, failover) | Yes |
| `/genai/concepts/ml-generalization/` | advanced | intermediate | intermediate (splits, leakage, drift checklists; no scale math or concurrency) | Yes |
| `/genai/concepts/model-adaptation-lora/` | advanced | advanced | advanced (low-rank math, NF4 quantization, multi-tenant serving kernels) | Yes |
| `/genai/concepts/model-routing-orchestration/` | advanced | intermediate | intermediate (routing/cascading patterns without scale sizing or consistency depth) | Yes |
| `/genai/concepts/prompting-tools-agents/` | advanced | intermediate | intermediate (prompting, tool schemas, ReAct loop; no distributed math) | Yes |
| `/genai/concepts/rag-architecture/` | advanced | advanced | advanced (latency budgets, ANN complexity, failure modes, ACL sequence) | Yes |
| `/genai/concepts/rope-positional-embedding/` | advanced | advanced | advanced (rotation-matrix derivation, relative inner-product proof, NTK/YaRN) | Yes |

## Not checked

- Crawl counters (`h1_count`, `prev_next_links`, `has_previous`/`has_next`, `level_badges_shown`) were not re-measured with a browser; the live fetch returns Markdown. One live page (`rope-positional-embedding`) was fetched and corroborates F01 and F02.
- Interactive client-side behaviors (theme toggle, `MarkCompleteButton` persistence, `SearchBox`, mobile nav drawer, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and label overlap inside rendered Mermaid SVGs and dark-mode styling were not inspected.
- The content of the 5 external URLs on `/genai/concepts/rag-architecture/` was not fetched; Phase 1's crawl recorded HTTP 200 for them.
- The other 12 GenAI concept pages and the LLD/HLD projects are covered by P2-GENAI-01 and P2-GENAI-03 through P2-GENAI-07.
