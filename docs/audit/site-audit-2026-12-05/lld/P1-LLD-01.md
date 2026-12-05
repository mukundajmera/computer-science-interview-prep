# P1-LLD-01 — Round A findings

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-01-F01 | `/lld/` | 1 | P2 | Evidence `title_tag`: `System Design Prep`; `h1`: `🏗️ LLD Projects`. | Give the section index a specific browser title, e.g. “LLD Projects — System Design Prep.” |
| P1-LLD-01-F02 | `/lld/` | 2 | P1 | Evidence `words_in_main`: `230`. Source `apps/portal/src/app/lld/page.tsx:17-25` shows only the project count/Java-Python description and level-grouped cards. | Add concise project summaries and a suggested learning path/prerequisite cues; the index is currently a catalog rather than a useful study guide. |
| P1-LLD-01-F03 | `/lld/` | 5 | P1 | Evidence `level_badges_shown`: beginner, intermediate, advanced; `apps/portal/src/app/lld/page.tsx:9-13,22-25` groups levels but preserves registry order; `registry.ts:216-224` adds projects from directory order. | Within levels, order by prerequisites and interview frequency, not directory/alphabetical order; show a clear progression. |
| P1-LLD-01-F04 | `/lld/ad-click-aggregator/` | 1 | P1 | Evidence `h1_count`: `8`; `h1` includes the page title and seven Markdown document headings. `ContentArticlePage.tsx:63-67` emits the title `<h1>`; `MarkdownRenderer.tsx:7-11` inserts Markdown HTML without demoting headings. | Keep the page title as the sole H1 and render embedded document headings at appropriate lower levels. |
| P1-LLD-01-F05 | `/lld/ad-click-aggregator/` | 2 | P1 | Evidence `github_link_samples`: `Strong answer -> .../STRONG-ANSWER.md`. `apps/portal/src/app/lld/[project]/page.tsx:51-68` renders seven docs but does not include `strongAnswer`. | Include the strong-answer material on-page or label the GitHub link clearly as optional supplemental material. |
| P1-LLD-01-F06 | `/lld/ad-click-aggregator/` | 5 | P1 | Evidence `prev_next_links`: only `Next article: Amazon Locker`; `has_previous`: `false`, although this is labelled advanced. `PrevNext.tsx:22-26,39,50-63` uses flat registry order for LLD neighbors. | Make the learner sequence prerequisite/level-aware; do not place an advanced event-processing problem before intermediate projects. |
| P1-LLD-01-F07 | `/lld/amazon-locker/` | 1 | P1 | Evidence `h1_count`: `8`; `MarkdownRenderer.tsx:7-11` inserts Markdown headings as-is alongside the page title. | Retain one H1 and demote imported headings. |
| P1-LLD-01-F08 | `/lld/amazon-locker/` | 2 | P1 | Evidence `github_link_samples`: `Deposit pickup lifecycle` (diagram source) and `Strong answer`; route source `apps/portal/src/app/lld/[project]/page.tsx:51-68` omits `strongAnswer`. | Render the diagram in-page where practical and include or clearly mark the strong answer as supplemental. The core problem/design/walkthrough/rubric/pitfalls/follow-ups are rendered. |
| P1-LLD-01-F09 | `/lld/amazon-locker/` | 5 | P1 | Evidence `prev_next_links`: previous Ad Click Aggregator (advanced), next Api Gateway (intermediate). `PrevNext.tsx:22-26,39` uses registry order rather than level/prerequisites. | Place this intermediate design after suitable beginner/intermediate prerequisites and before more involved designs. |
| P1-LLD-01-F10 | `/lld/api-gateway-middleware/` | 1 | P1 | Evidence `h1_count`: `8`; imported Markdown HTML is not heading-demoted (`MarkdownRenderer.tsx:7-11`). | Use a single page H1 and semantic lower-level headings for embedded docs. |
| P1-LLD-01-F11 | `/lld/api-gateway-middleware/` | 2 | P1 | Evidence `github_link_samples`: `Filter chain request flow` (diagram source) and `Strong answer`; `page.tsx:51-68` omits `strongAnswer`. | Render the diagram inline and include or label the strong answer as supplemental; the seven core lesson documents are on-page. |
| P1-LLD-01-F12 | `/lld/api-gateway-middleware/` | 5 | P1 | Evidence `prev_next_links`: previous Api Gateway, next Atm System. Registry order drives neighbors (`PrevNext.tsx:22-26,39`). Middleware is the narrower pipeline problem; the gateway design combines broader routing/resilience concerns. | Place the middleware lesson before the broader API Gateway lesson and sequence prerequisites accordingly. |
| P1-LLD-01-F13 | `/lld/api-gateway/` | 1 | P1 | Evidence `h1_count`: `8`; imported Markdown headings remain heading elements (`MarkdownRenderer.tsx:7-11`). | Use one page H1; demote document headings. |
| P1-LLD-01-F14 | `/lld/api-gateway/` | 2 | P1 | Evidence `github_link_samples`: `Strong answer`; `page.tsx:51-68` does not render `strongAnswer`. | Include the strong-answer document on-page or make its supplemental status explicit. |
| P1-LLD-01-F15 | `/lld/api-gateway/` | 4 | P1 | Evidence `level_badges_shown`: `intermediate`; `registry.ts:40-62` has no API Gateway entry in the intermediate map, so it defaults to intermediate (`getDifficulty` at line 98). Its problem/design source combines routing, retries/deadlines, circuit breaking and concurrency. | Classify as advanced: this assumes multiple resilience/concurrency concepts and goes beyond a standard intermediate LLD exercise. |
| P1-LLD-01-F16 | `/lld/api-gateway/` | 5 | P1 | Evidence `prev_next_links`: previous Amazon Locker, next Api Gateway Middleware, both shown in flat registry sequence (`PrevNext.tsx:22-26,39`). | Put prerequisite middleware/resilience concepts before the broader gateway exercise. |
| P1-LLD-01-F17 | `/lld/atm-system/` | 1 | P1 | Evidence `h1_count`: `8`; `MarkdownRenderer.tsx:7-11` retains imported heading levels. | Keep only the page title at H1 and demote embedded headings. |
| P1-LLD-01-F18 | `/lld/atm-system/` | 2 | P1 | Evidence `github_link_samples`: `Strong answer`; `page.tsx:51-68` omits `strongAnswer`. | Include or clearly identify the supplemental strong-answer document. |
| P1-LLD-01-F19 | `/lld/atm-system/` | 5 | P1 | Evidence `prev_next_links`: previous Api Gateway Middleware, next Car Rental; registry order supplies these neighbors (`PrevNext.tsx:22-26,39`). | Reorder by prerequisites and interview progression rather than flat alphabetical registry order. |
| P1-LLD-01-F20 | `/lld/car-rental/` | 1 | P1 | Evidence `h1_count`: `8`; imported Markdown document headings remain headings (`MarkdownRenderer.tsx:7-11`). | Keep a single page H1 and demote embedded headings. |
| P1-LLD-01-F21 | `/lld/car-rental/` | 2 | P1 | Evidence `github_link_samples`: `Strong answer`; route source `page.tsx:51-68` omits this document. | Include or clearly mark the strong answer as supplemental. |
| P1-LLD-01-F22 | `/lld/car-rental/` | 5 | P1 | Evidence `prev_next_links`: previous Atm System, next Chess Game (advanced); `PrevNext.tsx:22-26,39` follows registry order. | Sequence related intermediate reservation/booking designs together and place advanced topics after prerequisites. |
| P1-LLD-01-F23 | `/lld/chess-game/` | 1 | P1 | Evidence `h1_count`: `8`; imported Markdown headings remain H1s (`MarkdownRenderer.tsx:7-11`). | Keep one page H1 and demote embedded document headings. |
| P1-LLD-01-F24 | `/lld/chess-game/` | 2 | P1 | Evidence `github_link_samples`: `Strong answer`; `page.tsx:51-68` omits `strongAnswer`. | Include or clearly mark the strong answer as supplemental. |
| P1-LLD-01-F25 | `/lld/chess-game/` | 4 | P1 | Evidence `level_badges_shown`: `advanced`; `registry.ts:64-66` classifies Chess Game as advanced. Its local board/piece/move-validation design (source `02-lld-projects/chess-game/PROBLEM.md` and `DESIGN.md`) lacks the scale, failure, or concurrency depth required by the rubric for advanced. | Reclassify as intermediate; the versioned optimization material is enrichment, not a senior-scale prerequisite. |
| P1-LLD-01-F26 | `/lld/chess-game/` | 5 | P1 | Evidence `prev_next_links`: previous Car Rental, next Circuit Breaker; registry sequence is flat (`PrevNext.tsx:22-26,39`). | Place board-game fundamentals before this local game design and defer advanced systems topics until later. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/` | Mixed catalog (badge on an index is not its own level) | N/A | Index spans all three project levels. |
| `/lld/ad-click-aggregator/` | advanced | advanced | Event-time windows, watermarks, deduplication and replay make this a deep systems-oriented LLD problem. |
| `/lld/amazon-locker/` | intermediate | intermediate | Combines standard object modeling, allocation policy and reservation lifecycle without senior-scale distributed concerns. |
| `/lld/api-gateway-middleware/` | intermediate | intermediate | A focused filter-chain design with familiar patterns and trade-offs. |
| `/lld/api-gateway/` | intermediate | advanced | Combines routing with resilience, deadline/retry semantics and concurrency concerns. |
| `/lld/atm-system/` | intermediate | intermediate | Standard interview problem combining transaction flow, validation and hardware abstractions. |
| `/lld/car-rental/` | intermediate | intermediate | Standard reservation/inventory and pricing design with state and double-booking concerns. |
| `/lld/chess-game/` | advanced | intermediate | Local OOP board-game rules and move validation do not meet the rubric's advanced scale/failure/production signals. |

## Changes since 2026-12-04

- The live rendered crawl now confirms all eight URLs return HTTP 200; no raw Markdown, unrendered Mermaid, layout overflow at desktop, console errors, or failed/blocked links were observed. Prior static-crawl concerns that client-side rendering could not be judged are resolved by today's rendered evidence.
- The seven lesson pages still each report eight H1 elements, so the duplicate-heading findings remain supported. Their `title_tag` values are page-specific; old wording implying the project-page title tags themselves were wrong is dropped. `/lld/` still has the generic title tag.
- GitHub links to Strong answer (and two diagram-source links) remain, but the prior report overstated that no lesson materials are on-page: source confirms the route renders Problem, Design, Approach, Code Walkthrough, Rubric, Pitfalls and Follow-Ups. Findings now narrow the completeness concern to linked strong answers and diagram source. No claim is made that code/tests are links on these pages.
- Today's evidence explicitly records previous/next destinations, confirming the flat sequence concern. It shows the index has no prev/next links, but this is a section hub with breadcrumb/catalog navigation, not a lesson requiring sequential neighbors; no finding is raised for that.
- Today's rendered data shows empty-heading candidates on several lessons; the crawler field is included below as evidence of content/heading quality, but no separate finding is raised because the evidence does not establish whether each is a truly empty section or a heading followed by non-text content.
- Prior title-case acronym recommendations are dropped as polish not necessary to establish the task's stated checks. Earlier claims about the API Gateway requirements are retained with current-level justification; exact old line citations were not relied on.

## Not checked

- Check 3 was checked against the provided crawl's `broken_or_blocked_links` field; none were reported. The supplied evidence reports no external links on these pages, so external-host behavior was not applicable.
- Check 7 was assessed from the supplied rendered evidence and listed source only; no separate qualitative reader panel was conducted. No P2 tone finding was sufficiently evidenced.
- Source code and tests in project Java/Python trees were not individually inspected to establish whether their contents are needed beyond the on-page Code Walkthrough; no finding asserts they are missing from the portal.
- The exact body content behind crawler-reported `headings_with_no_body` was not manually inspected for every occurrence; therefore these candidates are not reported as confirmed empty sections.
