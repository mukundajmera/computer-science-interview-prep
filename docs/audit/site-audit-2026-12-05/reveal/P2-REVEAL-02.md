# P2-REVEAL-02 Findings

- Task ID: P2-REVEAL-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-02.md`
- Live site reachable: yes (corroborated on the sibling route during P2-REVEAL-01: `/reveal/quiz-answer/bfs-dfs/` loads with the generic browser title). Evidence for this task is from `main` source (commit ba3952b7). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-02-F01 | CONFIRMED | `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27` returns only an `<article>` wrapping MarkdownRenderer (verified) — no level badge or difficulty field anywhere on the route. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-REVEAL-02-F02 | CONFIRMED | The same route renders no PrevNext component (grep finds no `PrevNext` in the file). Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-02-F03 | CONFIRMED | `quizzes/answers/intervals-sweepline-answers.md:10` contains `...yielding an optimal O(N) solution. ." is incorrect because the pre-sorted nature...` and line 17 contains `...takes O(N). " is incorrect because it misses the initial sorting requirement...` (both verified verbatim): the option-letter text before the quote was lost, leaving dangling-quote fragments. The file has been unchanged since the initial public release (git log: single commit d9979131), so this is present content, not a stale crawl. P1 files this as P2 severity. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All twelve pages | P1-REVEAL-02-F01 | P1 | No level badge on any quiz-answer page. | `app/reveal/quiz-answer/[quiz]/page.tsx` |
| All twelve pages | P1-REVEAL-02-F02 | P1 | No previous/next navigation. | Same route |

## Level comparison

The pages show no level badges. P1 proposes `/reveal/quiz-answer/distributed-storage-consensus/`, `/reveal/quiz-answer/distributed-systems-core/`, `/reveal/quiz-answer/genai-system-design/`, `/reveal/quiz-answer/hld-concepts/`, `/reveal/quiz-answer/hld-projects/` and `/reveal/quiz-answer/infra-technologies/` as Advanced, and the other six (dynamic-programming, graph-algorithms, greedy, heap-priority-queue, intervals-sweepline, lld-interview-framework) as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; the route's live reachability was corroborated on a sibling page in P2-REVEAL-01).
- Answer-content rendering on the live site beyond F03's source verification: not re-measured.
- Reviewer-follow-up from prior rounds: none.
