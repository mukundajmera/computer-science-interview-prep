# P1-REVEAL-01

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-01-F01 | All 12 pages listed in the task | 4 | P1 | The evidence records `"level_badge_count": 0` for every page; the task table has `Level now: -`. `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27` returns the rendered article only, with no level metadata or badge. | Add an evidence-based beginner/intermediate/advanced label to each answer page (or a consistent level display derived from its corresponding quiz metadata). |
| P1-REVEAL-01-F02 | All 12 pages listed in the task | 6 | P1 | Each page record has `"breadcrumb": true`, `"has_previous": false`, and `"has_next": false` (also `"prev_next_links": []`). The reveal route renders only an article (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27`). | Keep the section breadcrumb and add links to the previous and next answer pages in a deliberate sequence, omitting only the unavailable end link. |
| P1-REVEAL-01-F03 | All 12 pages listed in the task | 1 | P2 | Every page has a clear single H1 (`"h1_count": 1`), but its `"title_tag"` is the generic `System Design Prep`; `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx` has no page-specific metadata. | Set a descriptive document title from the answer key/quiz title while retaining the existing H1. |

The evidence shows no raw Markdown or unrendered Mermaid, no desktop/mobile overflow, no console errors, no reported broken/blocked links, and one H1 per page. The reported headings with no body on some pages are section headings followed by populated question subheadings in the source, not confirmed empty answer sections. Content is served from the matching `quizzes/answers/*-answers.md` file via `apps/portal/src/content/static-reveal.ts:14-20` and `apps/portal/src/content/reveal-markdown.ts:18-25`; the observed pages showed no truncation or outbound GitHub dependency. Tone is professional and interview-focused in the reviewed answer sources.

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/quiz-answer/ai-coding-interview/` | - | Advanced | Synthesizes AI-assisted planning, verification, risk, and recovery across a senior-style workflow. |
| `/reveal/quiz-answer/ai-coding-interviews/` | - | Intermediate | Applies interview-format strategy, verification, and communication to a standard interview setting. |
| `/reveal/quiz-answer/api-gateway-rate-limiting/` | - | Advanced | Combines rate-limit algorithms with distributed atomicity, gateway behavior, and resilience trade-offs. |
| `/reveal/quiz-answer/applied-ml-system-design/` | - | Advanced | The answer key explicitly frames the material as senior-level ML system design and covers operational trade-offs. |
| `/reveal/quiz-answer/backtracking/` | - | Intermediate | Applies recursion/state basics to decision trees, pruning, duplicate handling, and constraint-search problems. |
| `/reveal/quiz-answer/behavioral-interviews/` | - | Intermediate | Requires applying structured behavioral-answer frameworks and adapting them to interview scenarios. |
| `/reveal/quiz-answer/bfs-dfs/` | - | Intermediate | Combines traversal choice and graph/grid invariants with cycle, dependency, and interview applications. |
| `/reveal/quiz-answer/binary-search/` | - | Intermediate | Goes beyond basic search into interval invariants, boundary mechanics, and monotonic answer-space patterns. |
| `/reveal/quiz-answer/bit-manipulation/` | - | Intermediate | Applies bitwise operations and common interview patterns; the corresponding quiz labels itself advanced, but the answer page does not demonstrate senior-scale or production depth. |
| `/reveal/quiz-answer/caching-strategies/` | - | Intermediate | Combines cache policies and common implementation choices with practical trade-offs. |
| `/reveal/quiz-answer/database-internals/` | - | Advanced | Spans storage engines, WAL, MVCC, and transaction anomalies, requiring multiple database/concurrency concepts. |
| `/reveal/quiz-answer/design-patterns/` | - | Intermediate | Surveys and applies multiple GoF patterns across categories, beyond a one-concept beginner introduction. |

## Not checked

- Check 5 (ordering): The supplied live-page records do not include each answer page's position in a learner-facing ordered list. The route renders only the individual answer markdown and has no previous/next links, so a before/after sequence cannot be established from this evidence. Round B should inspect the relevant live index/order independently.
- Check 3 was assessed from the supplied link-check evidence (`link_counts`, `broken_or_blocked_links`) rather than independently opening every destination. The crawl reports one internal link and no broken/blocked links per page; no external or GitHub links were reported.
- No external links were present in these page records, so external-host bot blocking did not arise for this task.
