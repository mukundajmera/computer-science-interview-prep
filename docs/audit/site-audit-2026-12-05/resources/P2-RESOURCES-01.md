# P2-RESOURCES-01 Findings

- Task ID: P2-RESOURCES-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-01.md`
- Live site reachable: yes. Fetched `/resources/cheatsheets/trade-offs-matrix/` on 2026-12-06; the page loads with the browser title "System Design Prep" (see N01). All other evidence is from `main` source (commit 9c370513). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-01-F01 | CONFIRMED | Each of the seven source markdown files has exactly 1 `# ` heading (fence-aware counts: complexity-reference, genai-system-design-one-pager, hld-components-map, pattern-decision-tree, rag-architecture-cheatsheet, trade-offs-matrix, ai-codebase-orientation), and the detail route renders the entry title as a page h1 alongside the markdown (`slugToTitle` title from `resources.ts:88-97`), giving 2 h1 per page. `MarkdownRenderer.tsx:7-11` does not demote headings. Crawl counts not re-measured. |
| P1-RESOURCES-01-F02 | CONFIRMED | `resources.ts:16-23` defines `ResourceEntry` with no difficulty field (verified: id, title, href, categorySlug, category, markdownFile only), and entries at 88-97 carry none; the rubric expects beginner/intermediate/advanced. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-RESOURCES-01-F03 | CONFIRMED | `loader.ts:90-99` returns `readdirSync(...).filter(...).sort()` (alphabetical filenames); `resources.ts:82-99` maps that sorted list directly into entries, so both category listings are alphabetical. P1 files this as P2 severity. |
| P1-RESOURCES-01-F04 | CONFIRMED | The resource detail route renders no PrevNext component (grep for `PrevNext` in `app/resources/[category]/[resource]/page.tsx` finds nothing). Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-RESOURCES-01-N01 | All seven detail pages (and the section/category pages) | P2 | No resource route exports page metadata: grep for `metadata`/`generateMetadata` finds nothing in `app/resources/page.tsx`, `[category]/page.tsx` or `[category]/[resource]/page.tsx`, so every resources page falls back to the layout title "System Design Prep" (`app/layout.tsx:20-24`). The live fetch of `/resources/cheatsheets/trade-offs-matrix/` returned title "System Design Prep". | Live URL above; `app/layout.tsx:20-24` |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven detail pages | P1-RESOURCES-01-F01 | P1 | 2 h1 per page (entry title + document heading). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` / resource route |
| Seven detail pages | P1-RESOURCES-01-F02 | P1 | No level badge; ResourceEntry has no difficulty field. | `resources.ts` / resource route |
| Seven detail pages | P1-RESOURCES-01-F04 | P1 | No previous/next navigation. | `app/resources/[category]/[resource]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/resources/`, `/resources/cheatsheets/` and `/resources/interview-tips/` as Not applicable (indexes), `/resources/cheatsheets/complexity-reference/` and `/resources/interview-tips/ai-codebase-orientation/` as Beginner, `/resources/cheatsheets/hld-components-map/`, `/resources/cheatsheets/pattern-decision-tree/` and `/resources/cheatsheets/trade-offs-matrix/` as Intermediate, and `/resources/cheatsheets/genai-system-design-one-pager/` and `/resources/cheatsheets/rag-architecture-cheatsheet/` as Advanced. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
