# P2-QUIZZES-04 Findings

- Task ID: P2-QUIZZES-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-04.md`
- Live site reachable: yes. Fetched `/quizzes/rag-vector-db/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F01. All other evidence is from `main` source (commit 8a323969). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-QUIZZES-04-F01 | CONFIRMED | Neither quiz route exports `metadata`/`generateMetadata` (grep finds none), so pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch returned title "System Design Prep". The h1 comes from `slugToTitle` (`utils.ts:2-7`), which capitalizes each hyphen-separated word, producing "Os Concurrency" and "Rag Vector Db" (mechanism verified in source). P1 files this as P2 severity. |
| P1-QUIZZES-04-F02 | CONFIRMED | `[quiz]/page.tsx:37-52` renders h1, BestScoreBadge and QuizViewer only; no level badge component exists on the route. Source difficulty labels use free-text terms: `quizzes/os-concurrency-quiz.md` says "Difficulty: Medium-Hard" and `quizzes/trie-quiz.md` says "Difficulty: Intermediate" (both verified). Crawl badge counts not re-measured. |
| P1-QUIZZES-04-F03 | CONFIRMED | `loader.ts:90-99` returns `readdirSync(...).filter(...).sort()` (alphabetical filenames); `quizzes.ts:19-25` consumes that order directly, so the catalog is alphabetical with no prerequisite-based progression. |
| P1-QUIZZES-04-F04 | CONFIRMED | The same route renders no PrevNext component (verified at `[quiz]/page.tsx:37-52`). Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All ten pages | P1-QUIZZES-04-F02 | P1 | No level badge on any quiz page; source labels use inconsistent free-text terms. | `quizzes.ts` / `app/quizzes/[quiz]/page.tsx` |
| Quiz index | P1-QUIZZES-04-F03 | P1 | Index follows alphabetical filename order with no progression. | `loader.ts` / `quizzes.ts` |
| All ten pages | P1-QUIZZES-04-F04 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/quizzes/rag-vector-db/` as Advanced and the other nine as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Quiz interactivity (answer submission, scoring) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
