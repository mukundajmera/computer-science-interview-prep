# P2-REVEAL-03 Findings

- Task ID: P2-REVEAL-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-03.md`
- Live site reachable: yes. Fetched `/reveal/quiz-answer/security-auth/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F01. All other evidence is from `main` source (commit ba3952b7). Crawl counters such as `prev_next_links` and badge counts were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-03-F01 | CONFIRMED | The reveal route exports no `metadata`/`generateMetadata` (grep finds none; the route body at `[quiz]/page.tsx:24-27` returns only an article with MarkdownRenderer), so pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch of security-auth returned title "System Design Prep". P1 files this as P2 severity. |
| P1-REVEAL-03-F02 | CONFIRMED | The same route renders no level badge and carries no difficulty field. Crawl badge counts not re-measured, but the no-badge mechanism is confirmed in source. |
| P1-REVEAL-03-F03 | CONFIRMED | The same route renders no PrevNext component (grep finds none in the file). Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-03-F04 | CONFIRMED | `quizzes/answers/message-queues-streaming-answers.md:3` is `## Answers` followed directly by `## Question 1` at line 5 (no body text, verified); `quizzes/answers/salary-negotiation-answers.md:3` is `## Detailed Answers` followed directly by `### Question 1` at line 5 (verified). P1 files this as P2 severity. |
| P1-REVEAL-03-F05 | CONFIRMED | `quizzes.ts:19-25` consumes `listMarkdownFiles("quizzes")` and `loader.ts:90-99` sorts filenames alphabetically, so the answer pages' underlying quiz order is alphabetical with no progression. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All twelve pages | P1-REVEAL-03-F02 | P1 | No level badge on any answer page. | `app/reveal/quiz-answer/[quiz]/page.tsx` |
| All twelve pages | P1-REVEAL-03-F03 | P1 | No previous/next navigation. | Same route |
| Twelve answer pages' quiz order | P1-REVEAL-03-F05 | P1 | Underlying quiz order is alphabetical. | `quizzes.ts` / `loader.ts` |

## Level comparison

The pages show no level badges. P1 proposes `/reveal/quiz-answer/lld-machine-coding/`, `/reveal/quiz-answer/lld-projects/`, `/reveal/quiz-answer/llm-evaluation-safety/`, `/reveal/quiz-answer/llm-inference-optimization/`, `/reveal/quiz-answer/message-queues-streaming/` and `/reveal/quiz-answer/rag-vector-db/` as Advanced, and the other six (llm-agents-tool-use, monotonic-stack, networking-fundamentals, os-concurrency, salary-negotiation, security-auth) as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Answer-content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
