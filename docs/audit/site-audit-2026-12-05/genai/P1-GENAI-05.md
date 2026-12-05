# P1-GENAI-05 — GenAI systems pages 5 of 7

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-05.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-GENAI-05-F01 | All eight pages in this task | 1 | P1 | Evidence `h1_count: 4` for each page; for example `/genai/hld/multi-tenant-enterprise-rag/` has `h1`: `Multi Tenant Enterprise Rag`, `Multi-Tenant Enterprise RAG#`, `System Design: Multi-Tenant Enterprise RAG#`, `Approach: Multi-Tenant Enterprise RAG#`. The HLD and LLD routes pass `problem`, `design`, and `approach` sections to `ContentArticlePage` (`apps/portal/src/app/genai/hld/[project]/page.tsx` and `.../lld/[project]/page.tsx`, lines 47-58); that component adds its own `<h1>` (`apps/portal/src/components/content/ContentArticlePage.tsx`, lines 52-53) while `MarkdownRenderer` renders source headings as supplied (`apps/portal/src/components/content/MarkdownRenderer.tsx`, lines 5-12). | Keep the portal title as the sole H1; demote source-document top headings to H2 (or omit duplicate title headings when composing tabs), preserving subordinate heading levels. |
| P1-GENAI-05-F02 | `/genai/hld/semantic-retrieval-platform/` | 7 | P2 | Evidence `words_in_main: 15468` and `headings_with_no_body` includes `8. Additional Deep Dives in System Architecture#` and `8. Advanced Architecture and Deep Dives#`. Source duplicates the deep-dive sections: `06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/DESIGN.md:215-259` and `:260-465` repeat sections 8.1-8.7, and `APPROACH.md:90-125` and `:125-157` repeat advanced-scenario material. | Remove/merge repeated sections, fix numbering, and separate optional advanced follow-ups so the main interview lesson is navigable without losing the additional depth. |
| P1-GENAI-05-F03 | `/genai/hld/voice-assistant/` | 2 | P1 | Evidence `github_link_samples` includes `COMPARISON.md`, `PITFALLS.md`, `RUBRIC.md`, and `STRONG-ANSWER.md` links to GitHub; the on-page renderer loads only `problem`, `design`, and `approach` (`apps/portal/src/app/genai/hld/[project]/page.tsx:47-58`). Source links to these materials from `PROBLEM.md:38,106-108` and `APPROACH.md:51,56`. | Include these core interview-prep materials in the portal page as additional sections/tabs, or provide equivalent complete in-page summaries; avoid requiring GitHub navigation for comparison, pitfalls, rubric, and model answer content. |
| P1-GENAI-05-F04 | GenAI HLD and LLD page sequences | 5 | P1 | Evidence HLD prev/next order is Multi Tenant Enterprise RAG → Recommendation Feature Store → Semantic Retrieval Platform → Text To Sql Assistant → Voice Assistant (`prev_next_links` for the listed HLD pages). LLD order is AI Safety Guardrails → Chunker Metadata Indexer → Context Window Manager (`prev_next_links`). The registry unconditionally assigns `advanced` to all GenAI LLD/HLD entries (`apps/portal/src/content/registry.ts:300-340`) and discovers projects from directory lists (`:285-340`). | Reorder by prerequisites rather than alphabetical/discovery order: place chunking/indexing and semantic retrieval foundations before systems that build on retrieval (including multi-tenant RAG); mark independent projects as branches, then put more specialized text-to-SQL/voice material later. For LLD, put chunking/indexing before context-window management; keep safety guardrails as an explicitly independent or later advanced topic. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/genai/hld/multi-tenant-enterprise-rag/` | advanced | advanced | Combines tenant isolation/ACL retrieval, ingestion and retrieval pipelines, capacity assumptions, failure recovery, safety, evaluation, and cost/latency concerns; this fits senior-level production design. |
| `/genai/hld/recommendation-feature-store/` | advanced | intermediate | The page teaches a focused feature-store/recommendation design with feature freshness and training-serving skew, but the rendered lesson is comparatively compact and does not demonstrate the breadth of scale, failure modes, and alternative production designs expected for advanced. |
| `/genai/hld/semantic-retrieval-platform/` | advanced | advanced | It covers large-scale vector sizing, ACL correctness, hybrid retrieval, migrations, freshness, sharding, and numerous production failure/operations topics; depth supports advanced despite the duplication/length issue. |
| `/genai/hld/text-to-sql-assistant/` | advanced | intermediate | It covers a standard interview design across schema retrieval, SQL safety, evaluation, and cost, but the rendered lesson is short and does not reach the breadth of senior-scale production alternatives required for advanced. |
| `/genai/hld/voice-assistant/` | advanced | advanced | Streaming latency budgets, edge placement, interruption state, transport/model alternatives, cost and safety produce multiple production constraints and trade-offs. |
| `/genai/lld/ai-safety-guardrails/` | advanced | intermediate | The page focuses on a component pipeline and injected interfaces, including heuristic limitations and safety trade-offs; it is a useful applied LLD exercise but does not establish the broader scale/failure/alternative depth of an advanced unit. |
| `/genai/lld/chunker-metadata-indexer/` | advanced | intermediate | It combines chunking strategies, metadata, indexing and design-pattern/complexity trade-offs, fitting an applied interview exercise; the scope remains a single component rather than senior-scale system design. |
| `/genai/lld/context-window-manager/` | advanced | intermediate | It addresses token estimation, prioritized eviction, reordering and compaction hooks in one component with explicit trade-offs, but does not show the breadth of production scale and alternatives signaled by the advanced rubric. |

## Not checked

- No independent Round B was performed; all eight live-page observations above come from the supplied 2026-12-05 Playwright crawl. Round B remains pending.
- The supplied evidence records no broken or blocked links for these eight pages. I did not separately re-open each outbound link in a browser, so no independent claim of link validity is made.
- Check 6 was assessed from the supplied `breadcrumb` and `prev_next_links` fields, not from a separate manual browser session. All pages record a breadcrumb; the HLD and LLD first/last-page edge cases were treated as normal sequence boundaries.
