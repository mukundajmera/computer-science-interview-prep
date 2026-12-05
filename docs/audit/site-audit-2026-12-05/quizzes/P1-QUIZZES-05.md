# P1-QUIZZES-05

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-05.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-QUIZZES-05-F01 | `/quizzes/two-pointers/` | 4 | P1 | Evidence JSON: `level_badges_shown: []`, `level_badge_count: 0`; `quizzes/two-pointers-quiz.md:5` only says `⭐⭐⭐ Difficulty`, which does not map to the Beginner/Intermediate/Advanced rubric. | Label this standard interview-pattern quiz explicitly as Intermediate using the rubric's level names. |
| P1-QUIZZES-05-F02 | `/quizzes/two-pointers/` | 5 | P2 | `apps/portal/src/content/loader.ts:89-99` sorts Markdown files alphabetically; `apps/portal/src/content/quizzes.ts:22-26` uses that order for the quiz listing. | Give coding-pattern quizzes a deliberate prerequisite/interview-frequency order; put Two Pointers before related follow-ons such as Sliding Window and Binary Search. |
| P1-QUIZZES-05-F03 | `/quizzes/two-pointers/` | 6 | P1 | Evidence JSON: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. | Add previous/next quiz navigation while retaining the working breadcrumb back to Quizzes. |
| P1-QUIZZES-05-F04 | `/quizzes/union-find/` | 5 | P2 | `apps/portal/src/content/loader.ts:89-99` sorts Markdown files alphabetically; `apps/portal/src/content/quizzes.ts:22-26` uses that order for the quiz listing. Union-Find follows the Trie quiz alphabetically, not by graph/DSU prerequisites. | Use a deliberate coding-topic sequence; place graph traversal before Union-Find and make the ordering reflect prerequisites rather than filenames. |
| P1-QUIZZES-05-F05 | `/quizzes/union-find/` | 6 | P1 | Evidence JSON: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. | Add previous/next quiz navigation while retaining the working breadcrumb back to Quizzes. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/two-pointers/` | Unlabeled (three-star difficulty only) | Intermediate | Applies pointer invariants and elimination reasoning to standard interview problems, with some harder adaptations; this is beyond a one-idea beginner introduction. |
| `/quizzes/union-find/` | Intermediate (quiz text) | Intermediate | Assumes graph/connectivity basics and combines DSU invariants with standard interview problems and identity-merging applications. |

## Not checked

- The supplied live crawl was used as the rendered-page observation; no second independent browser session was run. The evidence reports both pages loaded with HTTP 200, one H1, no raw Markdown/diagram text, no empty headings, no overflow at either viewport, no console errors, and no broken/blocked links.
- The evidence records no external or GitHub links on these pages, so there were no external links to probe. The answer-key disclosure is a client-side fetch rather than a normal anchor; its click-to-reveal interaction was not separately exercised during this round.
- Interactive answer selection, scoring, and persistence were not manually tested. Source review confirmed the pages have answer keys and that quiz content is rendered through the interactive/Markdown viewer (`apps/portal/src/app/quizzes/[quiz]/page.tsx:31-51`, `apps/portal/src/components/interview/QuizViewer.tsx:16-53`); no completeness finding was raised based on the available crawl and source.
