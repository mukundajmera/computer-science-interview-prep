# P2-QUIZZES-01 Findings

- Task ID: P2-QUIZZES-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-01.md`
- Live site reachable: yes. Fetched `/quizzes/binary-search/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F01 on a quiz detail page. All other evidence is from `main` source (commit 6cc7c858). Crawl counters such as `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-QUIZZES-01-F01 | CONFIRMED | Neither `apps/portal/src/app/quizzes/page.tsx` nor `apps/portal/src/app/quizzes/[quiz]/page.tsx` exports `metadata`/`generateMetadata` (grep finds none), so all quiz pages fall back to the layout title (`app/layout.tsx:20-24`). The live fetch of `/quizzes/binary-search/` returned title "System Design Prep" while the route renders a specific h1 ("📋 {slug} Quiz", `[quiz]/page.tsx:37-40`), matching P1's evidence. |
| P1-QUIZZES-01-F02 | CONFIRMED | `quizzes.ts:19-25` builds entries from `listMarkdownFiles("quizzes")` filtered to `-quiz.md`; `loader.ts:90-99` returns `readdirSync(...).filter(...).sort()`, i.e. alphabetical filenames with no grouping or progression. |
| P1-QUIZZES-01-F03 | CONFIRMED | `quizzes/bit-manipulation-quiz.md:3-5` reads "**Difficulty:** Advanced \| **Time:** 45 minutes" and describes 20 coding-pattern questions on two's complement, bitmasks, Kernighan and XOR (verified); the opening questions are direct recognition/recall (Question 1 at lines 7-19 asks what `n & (n - 1)` does, verified). The quiz page renders no level badge (`[quiz]/page.tsx:37-52` renders h1, BestScoreBadge and QuizViewer only). The rubric-fit assessment is P1's judgment. |
| P1-QUIZZES-01-F04 | CONFIRMED | `[quiz]/page.tsx:37-52` renders no PrevNext component (verified: h1, BestScoreBadge, QuizViewer only). Crawl `prev_next_links` not re-measured. |
| P1-QUIZZES-01-F05 | CONFIRMED | Same route evidence as F04 (ai-coding-interviews). |
| P1-QUIZZES-01-F06 | CONFIRMED | Same route evidence (api-gateway-rate-limiting). |
| P1-QUIZZES-01-F07 | CONFIRMED | Same route evidence (applied-ml-system-design). |
| P1-QUIZZES-01-F08 | CONFIRMED | Same route evidence (backtracking). |
| P1-QUIZZES-01-F09 | CONFIRMED | Same route evidence (behavioral-interviews). |
| P1-QUIZZES-01-F10 | CONFIRMED | Same route evidence (bfs-dfs). |
| P1-QUIZZES-01-F11 | CONFIRMED | Same route evidence (binary-search). |
| P1-QUIZZES-01-F12 | CONFIRMED | Same route evidence (bit-manipulation). |

## New findings

None. (Observed but not counted as defects: `/quizzes/ai-coding-interview/` and `/quizzes/ai-coding-interviews/` are two distinct quiz files with near-identical slugs; both are real entries from `quizzes/`, so this is a naming observation rather than a duplicate-content finding.)

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/quizzes/bit-manipulation/` | P1-QUIZZES-01-F03 | P1 | Source labels the quiz Advanced; its questions are recognition/recall without the rubric's advanced signals (P1's judgment). | `quizzes/bit-manipulation-quiz.md` |
| Nine quiz pages | P1-QUIZZES-01-F04..F12 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/quizzes/` as N/A (index), `/quizzes/ai-coding-interview/` and `/quizzes/applied-ml-system-design/` as Advanced, and the other seven detail pages as Intermediate, including reclassifying bit-manipulation from its source's Advanced label to Intermediate (F03). The cited content evidence exists in source (verified above). The per-page proposals rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `prev_next_links` and badge evidence per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Quiz interactivity (answer submission, scoring) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
