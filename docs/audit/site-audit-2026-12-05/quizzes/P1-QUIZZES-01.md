# P1-QUIZZES-01 — Quizzes pages 1 of 5

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-QUIZZES-01-F01 | `/quizzes/` and all nine quiz detail pages in this task | 1 | P2 | Evidence records each page's `title_tag: "System Design Prep"`, while the page H1 is specific (e.g. `/quizzes/bit-manipulation/`: `h1: ["📋 Bit Manipulation Quiz"]`). The quiz routes render their page content in `apps/portal/src/app/quizzes/page.tsx:6-24` and `apps/portal/src/app/quizzes/[quiz]/page.tsx:18-53`, without page-specific metadata. | Set page-specific document titles (section title and quiz title) so browser tabs/history identify the page; retain the site name as a suffix. |
| P1-QUIZZES-01-F02 | `/quizzes/` | 5 | P2 | `apps/portal/src/content/quizzes.ts:19-25` takes quiz entries from `listMarkdownFiles("quizzes")`; `apps/portal/src/content/loader.ts:90-99` sorts filenames alphabetically. The index has 42 internal links per the evidence, but no grouping or stated progression. | Organize or group the quiz index by prerequisites and difficulty, and label it as a learning sequence (or explicitly say it is alphabetical if that is intended). |
| P1-QUIZZES-01-F03 | `/quizzes/bit-manipulation/` | 4 | P1 | Source `quizzes/bit-manipulation-quiz.md:3-5` labels this “Advanced” and describes 20 coding-pattern questions on two's complement, bitmasks, Kernighan, and XOR. The questions begin with direct recognition/recall (e.g. lines 7-19); the source does not indicate senior-level scale, failure, production detail, or design alternatives required by the rubric's Advanced signal. The portal shows no level badge (`level_badges_shown: []`). | Reclassify as Intermediate, or expand the quiz to test advanced applications and justify the advanced label. |
| P1-QUIZZES-01-F04 | `/quizzes/ai-coding-interview/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F05 | `/quizzes/ai-coding-interviews/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F06 | `/quizzes/api-gateway-rate-limiting/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F07 | `/quizzes/applied-ml-system-design/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F08 | `/quizzes/backtracking/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F09 | `/quizzes/behavioral-interviews/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F10 | `/quizzes/bfs-dfs/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F11 | `/quizzes/binary-search/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |
| P1-QUIZZES-01-F12 | `/quizzes/bit-manipulation/` | 6 | P1 | Evidence: `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. The route renders the quiz without a neighboring-page component (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Add previous/next quiz links in the intended learning order; the breadcrumb already provides the section return path. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/` | N/A (index) | N/A | This is a quiz directory, not a lesson. Organize its entries as a progression rather than assigning one level to the index. |
| `/quizzes/ai-coding-interview/` | Expert (4-star source label; no portal badge) | Advanced | It synthesizes planning, data, model behavior, safety, verification, and operational recovery in a realistic AI coding workflow, matching the expert synthesis signal. |
| `/quizzes/ai-coding-interviews/` | Medium-Hard (source label; no portal badge) | Intermediate | Interview-format strategy and execution combine several practices and assume AI-coding interview context, fitting applied interview preparation. |
| `/quizzes/api-gateway-rate-limiting/` | Medium (source label; no portal badge) | Intermediate | Rate limiting plus gateway resilience concepts require applying multiple standard system-design ideas. |
| `/quizzes/applied-ml-system-design/` | Medium-Hard (source label; no portal badge) | Advanced | It combines ML objectives, evaluation, drift, and adversarial adaptation across system-design topics; the breadth and senior-level framing exceed a single-concept quiz. |
| `/quizzes/backtracking/` | Intermediate (source label; no portal badge) | Intermediate | It tests recognition, invariants, pruning, and constraint-solving applications of a standard algorithmic pattern. |
| `/quizzes/behavioral-interviews/` | 3-star source label (no portal badge) | Intermediate | Calibration, story choice, and interview execution require applying multiple interview practices rather than basic recall. |
| `/quizzes/bfs-dfs/` | Intermediate (source label; no portal badge) | Intermediate | It combines traversal selection, graph modeling, visited-state discipline, and common interview applications. |
| `/quizzes/binary-search/` | 3-star source label (no portal badge) | Intermediate | Boundary invariants and monotonic answer-space search are standard interview applications that assume binary-search basics. |
| `/quizzes/bit-manipulation/` | Advanced (source label; no portal badge) | Intermediate | The listed bitwise patterns are standard interview applications, while the quiz does not demonstrate the rubric's advanced scale, failure, or production depth. |

## Not checked

- I used the supplied rendered-crawl evidence as the live-page observation and inspected the corresponding route, component, and quiz sources. I did not independently open the live pages or click through quiz submission, answer reveal, or mobile interactions.
- The supplied crawl reports no raw Markdown, unrendered Mermaid, empty headings, viewport overflow, console errors, or broken/blocked links for these pages. No blocked external links were reported; 403/429 handling was therefore not applicable.
- Round B and Round C verification remain pending.
