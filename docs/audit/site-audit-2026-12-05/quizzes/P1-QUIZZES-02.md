# P1-QUIZZES-02

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-QUIZZES-02-F01 | All ten pages in the task | 4 | P1 | Evidence JSON: each page record has `level_badges_shown: []` and `level_badge_count: 0`; task page table gives `Level now` as `-`. | Assign and display a Beginner/Intermediate/Advanced level for each quiz, following the proposals below. |
| P1-QUIZZES-02-F02 | All ten pages in the task | 6 | P1 | Evidence JSON: each record has `breadcrumb: true` but `prev_next_links: []`, `has_previous: false`, and `has_next: false`. `apps/portal/src/app/quizzes/[quiz]/page.tsx` renders the quiz without `PrevNext`; `apps/portal/src/components/content/PrevNext.tsx:101-104` returns no navigation when no registry neighbor is found. | Add previous/next quiz navigation in a deliberate quiz sequence while retaining the breadcrumb back to Quizzes. |
| P1-QUIZZES-02-F03 | All ten pages in the task (quiz list order) | 5 | P1 | `apps/portal/src/content/loader.ts:89-99` sorts markdown filenames; `apps/portal/src/content/quizzes.ts:22-25` uses that sorted list directly. The task's listed quiz sequence is alphabetical rather than prerequisite/level-based. | Define a curated quiz order (or group by topic/level) and use it consistently for the list and previous/next navigation. |
| P1-QUIZZES-02-F04 | `/quizzes/design-patterns/` | 1 | P1 | Evidence JSON: `raw_markdown_text_outside_code` contains 10 Java snippets beginning with literal ```` ```java ````. The source has valid fenced examples, e.g. `quizzes/design-patterns-quiz.md:171-183`. | Fix the rendering path so fenced Java examples render as code blocks rather than exposing Markdown fence markers. |
| P1-QUIZZES-02-F05 | `/quizzes/graph-algorithms/` | 4 | P1 | `quizzes/graph-algorithms-quiz.md:3-5` labels this quiz “Advanced” and covers standard graph interview algorithms; the rubric's Advanced signals require senior depth such as scale, failure modes, consistency/concurrency issues, or production detail. | Reclassify as Intermediate, or add senior-level depth and examples that meet the rubric's Advanced signals. |
| P1-QUIZZES-02-F06 | All ten pages in the task | 1 | P2 | Evidence JSON: every page has `title_tag: "System Design Prep"` despite page-specific `h1` values. | Set a page-specific document title that includes the quiz name; retain the clear single H1. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/caching-strategies/` | - | Intermediate | Tests applied caching choices and correctness trade-offs (TTL, stampedes, eviction); see `quizzes/caching-strategies-quiz.md:10-29, 31-45`. |
| `/quizzes/database-internals/` | - | Advanced | Moves from fundamentals into applied mechanisms and architecture trade-offs across sections; see `quizzes/database-internals-quiz.md:3-6, 10, 237, 314`. |
| `/quizzes/design-patterns/` | - | Intermediate | Requires recognizing and applying a broad set of patterns, including code recognition, but is standard interview pattern knowledge; see `quizzes/design-patterns-quiz.md:3-11, 165-168`. |
| `/quizzes/distributed-storage-consensus/` | - | Advanced | Requires consensus and distributed-storage reasoning about logs, elections, and architecture trade-offs; source calls it Expert (`quizzes/distributed-storage-consensus-quiz.md:3-6, 21-35`). |
| `/quizzes/distributed-systems-core/` | - | Advanced | Covers Raft/Paxos edge cases, invariants, and trade-offs, which assumes multiple distributed-systems prerequisites; see `quizzes/distributed-systems-core-quiz.md:3-10, 12-34`. |
| `/quizzes/dynamic-programming/` | - | Intermediate | Applies state, recurrence, base cases, table order, and space compression to standard interview problems; see `quizzes/dynamic-programming-quiz.md:3-7`. |
| `/quizzes/genai-system-design/` | - | Advanced | Spans RAG, safety/evaluation, routing, token economics, agents, LLD, and HLD scenarios; see `quizzes/genai-system-design-quiz.md:3-16`. |
| `/quizzes/graph-algorithms/` | - | Intermediate | Broad standard coding-interview algorithms, without the senior scale/production depth required for Advanced; see `quizzes/graph-algorithms-quiz.md:3-5, 7-33`. |
| `/quizzes/greedy/` | - | Intermediate | Combines recognition with proof drills, counterexamples, and standard interview applications; see `quizzes/greedy-quiz.md:3-7`. |
| `/quizzes/heap-priority-queue/` | - | Intermediate | Applies heap invariants to top-k, two-heap medians, k-way merge, and scheduling interview problems; see `quizzes/heap-priority-queue-quiz.md:3-7`. |

## Not checked

- The supplied evidence is treated as the live-page observation; I did not independently rerun the browser crawl or external link checker.
- The evidence reports `broken_or_blocked_links: []` for all ten pages and two internal links per page. It does not include each link's text/target, so I could not independently verify targets one by one.
- The answer-reveal interaction was not exercised in this round. Source inspection found answer files for all ten quizzes and `QuizViewer` wires the reveal panel to an answer route (`apps/portal/src/content/quizzes.ts:26-40`; `apps/portal/src/components/interview/QuizViewer.tsx:41-51`), but that is not runtime verification of the reveal flow.
