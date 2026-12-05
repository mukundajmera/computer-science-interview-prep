# P2-GENAI-06 Findings

- Task ID: P2-GENAI-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-06.md`
- Live site reachable: not fetched for this task. All evidence below is from `main` source (commit 7dd58263). Crawl counters such as `h1_count`, `prev_next_links`, `title_tag` and the 390px overflow measurements were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 9 CONFIRMED, 0 NOT SUPPORTED, 3 CANNOT TELL. 12 findings in all. The CANNOT TELL rows are the three 390px overflow counts (F10, F11, F12), which need a rendered DOM at mobile width; see those rows.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-06-F01 | CONFIRMED | `conversation-memory-store` docs open with `# Conversation Memory Store`, `# Design for ...`, `# Design Approach for ...`; the route renders all three (`app/genai/lld/[project]/page.tsx:51-68`) under the wrapper `<h1>` (`ContentArticlePage.tsx:66`), so 4 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-GENAI-06-F02 | CONFIRMED | `embedding-service` docs: `# Embedding Service`, `# Design for Embedding Service`, `# Design Approach for Embedding Service`; same route and wrapper. |
| P1-GENAI-06-F03 | CONFIRMED | `evaluation-harness` docs: `# LLM Evaluation Harness`, `# Design for ...`, `# Design Approach for ...`; same mechanism. |
| P1-GENAI-06-F04 | CONFIRMED | `llm-request-orchestrator` docs use `# LLM Request Orchestrator` etc. while the registry title comes from `slugToTitle` (`registry.ts:318-321`, `utils.ts:2-7`), producing `Llm Request Orchestrator`; same 4-`<h1>` mechanism. |
| P1-GENAI-06-F05 | CONFIRMED | `multi-agent-orchestrator` docs: `# Multi-Agent Orchestrator` in all three of PROBLEM/DESIGN/APPROACH; same mechanism. |
| P1-GENAI-06-F06 | CONFIRMED | `prompt-builder` docs: `# Prompt Builder`, `# Design for Prompt Builder`, `# Design Approach for Prompt Builder`; same mechanism. |
| P1-GENAI-06-F07 | CONFIRMED | `retriever-ranker` docs: `# Retriever–Ranker Pipeline`, `# Design for ...`, `# Design Approach for ...`; same mechanism. |
| P1-GENAI-06-F08 | CONFIRMED | `safety-filter-policy-engine` docs: `# Safety Filter & Policy Engine`, `# Design for ...`, `# Design Approach for ...`; same mechanism. |
| P1-GENAI-06-F09 | CONFIRMED | LLD discovery is sorted directory names (`registry.ts:314-321`, `loader.ts:86`) and `PrevNext.tsx:22-27` inherits registry order. The 8 pages sort 4th through 11th of 17 LLD dirs: `conversation-memory-store` → `embedding-service` → `evaluation-harness` → `llm-request-orchestrator` → `multi-agent-orchestrator` → `prompt-builder` → `retriever-ranker` → `safety-filter-policy-engine`. The proposed prerequisite order (Prompt Builder first, Multi-Agent Orchestrator last) is a curriculum judgement; no curated LLD learning order exists in `01-llm-lld-projects/` to compare against. |
| P1-GENAI-06-F10 | CANNOT TELL | The `overflow_390px` counts (`wide: 6`) come from the Phase 1 Playwright crawl and need a rendered 390px DOM to reproduce; this pass has no browser. In source, Mermaid containers do use `overflow-x-auto` (`MermaidBlock.tsx:62`), so rendered diagrams scroll locally; whether the 6 wide descendants are a visible defect is unverified. |
| P1-GENAI-06-F11 | CANNOT TELL | Same as F10 for `prompt-builder` (`wide: 1`); `MermaidBlock.tsx:62` local scrolling confirmed in source, but the wide element is not identified or re-measured. |
| P1-GENAI-06-F12 | CANNOT TELL | Same as F10 for `safety-filter-policy-engine` (`wide: 2`). |

## New findings

None beyond the Phase 1 list for these 8 pages.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-06-F01, F02, F03, F04, F05, F06, F07, F08 | all 8 LLD pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) plus demoted document titles in the source docs; acronym casing via `registry.ts` / `utils.ts` for F04 |
| P1-GENAI-06-F09 | GenAI LLD sequence | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit prerequisite order) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/lld/conversation-memory-store/` | advanced | intermediate | intermediate (memory strategies; scale/concurrency deferred to extensions) | Yes |
| `/genai/lld/embedding-service/` | advanced | intermediate | intermediate (single component; sharding/parallelism are extensions) | Yes |
| `/genai/lld/evaluation-harness/` | advanced | intermediate | intermediate (concurrent evaluation explicitly out of scope) | Yes |
| `/genai/lld/llm-request-orchestrator/` | advanced | intermediate | intermediate (retries/idempotency/circuit breaking; concurrency sizing left open) | Yes |
| `/genai/lld/multi-agent-orchestrator/` | advanced | intermediate | intermediate (bounded simulated orchestrator; advanced extensions unimplemented) | Yes |
| `/genai/lld/prompt-builder/` | advanced | intermediate | intermediate (templates/budgeting/truncation; tokenization a production extension) | Yes |
| `/genai/lld/retriever-ranker/` | advanced | intermediate | intermediate (retrieval/ranking comparison; persistence/concurrency out of scope) | Yes |
| `/genai/lld/safety-filter-policy-engine/` | advanced | intermediate | intermediate (filter composition/policy; thread safety out of scope for v1) | Yes |

## Not checked

- Crawl counters (`h1_count`, `title_tag`, `prev_next_links`) were not re-measured; no live page was fetched for this task. Duplicate `<h1>`s and ordering are confirmed through source instead.
- The three 390px overflow measurements (F10, F11, F12) could not be reproduced without a rendered mobile-width DOM; they remain CANNOT TELL, not cleared.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The other GenAI pages are covered by P2-GENAI-01 through P2-GENAI-05 and P2-GENAI-07.
