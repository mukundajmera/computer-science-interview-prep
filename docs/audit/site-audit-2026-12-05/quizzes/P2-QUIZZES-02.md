# P2-QUIZZES-02 Findings

- Task ID: P2-QUIZZES-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-02.md`
- Live site reachable: yes. Fetched `/quizzes/design-patterns/` on 2026-12-06 (browser title "System Design Prep", corroborating F06) and inspected its HTML directly for F04. All other evidence is from `main` source (commit 8222b66f). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 6 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 6 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-QUIZZES-02-F01 | CONFIRMED | `apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52` renders h1, BestScoreBadge and QuizViewer only; no difficulty/level badge component exists on the route, and `quizzes.ts:19-25` builds entries without a level field. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-QUIZZES-02-F02 | CONFIRMED | The same route renders no PrevNext component (verified at `[quiz]/page.tsx:37-52`). Crawl `prev_next_links` not re-measured. |
| P1-QUIZZES-02-F03 | CONFIRMED | `loader.ts:90-99` returns `readdirSync(...).filter(...).sort()` (alphabetical filenames); `quizzes.ts:22-25` (within P1's cited range) consumes that sorted list directly, so the quiz index is alphabetical with no progression. |
| P1-QUIZZES-02-F04 | CONFIRMED | The source `quizzes/design-patterns-quiz.md` has valid paired fences (12 ```java openings including lines 171/193/222/247, each closed, verified). The live page's embedded quiz data carries question text beginning with a literal ` ```java\n ` sequence: fetching the page HTML shows 30 occurrences of ```java inside question `text` fields (e.g. the Section 2 question text starts with the fence marker), so the quiz parser leaks raw fence markers into question text. |
| P1-QUIZZES-02-F05 | CONFIRMED | `quizzes/graph-algorithms-quiz.md:3-5` reads "**Difficulty:** Advanced \| **Time:** 45 minutes" and describes 20 coding-pattern questions on Dijkstra, Bellman-Ford, topological sort, Tarjan SCC and Kruskal (verified). Whether standard graph algorithms meet the rubric's Advanced signals is P1's judgment. |
| P1-QUIZZES-02-F06 | CONFIRMED | Neither quiz route exports `metadata`/`generateMetadata` (grep finds none in `quizzes/page.tsx` or `[quiz]/page.tsx`), so pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch of `/quizzes/design-patterns/` returned title "System Design Prep". P1 files this as P2 severity. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All ten pages | P1-QUIZZES-02-F01 | P1 | No level badge on any quiz page. | `quizzes.ts` / `app/quizzes/[quiz]/page.tsx` |
| All ten pages | P1-QUIZZES-02-F02 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |
| Quiz index | P1-QUIZZES-02-F03 | P1 | Index follows alphabetical filename order with no progression. | `loader.ts` / `quizzes.ts` |
| `/quizzes/design-patterns/` | P1-QUIZZES-02-F04 | P1 | Raw ```java fence markers leak into rendered question text. | Quiz parser (`QuizViewer` / quiz loading) |
| `/quizzes/graph-algorithms/` | P1-QUIZZES-02-F05 | P1 | Source labels the quiz Advanced; content is standard algorithm practice (P1's rubric judgment). | `quizzes/graph-algorithms-quiz.md` |

## Level comparison

The pages show no level badges. P1 proposes `/quizzes/database-internals/`, `/quizzes/distributed-storage-consensus/`, `/quizzes/distributed-systems-core/` and `/quizzes/genai-system-design/` as Advanced, and the other six as Intermediate, including reclassifying graph-algorithms from its source's Advanced label to Intermediate (F05). The cited content evidence exists in source (verified above). The per-page proposals rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched and its HTML inspected).
- Quiz interactivity (answer submission, scoring) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
