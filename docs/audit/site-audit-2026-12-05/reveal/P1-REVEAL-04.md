# P1-REVEAL-04

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-04-F01 | All 12 pages in task | 1 | P2 | Evidence field `title_tag` is `System Design Prep` on every record, while each record's `h1` has its page-specific title and `h1_count` is `1`. Both reveal route components return only `<article>`/`<MarkdownRenderer>` (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27`; `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:33-36`); root layout supplies the site-wide title (`apps/portal/src/app/layout.tsx:20-32`). | Add page-specific metadata for reveal routes so browser tabs/search results identify the answer or solution, retaining the existing single clear H1. |
| P1-REVEAL-04-F02 | All 12 pages in task | 4 | P1 | Evidence field `level_badges_shown` is `[]` and `level_badge_count` is `0` on every page. Both reveal page components render Markdown only (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27`; `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:33-36`); unlike `ContentArticlePage`, reveal routes do not render `DifficultyBadge` (`apps/portal/src/components/content/ContentArticlePage.tsx:7,45-61`). | Show a level label on reveal pages, with the proposals below; assign explicit quiz-answer levels instead of leaving their level undefined. |
| P1-REVEAL-04-F03 | All 12 pages in task | 6 | P1 | Every page record has `prev_next_links: []`, `has_previous: false`, and `has_next: false`. Although `breadcrumb` is `true`, the breadcrumb component links only to known route prefixes (`apps/portal/src/components/layout/Breadcrumb.tsx:15-24,35-42`); these nested reveal routes have no reveal section/list page. The reveal routes return a bare Markdown article and do not include neighbor navigation (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27`; `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:33-36`). | Add a link back to the relevant quiz/solution list and previous/next reveal links in the section's pedagogical order. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/quiz-answer/sharding-partitioning/` | - | Intermediate | Applies database partitioning and sharding distinctions with interview-style explanations; assumes distributed database vocabulary but does not develop senior-scale failure analysis. |
| `/reveal/quiz-answer/sliding-window/` | - | Intermediate | Covers a standard interview pattern, invariants, complexity, and edge cases across multiple questions. |
| `/reveal/quiz-answer/trie/` | - | Intermediate | Applies the trie structure to several standard interview use cases and compares alternatives. |
| `/reveal/quiz-answer/two-pointers/` | - | Intermediate | Combines pointer movement, invariants, complexity, and problem applications expected in standard interviews. |
| `/reveal/quiz-answer/union-find/` | - | Intermediate | Applies DSU operations to multiple graph/connectivity interview problems and discusses invariants. |
| `/reveal/solution/behavioral/behavioral-big-three/` | - | Beginner | Defines common behavioral prompts and supplies answer structures and scaffolds without site-topic prerequisites. |
| `/reveal/solution/behavioral/behavioral-leadership-deep-dive/` | - | Beginner | Explains story structure and role-specific framing for leadership answers; it assumes no technical prerequisite. |
| `/reveal/solution/behavioral/behavioral-special-rounds/` | - | Beginner | Introduces round types and practical response approaches without prerequisite site topics. |
| `/reveal/solution/coding/backtracking-pack/` | - | Intermediate | A multi-template pack for standard interview problems; it assumes basic recursion and compares approaches. |
| `/reveal/solution/coding/bfs-dfs-pack/` | - | Intermediate | Combines traversal and cycle-detection templates with worked interview applications. |
| `/reveal/solution/coding/binary-search-pack/` | - | Intermediate | Extends basic search into bounds, rotated arrays, and search-on-answer templates for standard interviews. |
| `/reveal/solution/coding/dynamic-programming-pack/` | - | Intermediate | Teaches several standard DP formulations and trade-offs; the material is interview-level rather than senior-scale production design. |

## Not checked

- Round B independent verification and Round C spot-check are pending; this is Round A only.
- I did not independently repeat the browser crawl. Live rendering, responsive overflow, console, and link-check observations above are taken from the supplied 2026-12-05 evidence file as instructed.
- No separate browser session was used to open individual links. The supplied evidence records no broken or blocked links for these pages; the pages have no external links except the four GitHub flashcard links shown in `github_link_samples`, which the evidence reports as unbroken.
