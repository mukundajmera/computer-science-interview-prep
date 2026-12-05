# P2-REVEAL-01 Findings

- Task ID: P2-REVEAL-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-01.md`
- Live site reachable: yes. Fetched `/reveal/quiz-answer/bfs-dfs/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F03. All other evidence is from `main` source (commit ba3952b7). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-01-F01 | CONFIRMED | `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27` returns only an `<article>` wrapping MarkdownRenderer (verified) — no level badge or difficulty field anywhere on the route. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-REVEAL-01-F02 | CONFIRMED | The same route renders no PrevNext component (grep finds no `PrevNext` in the file). Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-01-F03 | CONFIRMED | The route exports no `metadata`/`generateMetadata` (grep finds none), so pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch of bfs-dfs returned title "System Design Prep". P1 files this as P2 severity and notes the single h1 is otherwise clean. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All twelve pages | P1-REVEAL-01-F01 | P1 | No level badge on any quiz-answer page. | `app/reveal/quiz-answer/[quiz]/page.tsx` |
| All twelve pages | P1-REVEAL-01-F02 | P1 | No previous/next navigation. | Same route |

## Level comparison

The pages show no level badges. P1 proposes `/reveal/quiz-answer/ai-coding-interview/`, `/reveal/quiz-answer/api-gateway-rate-limiting/`, `/reveal/quiz-answer/applied-ml-system-design/` and `/reveal/quiz-answer/database-internals/` as Advanced, and the other eight as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Answer-content rendering on the live site (P1's note says no raw markdown, no overflow, no console errors): not re-measured.
- Reviewer-follow-up from prior rounds: none.
