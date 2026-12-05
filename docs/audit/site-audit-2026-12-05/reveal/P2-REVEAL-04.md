# P2-REVEAL-04 Findings

- Task ID: P2-REVEAL-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-04.md`
- Live site reachable: yes. Fetched `/reveal/solution/coding/trie-pack/` and `/reveal/solution/behavioral/behavioral-big-three/` on 2026-12-06; both load with the browser title "System Design Prep", corroborating F01 on the solution route. All other evidence is from `main` source (commit ba3952b7). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-04-F01 | CONFIRMED | Neither reveal route exports `metadata`/`generateMetadata` (grep finds none in `reveal/quiz-answer/[quiz]/page.tsx` or `reveal/solution/[type]/[slug]/page.tsx`), so pages fall back to the layout title (`app/layout.tsx:20-24`); both live fetches returned title "System Design Prep". P1 files this as P2 severity and notes each page keeps a single clean h1. |
| P1-REVEAL-04-F02 | CONFIRMED | Both reveal components render Markdown only: `reveal/quiz-answer/[quiz]/page.tsx:24-27` returns `<article>` + MarkdownRenderer, and `reveal/solution/[type]/[slug]/page.tsx:33-36` does the same (both verified); neither renders a DifficultyBadge, unlike ContentArticlePage (`ContentArticlePage.tsx:67`). Crawl badge counts not re-measured. |
| P1-REVEAL-04-F03 | CONFIRMED | Neither reveal route renders a PrevNext component (grep finds none in either file). Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All twelve pages | P1-REVEAL-04-F02 | P1 | No level badge on any reveal page. | Both reveal routes |
| All twelve pages | P1-REVEAL-04-F03 | P1 | No previous/next navigation. | Both reveal routes |

## Level comparison

The pages show no level badges. P1 proposes the five quiz-answer pages (sharding-partitioning, sliding-window, trie, two-pointers, union-find) as Intermediate, the three behavioral solution pages as Beginner, and the four coding solution packs as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; two live pages fetched).
- Breadcrumb link behavior on reveal pages (P1's note about known route prefixes): not exercised.
- Answer/solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
