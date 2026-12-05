# P2-QUIZZES-05 Findings

- Task ID: P2-QUIZZES-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-05.md`
- Live site reachable: yes. Fetched `/quizzes/union-find/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 9c370513). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-QUIZZES-05-F01 | CONFIRMED | `quizzes/two-pointers-quiz.md:5` reads "> ⏱️ Time: 40 minutes \| ⭐⭐⭐ Difficulty" (verified) — a star rating that does not map to the Beginner/Intermediate/Advanced rubric; the route renders no level badge (`[quiz]/page.tsx:37-52`). Crawl badge counts not re-measured. |
| P1-QUIZZES-05-F02 | CONFIRMED | `loader.ts:90-99` (within P1's cited 89-99) returns `readdirSync(...).filter(...).sort()`; `quizzes.ts:19-25` (P1 cited 22-26, same block) consumes that alphabetical order directly. P1 files this as P2 severity. |
| P1-QUIZZES-05-F03 | CONFIRMED | The quiz route renders no PrevNext component (`[quiz]/page.tsx:37-52`). Crawl `prev_next_links` not re-measured. |
| P1-QUIZZES-05-F04 | CONFIRMED | Same ordering mechanism as F02: union-find follows trie alphabetically (`loader.ts:90-99`, `quizzes.ts:19-25`). P1 files this as P2 severity. |
| P1-QUIZZES-05-F05 | CONFIRMED | Same route evidence as F03 (union-find). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/quizzes/two-pointers/` | P1-QUIZZES-05-F01 | P1 | Source difficulty is a star rating, not a rubric level; no badge rendered. | `quizzes/two-pointers-quiz.md` / quiz route |
| `/quizzes/two-pointers/` | P1-QUIZZES-05-F03 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |
| `/quizzes/union-find/` | P1-QUIZZES-05-F05 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes both `/quizzes/two-pointers/` and `/quizzes/union-find/` as Intermediate. The cited content evidence exists in source (the star-rating label verified above). I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts: not re-measured (mechanisms confirmed in source; one live page fetched).
- Quiz interactivity (answer submission, scoring) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
