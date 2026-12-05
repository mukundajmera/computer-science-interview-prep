# P1-RESOURCES-01

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-RESOURCES-01-F01 | `/resources/cheatsheets/complexity-reference/`, `/resources/cheatsheets/genai-system-design-one-pager/`, `/resources/cheatsheets/hld-components-map/`, `/resources/cheatsheets/pattern-decision-tree/`, `/resources/cheatsheets/rag-architecture-cheatsheet/`, `/resources/cheatsheets/trade-offs-matrix/`, `/resources/interview-tips/ai-codebase-orientation/` | 1 | P1 | Evidence JSON `h1_count: 2` for each listed detail page; e.g. the complexity page `h1` contains both “Complexity Reference” and “📊 Complexity Reference Cheatsheet”. The detail route emits `entry.title` as an `<h1>` and renders the markdown body (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:46-50`); each source also starts with an H1 (e.g. `resources/cheatsheets/complexity-reference.md:1`). | Use one page-level H1: either omit/transform the source H1 in resource rendering or avoid rendering a second title heading. Keep a consistent, human-readable title. |
| P1-RESOURCES-01-F02 | All seven detail pages listed in F01 | 4 | P1 | Evidence JSON `level_badges_shown: []` and `level_badge_count: 0` on each detail page. Resource entries contain no difficulty field (`apps/portal/src/content/resources.ts:16-23,88-97`), unlike the rubric's required beginner/intermediate/advanced levels. | Assign and show the proposed level for each lesson (see Level proposals); leave category/index pages unlevelled. |
| P1-RESOURCES-01-F03 | `/resources/cheatsheets/` and `/resources/interview-tips/` | 5 | P2 | `apps/portal/src/content/loader.ts:89-100` sorts Markdown filenames alphabetically; `apps/portal/src/content/resources.ts:82-99` uses that order for resource entries. The rubric says ordering should follow prerequisites, then level, then interview frequency, not alphabetically (`docs/backlog/site-audit/LEVEL-RUBRIC.md`, “Ordering inside a section”). | Replace implicit alphabetical order with an explicit curated sequence. For cheatsheets, put foundational references before HLD trade-offs and GenAI/RAG material; order interview guides by prerequisites and progression (e.g. orientation before AI-assisted drills). |
| P1-RESOURCES-01-F04 | All seven detail pages listed in F01 | 6 | P1 | Evidence JSON `prev_next_links: []`, `has_previous: false`, and `has_next: false` on each detail page. The resource detail route renders the title and Markdown but no sequence navigation (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-51`). | Add previous/next links using the curated category order, while retaining the breadcrumb back to the category. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/` | — | Not applicable | Landing/index page, not a lesson. |
| `/resources/cheatsheets/` | — | Not applicable | Category index, not a lesson. |
| `/resources/cheatsheets/complexity-reference/` | — | Beginner | Defines common complexity classes and operations as a reference; it needs only programming fundamentals. |
| `/resources/cheatsheets/genai-system-design-one-pager/` | — | Advanced | Integrates token/cost estimation, RAG, routing, caching, evaluation, and safety into a senior-depth design flow. |
| `/resources/cheatsheets/hld-components-map/` | — | Intermediate | Combines standard HLD components and selection trade-offs for interview application. |
| `/resources/cheatsheets/pattern-decision-tree/` | — | Intermediate | Applies multiple GoF pattern families and compares alternatives for LLD problems. |
| `/resources/cheatsheets/rag-architecture-cheatsheet/` | — | Advanced | Assumes retrieval and vector-search concepts and compares several production-style RAG architectures and optimizations. |
| `/resources/cheatsheets/trade-offs-matrix/` | — | Intermediate | Compares multiple system-design choices and their trade-offs for standard interview problems. |
| `/resources/interview-tips/` | — | Not applicable | Category index, not a lesson. |
| `/resources/interview-tips/ai-codebase-orientation/` | — | Beginner | A concise workflow that assumes basic code-reading ability but no prerequisite site topics. |

## Not checked

- Round B's independent repeat of checks 1–7 and Round C's sample review are pending; no round B status or missed-finding comparison is claimed here.
- The live pages were not independently reopened in a second browser during this pass. Live rendering, viewport, console, link-check, and broken/blocked-link observations above are taken from the supplied 2026-12-05 evidence artifact as instructed. Its `broken_or_blocked_links` arrays are empty for all ten pages; no link failure was observed in that record.
- Source inspection found no missing lesson body: the pages' content is present in the Markdown and the evidence records no raw Markdown, unrendered Mermaid, overflow, or console errors. The `headings_with_no_body` entries are not treated as empty sections because the corresponding source headings contain child headings, lists, or tables.
