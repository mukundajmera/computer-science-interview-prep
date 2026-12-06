# P2-QUIZZES-03 Findings

- Task ID: P2-QUIZZES-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-03.md`
- Live site reachable: yes. Fetched `/quizzes/lld-projects/` HTML directly on 2026-12-06 for F01. All other evidence is from `main` source (commit 64e8147c). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-QUIZZES-03-F01 | CONFIRMED | Source `quizzes/lld-projects-quiz.md:16-21` contains the question text P1 quotes (`**Parking Lot System:** How should you handle concurrent booking...` followed by `**A)**` options, verified). The live page HTML carries 104 occurrences (52 questions x 2 copies of the embedded quiz data) of the literal `**A)**` marker (verified by cache-busted fetch, grep -o count 104 across 53 lines; source `quizzes/lld-projects-quiz.md` has 52 `### Question` headings and 52 `**A)**` lines). This is embedded page data, not rendered text; the rendered-text evidence for this finding is P1's raw_markdown_text_outside_code field, not re-measured here. |
| P1-QUIZZES-03-F02 | CONFIRMED | `apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52` renders h1, BestScoreBadge and QuizViewer only; no level badge component exists on the route, and `quizzes.ts:19-25` builds entries without a level field. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-QUIZZES-03-F03 | CONFIRMED | `loader.ts:90-99` returns `readdirSync(...).filter(...).sort()` (alphabetical filenames); `quizzes.ts:22-25` consumes that sorted list directly, so the index orders HLD quizzes before LLD quizzes alphabetically with no progression. |
| P1-QUIZZES-03-F04 | CONFIRMED | The same route renders no PrevNext component (verified at `[quiz]/page.tsx:37-52`). Crawl `prev_next_links` not re-measured. |
| P1-QUIZZES-03-F05 | CONFIRMED | All cited lines verified: `quizzes/hld-concepts-quiz.md:15` ("A) Never clarify requirements and constraints during normal operations"), `:39` and `:69` ("Assuming that ... is the only solution"); `quizzes/hld-projects-quiz.md:15` and `:41` ("Assuming that ... is the only solution"); `quizzes/infra-technologies-quiz.md:15` and `:24` (same construction). The template-like distractor phrasing exists as quoted. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/quizzes/lld-projects/` | P1-QUIZZES-03-F01 | P1 | Raw markdown emphasis markers leak into rendered quiz text. | Quiz parser (`QuizViewer` / quiz loading) |
| All ten pages | P1-QUIZZES-03-F02 | P1 | No level badge on any quiz page. | `quizzes.ts` / `app/quizzes/[quiz]/page.tsx` |
| Quiz index | P1-QUIZZES-03-F03 | P1 | Index follows alphabetical filename order with no progression. | `loader.ts` / `quizzes.ts` |
| All ten pages | P1-QUIZZES-03-F04 | P1 | No previous/next quiz navigation. | `app/quizzes/[quiz]/page.tsx` |
| Three quiz pages | P1-QUIZZES-03-F05 | P1 | Nonsensical template-like distractor phrasing ("Assuming that ... is the only solution"). | The three quiz source files |

## Level comparison

The pages show no level badges. P1 proposes `/quizzes/hld-concepts/`, `/quizzes/hld-projects/`, `/quizzes/infra-technologies/`, `/quizzes/intervals-sweepline/`, `/quizzes/llm-agents-tool-use/`, `/quizzes/llm-evaluation-safety/` and `/quizzes/llm-inference-optimization/` as Advanced, and `/quizzes/lld-interview-framework/`, `/quizzes/lld-machine-coding/` and `/quizzes/lld-projects/` as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page's HTML inspected).
- Quiz interactivity (answer submission, scoring) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
