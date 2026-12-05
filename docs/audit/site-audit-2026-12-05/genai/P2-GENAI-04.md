# P2-GENAI-04 Findings

- Task ID: P2-GENAI-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-04.md`
- Live site reachable: yes. Fetched `/genai/hld/llm-evaluation-safety-platform/` on 2026-12-06; it corroborates the source findings (miscased `Llm Evaluation Safety Platform` title, the DESIGN document's `# Evaluation Safety Platform Design` rendering as a page `<h1>`, and the deprecation notice rendered inline). All other evidence is from `main` source (commit 33493654). Crawl counters such as `h1_count`, `prev_next_links` and `words_in_main` were not re-measured with a browser; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 18 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 18 findings in all. Crawl counters were not re-measured; see "Not checked".

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-04-F01 | CONFIRMED | `document-qa-rag` docs open with `# LLM-Powered Document Q&A (RAG System)` (PROBLEM), `# Document Q&A RAG System Design` (DESIGN), `# Design Approach for Document Q&A RAG System` (APPROACH); with the wrapper `<h1>` (`ContentArticlePage.tsx:66`) that is 4 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-GENAI-04-F02 | CONFIRMED | `fine-tuning-pipeline` docs: `# LoRA Fine-Tuning Pipeline: Problem Statement`, `# LoRA Fine-Tuning Pipeline Design`, `# Approach for LoRA Fine-Tuning Pipeline`; same wrapper mechanism. |
| P1-GENAI-04-F03 | CONFIRMED | `inference-serving-platform` docs: `# Problem Statement: LLM Inference Serving Platform`, `# Design: ...`, `# Approach: ...`; same mechanism. |
| P1-GENAI-04-F04 | CONFIRMED | `llm-eval-benchmark-platform` docs: `# LLM Evaluation & Benchmark Platform`, `# System Design: ...`, `# Approach: ...`; same mechanism. |
| P1-GENAI-04-F05 | CONFIRMED | `llm-evaluation-safety-platform` has no `PROBLEM.md` or `APPROACH.md`; only `DESIGN.md:1` (`# Evaluation Safety Platform Design`) renders under the wrapper title, hence 2 `<h1>`s. Live fetch corroborates. See also new finding N01. |
| P1-GENAI-04-F06 | CONFIRMED | `llm-inference-serving-engine` docs: `# 📝 Requirements Clarification: ...`, `# 🏗️ System Design: ...`, `# 🛠️ Approach: ...`; same mechanism (4 `<h1>`s). |
| P1-GENAI-04-F07 | CONFIRMED | `llm-safety-eval-platform` has no `PROBLEM.md` or `APPROACH.md`; only `DESIGN.md:1` (`# Safety Evaluation Platform Design`) renders under the wrapper title, hence 2 `<h1>`s. See also new finding N01. |
| P1-GENAI-04-F08 | CONFIRMED | `multi-tenant-chat-assistant` docs: `# Multi-Tenant Chat Assistant Platform`, `# Multi-Tenant Chat Assistant System Design`, `# Design Approach for Multi-Tenant Chat Assistant`; same mechanism (4 `<h1>`s). |
| P1-GENAI-04-F09 | CONFIRMED | Sorted HLD order places `document-qa-rag` 4th of 16, between `ai-search-engine` and `fine-tuning-pipeline` (`registry.ts:334` + `loader.ts:86`; `PrevNext.tsx:22-27` keeps registry order). Crawl prev/next text not re-measured. |
| P1-GENAI-04-F10 | CONFIRMED | Sorted order: `fine-tuning-pipeline` 5th, between `document-qa-rag` and `inference-serving-platform`, before both serving deep dives. Same mechanism. |
| P1-GENAI-04-F11 | CONFIRMED | Sorted order: `inference-serving-platform` 6th; the adjacent engine deep dive (`llm-inference-serving-engine`) sorts 9th, later in the list. Same mechanism. |
| P1-GENAI-04-F12 | CONFIRMED | Sorted order: `llm-eval-benchmark-platform` 7th, followed by the deprecated `llm-evaluation-safety-platform` 8th. The deprecation is verbatim in `llm-evaluation-safety-platform/README.md:1-14` ("# ⚠️ Deprecated ... consolidated into ... llm-eval-benchmark-platform ... Kept for Historical context"). Same ordering mechanism. |
| P1-GENAI-04-F13 | CONFIRMED | `llm-evaluation-safety-platform` sorts 8th, between its active successor (7th) and `llm-inference-serving-engine` (9th), so the retired page sits inside the active sequence. Deprecation source cited in F12. |
| P1-GENAI-04-F14 | CONFIRMED | `llm-inference-serving-engine` sorts 9th, after both evaluation projects (7th, 8th); its DESIGN covers serving internals (`llm-inference-serving-engine/DESIGN.md:13-48`). Same mechanism. |
| P1-GENAI-04-F15 | CONFIRMED | `llm-safety-eval-platform` sorts 10th, between `llm-inference-serving-engine` (9th) and `multi-tenant-chat-assistant` (11th). Its `README.md:1-14` carries the same verbatim deprecation notice. |
| P1-GENAI-04-F16 | CONFIRMED | `multi-tenant-chat-assistant` sorts 11th with the deprecated `llm-safety-eval-platform` as its immediate predecessor; `multi-tenant-enterprise-rag` follows at 12th. The lesson does compose tenant isolation, RAG, routing, safety and billing (`multi-tenant-chat-assistant/APPROACH.md` deep-dive sections). Same mechanism. |
| P1-GENAI-04-F17 | CONFIRMED | Badge shows `advanced` (hardcoded at `registry.ts:340`). `llm-evaluation-safety-platform/DESIGN.md:3,28-32,46-48` confirmed verbatim: "Deprecated ... kept for historical context; new work belongs in the successor project", "Design questions about offline evaluation should be answered from the successor's docs, not this file." `words_in_main=605` not re-measured. |
| P1-GENAI-04-F18 | CONFIRMED | Badge shows `advanced` (hardcoded). `llm-safety-eval-platform/DESIGN.md:3,39-43,51-53` confirmed verbatim: same deprecation notice and "Design questions about real-time safety should be answered from the successor's docs, not this file." `words_in_main=532` not re-measured. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-GENAI-04-N01 | `/genai/hld/llm-evaluation-safety-platform/`, `/genai/hld/llm-safety-eval-platform/` | 2 COMPLETE | P2 | Both deprecated project folders contain only `DESIGN.md` (no `PROBLEM.md`, no `APPROACH.md`), so the portal page renders a single Design tab and the registry marks them `coming-soon` (`registry.ts:341`: status keys off `checkDoc(base, "PROBLEM.md")`). Phase 1 recorded the effect (`h1_count=2`) but not the cause. | Fold into the archive decision (F13/F15/F17/F18): archived pages need no Problem/Approach tabs, but the index should not present them as ordinary coming-soon projects. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-04-F01, F02, F03, F04, F06, F08 | 6 HLD pages | P2 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) plus demoted document titles in the PROBLEM/DESIGN/APPROACH files |
| P1-GENAI-04-F05, F07 | 2 deprecated HLD pages | P2 | same wrapper change; moot if archived (see F13/F15/F17/F18) |
| P1-GENAI-04-F09, F10, F11, F12, F14, F16 | 6 HLD pages | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order) |
| P1-GENAI-04-F13, F15 | 2 deprecated HLD pages | P1 | `apps/portal/src/content/registry.ts` (exclude retired pages from the active sequence) |
| P1-GENAI-04-F17, F18 | 2 deprecated HLD pages | P1 | `apps/portal/src/content/registry.ts` (archive/not-leveled handling instead of the `advanced` badge) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/hld/document-qa-rag/` | advanced | advanced | advanced (capacity planning, retrieval/reranking, failure scenarios) | Yes |
| `/genai/hld/fine-tuning-pipeline/` | advanced | intermediate | intermediate (compact lesson; dataset/scheduling/eval-gate material without scale-failure depth) | Yes |
| `/genai/hld/inference-serving-platform/` | advanced | advanced | advanced (GPU capacity, scheduling, autoscaling, resilience) | Yes |
| `/genai/hld/llm-eval-benchmark-platform/` | advanced | advanced | advanced (judge bias, online sampling, quality gates) | Yes |
| `/genai/hld/llm-evaluation-safety-platform/` | advanced | Archived (not leveled) | Archived (source marks it deprecated, retained for historical context) | Yes |
| `/genai/hld/llm-inference-serving-engine/` | advanced | advanced | advanced (performance modeling, KV cache, speculative decoding) | Yes |
| `/genai/hld/llm-safety-eval-platform/` | advanced | Archived (not leveled) | Archived (source marks it deprecated, retained for historical context) | Yes |
| `/genai/hld/multi-tenant-chat-assistant/` | advanced | advanced | advanced (composes RAG, tenant isolation, routing, safety, billing) | Yes |

## Not checked

- Crawl counters (`h1_count`, `prev_next_links`, `words_in_main`, `level_badges_shown`) were not re-measured with a browser; the live fetch returns Markdown. One live page (`llm-evaluation-safety-platform`) was fetched and corroborates F05 and F17.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The concept pages and the remaining HLD projects are covered by P2-GENAI-01 through P2-GENAI-03 and P2-GENAI-05 through P2-GENAI-07.
