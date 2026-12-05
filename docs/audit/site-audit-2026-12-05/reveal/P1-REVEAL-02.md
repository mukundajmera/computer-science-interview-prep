# P1-REVEAL-02

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-02-F01 | All 12 task pages under `/reveal/quiz-answer/` | 4 | P1 | The supplied evidence records `"level_badges_shown": []` and `"level_badge_count": 0` for each page; the task table also lists `Level now` as `-`. | Assign and display an appropriate level on each answer page; proposals are below. |
| P1-REVEAL-02-F02 | All 12 task pages under `/reveal/quiz-answer/` | 6 | P1 | For every page record, evidence has `"breadcrumb": true`, `"prev_next_links": []`, `"has_previous": false`, and `"has_next": false`. `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27` renders only the Markdown article; it does not provide section-neighbor navigation. | Add a quiz-answer section link/order and previous/next controls, so readers can move through the answers without browser history. |
| P1-REVEAL-02-F03 | `/reveal/quiz-answer/intervals-sweepline/` | 7 | P2 | `quizzes/answers/intervals-sweepline-answers.md:10,17` contains broken-looking explanation fragments (for example, `." is incorrect...` and `" is incorrect...`); lines 6-24 also repeat stray punctuation such as ` .` and include malformed quoted distractors. | Proofread and repair the explanation/distractor text, especially rows 6 and 13, before presenting it as an interview answer key. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/quiz-answer/distributed-storage-consensus/` | - | Advanced | Assumes distributed systems knowledge and combines consensus, snapshots, transactions, storage-engine trade-offs, delivery, and failure handling. |
| `/reveal/quiz-answer/distributed-systems-core/` | - | Advanced | Combines consensus, transaction patterns, clocks, sharding, and distributed rate limiting, including consistency and failure trade-offs. |
| `/reveal/quiz-answer/dynamic-programming/` | - | Intermediate | Covers standard interview DP state/transition patterns and compares alternatives; it assumes core algorithm fundamentals. |
| `/reveal/quiz-answer/genai-system-design/` | - | Advanced | Covers a multi-stage RAG design plus retrieval security, evaluation, safety, and operational concerns. |
| `/reveal/quiz-answer/graph-algorithms/` | - | Intermediate | Tests standard graph algorithms and their preconditions/trade-offs, requiring foundational graph knowledge. |
| `/reveal/quiz-answer/greedy/` | - | Intermediate | Requires applying greedy-choice reasoning and correctness proofs to standard interview problems. |
| `/reveal/quiz-answer/heap-priority-queue/` | - | Intermediate | Covers standard heap invariants and interview applications, with some applied scheduling/streaming questions. |
| `/reveal/quiz-answer/hld-concepts/` | - | Advanced | Spans many HLD concepts and production trade-offs; the answer key is a broad cross-topic reference (9,813 rendered main words). |
| `/reveal/quiz-answer/hld-projects/` | - | Advanced | Assumes system-design concepts and compares full-system decisions across multiple project scenarios (6,141 rendered main words). |
| `/reveal/quiz-answer/infra-technologies/` | - | Advanced | Crosses database, streaming, coordination, vector search, and probabilistic systems, with operational trade-offs. |
| `/reveal/quiz-answer/intervals-sweepline/` | - | Intermediate | Applies sorting, sweep-line, heaps, and ordered structures to standard interview problems. |
| `/reveal/quiz-answer/lld-interview-framework/` | - | Intermediate | Applies a named LLD interview process and design trade-offs; it assumes basic object-oriented design but not senior-scale production depth. |

## Not checked

- Check 5 (ordering) could not be judged from the supplied page records: these reveal pages expose no previous/next sequence, and the task inventory is not evidence of the site's learner-facing order. The dependency-based suggestions above are level rationale, not a claim that the live order was checked.
- I treated the supplied rendered crawl as the live-page observation, as requested; I did not independently repeat the browser crawl or external-link requests. The evidence reports no blocked or broken links for these pages, so no 403/429 link was treated as dead.
