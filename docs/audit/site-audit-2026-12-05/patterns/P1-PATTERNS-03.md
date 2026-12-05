# P1-PATTERNS-03 — Design patterns pages 3 of 4

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-PATTERNS-03-F01 | `/patterns/creational/factory-method/`, `/patterns/creational/prototype/`, `/patterns/creational/singleton/`, `/patterns/structural/adapter/`, `/patterns/structural/bridge/`, `/patterns/structural/composite/`, `/patterns/structural/decorator/` | 1 | P2 | Evidence JSON `h1_count: 2` and two entries in `h1` on each listed article. Each source also starts with an H1 (e.g. `01-design-patterns/structural/adapter/THEORY.md:1`); the wrapper adds its own H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:63-68`. | Avoid rendering the source H1 as a second page H1 (or render it as a lower-level heading); keep the wrapper title as the sole H1. |
| P1-PATTERNS-03-F02 | `/patterns/structural/` | 1 | P1 | Evidence JSON `title_tag: "System Design Prep"` while `h1` is `Structural Patterns`. The category route has no page metadata (`apps/portal/src/app/patterns/[category]/page.tsx:20-34`); root metadata supplies the generic title (`apps/portal/src/app/layout.tsx:20-24`). | Add category-specific metadata so the browser/document title identifies Structural Patterns. |
| P1-PATTERNS-03-F03 | `/patterns/structural/composite/` | 4 | P1 | Evidence JSON `level_badges_shown: ["intermediate"]`. The registry assigns every pattern intermediate by default (`apps/portal/src/content/registry.ts:195-203`). But the lesson covers Visitor, recursive traversal, concurrency, and relational tree-storage alternatives (`01-design-patterns/structural/composite/THEORY.md:144-163,176-200`), beyond the rubric's intermediate prerequisite/depth signals (`docs/backlog/site-audit/LEVEL-RUBRIC.md:4-12`). | Mark Composite advanced (or reduce the lesson's senior/staff material if intermediate is intended). |
| P1-PATTERNS-03-F04 | `/patterns/creational/factory-method/`, `/patterns/creational/prototype/`, `/patterns/creational/singleton/`, `/patterns/structural/adapter/`, `/patterns/structural/bridge/`, `/patterns/structural/composite/`, `/patterns/structural/decorator/` | 5 | P2 | `apps/portal/src/content/registry.ts:189-204` iterates sorted category/pattern directories, and `apps/portal/src/components/content/PrevNext.tsx:22-26` explicitly uses that registry order. The observed sequence is alphabetical within each category (Factory Method → Prototype → Singleton; Adapter → Bridge → Composite → Decorator), rather than a stated prerequisite/level/interview-frequency progression. | Use an intentional learning sequence, with ordering rationale reflected in the category index and previous/next navigation; e.g. place foundational/simple patterns before patterns with more prerequisites. |
| P1-PATTERNS-03-F05 | `/patterns/structural/composite/` | 7 | P1 | `01-design-patterns/structural/composite/THEORY.md:77-96` presents unsupported fixed nanosecond timing claims, says branching “ruins CPU branch prediction,” and claims client cyclomatic complexity is `O(1)` because traversal is one call. | Remove the invented benchmark figures and qualify complexity accurately: traversal still visits the tree; distinguish client-call simplicity from work performed and avoid unmeasured CPU-performance assertions. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/patterns/creational/factory-method/` | intermediate | intermediate | Compares related creation approaches and applies the pattern to standard interview scenarios. |
| `/patterns/creational/prototype/` | intermediate | intermediate | Covers shallow/deep-copy trade-offs and implementation choices in Java and Python. |
| `/patterns/creational/singleton/` | intermediate | intermediate | Implementation variants and concurrency concerns make it more than a definition/example. |
| `/patterns/structural/` | intermediate (badges on listed patterns) | N/A (index, not a lesson) | This is a category catalog rather than a learning unit; assess the linked pattern lessons individually. |
| `/patterns/structural/adapter/` | intermediate | intermediate | Interview comparisons and class-vs-object adapter trade-offs supplement the basic example. |
| `/patterns/structural/bridge/` | intermediate | intermediate | Explains two varying hierarchies, comparisons, and when the added indirection is overkill; no substantial production-scale treatment. |
| `/patterns/structural/composite/` | intermediate | advanced | Visitor integration, deep-tree failure modes, concurrency, and alternative database representations assume several related topics. |
| `/patterns/structural/decorator/` | intermediate | intermediate | Gives standard implementation/use cases and compares inheritance, Strategy, and trade-offs. |

## Not checked

- Round B has not been run; it is pending Phase 2 Instinct AI. No Round B confirmations or new findings are asserted here.
- I used the supplied rendered crawl as the live-page observation rather than opening a separate browser session. Its records report HTTP 200, no layout overflow, no console errors, no raw Markdown/unrendered Mermaid, and no broken or blocked links for all eight pages. Source files and portal rendering/navigation code were reviewed to assess causes, completeness, levels, order, and tone.
