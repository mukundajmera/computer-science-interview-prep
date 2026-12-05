# P2-GENAI-03 Findings

- Task ID: P2-GENAI-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-03.md`
- Live site reachable: yes. Fetched `/genai/hld/ai-search-engine/` on 2026-12-06; it corroborates the source findings (miscased `Ai Search Engine` title, the source document's `# PROBLEM for AI Search Engine (Perplexity-style)` rendering as a page `<h1>` under the wrapper title). All other evidence is from `main` source (commit d76d63de). Crawl counters such as `h1` lists, `prev_next_links` and `words_in_main` were not re-measured with a browser; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 22 CONFIRMED, 1 NOT SUPPORTED, 0 CANNOT TELL. 23 findings in all. One Phase 1 word count could not be reproduced (F18); F22's wording understates the APPROACH document. See those rows.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-03-F01 | CONFIRMED | `safety-eval/README.md:1` is `# Safety, Evaluation & Governance — Consolidated Reference`; wrapper adds `<h1>Safety Eval</h1>` (`ContentArticlePage.tsx:66`, route `page.tsx:60-66`). Two `<h1>`s, miscased wrapper title. |
| P1-GENAI-03-F02 | CONFIRMED | `safety-governance/README.md:1` is `# Safety & Governance`; same wrapper mechanism. |
| P1-GENAI-03-F03 | CONFIRMED | `streaming-kv-cache/README.md:1` is `# Streaming & KV-Cache`; same mechanism, `Kv` miscased. |
| P1-GENAI-03-F04 | CONFIRMED | `token-cost-latency/README.md:1` is `# Token Economics: Cost & Latency`; same mechanism. |
| P1-GENAI-03-F05 | CONFIRMED | `vector-databases/README.md:1` is `# Vector Databases`; same mechanism (here the two `<h1>`s differ only in the trailing anchor). |
| P1-GENAI-03-F06 | CONFIRMED | `agentic-workflow-orchestrator` docs open with `# Agentic Workflow Orchestrator` (PROBLEM), `# Agentic Workflow Orchestrator System Design` (DESIGN), `# Design Approach for Agentic Workflow Orchestrator` (APPROACH); with the wrapper title that is 4 `<h1>`s. Route loads the three docs at `app/genai/hld/[project]/page.tsx:51-66`. |
| P1-GENAI-03-F07 | CONFIRMED | `ai-coding-copilot` docs: `# AI Coding Copilot`, `# AI Coding Copilot System Design`, `# Design Approach for AI Coding Copilot`; same route and wrapper. |
| P1-GENAI-03-F08 | CONFIRMED | `ai-search-engine` docs: `# PROBLEM for AI Search Engine (Perplexity-style)`, `# DESIGN for ...`, `# APPROACH for ...`; same route and wrapper. Live fetch shows the PROBLEM heading rendered as a page `<h1>`. |
| P1-GENAI-03-F09 | CONFIRMED | `safety-eval` sorts 16th of 20 concept dirs, after `rope-positional-embedding` and before `safety-governance`; registry uses sorted dirs (`registry.ts:296`, `loader.ts:86`) and `PrevNext.tsx:22-26` keeps registry order. Crawl prev/next text not re-measured. |
| P1-GENAI-03-F10 | CONFIRMED | Sorted order puts `safety-governance` (17th) after `safety-eval` (16th), while the learning order places Safety & Governance #4 and Safety, Eval & Governance #7 (`00-concepts/README.md:32-47`). Same registry/PrevNext mechanism. |
| P1-GENAI-03-F11 | NOT SUPPORTED | The ordering fact holds (`streaming-kv-cache` sorts 18th, before `token-cost-latency` 19th; registry `registry.ts:296` + `loader.ts:86`; `PrevNext.tsx:22-26`), but the claimed prerequisite violation is contradicted by the repo's own learning order, which also places Streaming & KV-Cache (#10) before Token Economics (#11) at `00-concepts/README.md:41-42`. The recommended fix (token/cost before streaming/cache) would reverse the curated order. Crawl prev/next text not re-measured. |
| P1-GENAI-03-F12 | CONFIRMED | Sorted order puts `token-cost-latency` (19th) after `streaming-kv-cache` and before `vector-databases` (20th). The learning order (`00-concepts/README.md:32-47`) places Vector Databases #8 before Token Economics #11, so the alphabetical sequence does invert that pair. Same registry/PrevNext mechanism. One caveat: the fix's first clause (token/cost ahead of streaming/cache) would contradict the curated order, which has Streaming & KV-Cache #10 before Token Economics #11; the second clause (vector databases earlier) agrees with it. |
| P1-GENAI-03-F13 | CONFIRMED | `vector-databases` sorts last (20th) of the concept dirs, so `has_next: false`; the learning order places it #8, foundational for RAG. `vector-databases/README.md:18-46` covers embeddings, ANN indexes and retrieval. Same registry/PrevNext mechanism. |
| P1-GENAI-03-F14 | CONFIRMED | `agentic-workflow-orchestrator/` contains `PITFALLS.md`, `RUBRIC.md` and `COMPARISON.md` (plus `diagrams/` and `python/`); the page renders only the `problem`/`design`/`approach` tabs (`page.tsx:51-66`, `registry.ts:332-349`). Crawl GitHub-link counts not re-measured. |
| P1-GENAI-03-F15 | CONFIRMED | `ai-coding-copilot/` contains `PITFALLS.md`, `RUBRIC.md`, `COMPARISON.md` and `INTERVIEW-GUIDE.md` (plus `diagrams/`, `examples/`, `python/`); only the three tabs render. |
| P1-GENAI-03-F16 | CONFIRMED | `ai-search-engine/` contains `PITFALLS.md`, `RUBRIC.md` and `INTERVIEW-QA.md`; only the three tabs render. It also has a status `README.md` — see new finding N01. |
| P1-GENAI-03-F17 | CONFIRMED | Badge shows `advanced` (hardcoded at `registry.ts:304`). The outline at `token-cost-latency/README.md:21-214` is standard estimation and trade-off material. Level proposal assessed in the level table. |
| P1-GENAI-03-F18 | CONFIRMED | Badge shows `advanced` (hardcoded). The `vector-databases/README.md` lesson measures 773 words, not the 647 Phase 1 records; the count does not reproduce, but the outline at `18-79` is as described and the level question is assessed in the level table. |
| P1-GENAI-03-F19 | CONFIRMED | `agentic-workflow-orchestrator` sorts 1st of the 16 HLD dirs, so it leads the HLD list with no previous article. Same sorted-dirs mechanism (`registry.ts:334`, `loader.ts:86`; `PrevNext.tsx:22-26`). |
| P1-GENAI-03-F20 | CONFIRMED | Sorted HLD order: `agentic-workflow-orchestrator` → `ai-coding-copilot` → `ai-search-engine` → `document-qa-rag`. Same mechanism. |
| P1-GENAI-03-F21 | CONFIRMED | Same sorted order places retrieval-heavy `ai-search-engine` 3rd, after `agentic-workflow-orchestrator` and `ai-coding-copilot`. Same mechanism. |
| P1-GENAI-03-F22 | CONFIRMED | `ai-search-engine/APPROACH.md` is 35 lines with 8 `### Deep Dive:` sections, and PITFALLS/RUBRIC/INTERVIEW-QA live in separate unlinked docs (F16). One nuance: Phase 1 calls it "only a short outline of eight deep dives", but each deep dive carries a substantive stance paragraph with explicit trade-offs; the document is short, not skeletal. `words_in_main: 2231` not re-measured. |
| P1-GENAI-03-F23 | CONFIRMED | Badge shows `advanced` (hardcoded). `safety-governance/README.md:26-224` covers hallucination mitigation, toxicity/bias, filtering, PII and operating frameworks as described. Level proposal assessed in the level table. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-GENAI-03-N01 | `/genai/hld/ai-search-engine/` | 2 COMPLETE | P2 | `06-genai-systems/02-llm-hld-projects/ai-search-engine/README.md` (13 lines: project summary, version/status table for the `python/` tracks, and an index linking all six docs) is not rendered or linked on the portal page, which loads only `problem`/`design`/`approach` (`apps/portal/src/app/genai/hld/[project]/page.tsx:51-66`). Eight other HLD folders also have a status README; their pages belong to P2-GENAI-04 through P2-GENAI-07. | Render or link the project status README on the HLD project page, or fold its status table into the Design tab. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-03-F01, F02, F03, F04, F05 | 5 concept pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) and acronym casing via `registry.ts` / `utils.ts` |
| P1-GENAI-03-F06, F07, F08 | 3 HLD pages | P1 | `ContentArticlePage.tsx` plus demoted document titles in the 9 PROBLEM/DESIGN/APPROACH files |
| P1-GENAI-03-F09, F10, F12, F13, F19, F20, F21 | 5 concept + 3 HLD pages | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order); `PrevNext` inherits it |
| P1-GENAI-03-F14, F15, F16, F22 | 3 HLD pages | P1 | `apps/portal/src/app/genai/hld/[project]/page.tsx` and `registry.ts` (render/link supplemental docs) |
| P1-GENAI-03-F17, F18, F23 | 3 concept pages | P1 | `apps/portal/src/content/registry.ts` (per-unit difficulty) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/concepts/safety-eval/` | advanced | advanced | advanced (threat surfaces, taxonomies, metrics and benchmark trade-offs) | Yes |
| `/genai/concepts/safety-governance/` | advanced | intermediate | intermediate (applies controls and frameworks without senior-scale failure analysis) | Yes |
| `/genai/concepts/streaming-kv-cache/` | advanced | advanced | advanced (multi-tenant cache correctness and management at scale) | Yes |
| `/genai/concepts/token-cost-latency/` | advanced | intermediate | intermediate (standard estimation and optimization trade-offs) | Yes |
| `/genai/concepts/vector-databases/` | advanced | intermediate | intermediate (introductory embeddings/ANN/retrieval with a few design trade-offs) | Yes |
| `/genai/hld/agentic-workflow-orchestrator/` | advanced | advanced | advanced (durable execution, failure scenarios, scale estimates) | Yes |
| `/genai/hld/ai-coding-copilot/` | advanced | advanced | advanced (dual-path serving, capacity planning, compliance) | Yes |
| `/genai/hld/ai-search-engine/` | advanced | advanced | advanced (multi-stage retrieval, grounded generation, per-tenant cost) | Yes |

## Not checked

- Crawl counters (`h1` lists, `prev_next_links`, `has_previous`/`has_next`, `words_in_main`, GitHub-link counts) were not re-measured with a browser; the live fetch returns Markdown. One live page (`/genai/hld/ai-search-engine/`) was fetched and corroborates F08.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The other 12 concept pages and 13 LLD/HLD projects are covered by P2-GENAI-01, P2-GENAI-02 and P2-GENAI-04 through P2-GENAI-07.
