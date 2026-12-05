# P1-QUIZZES-03

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-QUIZZES-03-F01 | `/quizzes/lld-projects/` | 1 | P1 | Evidence field `raw_markdown_text_outside_code` contains literal strings such as `**Parking Lot System:** How should you handle concurrent booking...` and `**A)**`; source `quizzes/lld-projects-quiz.md:16-21` contains those Markdown markers. | Normalize this quiz's Markdown/options for the portal renderer (and confirm interactive parsing), so question text and options render as formatted content rather than literal Markdown. |
| P1-QUIZZES-03-F02 | All 10 listed quiz pages | 4 | P1 | Evidence field `level_badges_shown` is `[]` and `level_badge_count` is `0` on every listed page. The quiz route `apps/portal/src/app/quizzes/[quiz]/page.tsx:37-50` renders a title and quiz viewer but passes no level metadata/badge. Source quiz headers vary between difficulty stars/labels and no displayed rubric level; e.g. `quizzes/hld-projects-quiz.md:1-6`, `quizzes/intervals-sweepline-quiz.md:1-5`. | Display a rubric-aligned beginner/intermediate/advanced label for each quiz; reconcile any existing difficulty markers with the rubric. Proposed levels are below. |
| P1-QUIZZES-03-F03 | All 10 listed quiz pages | 5 | P1 | `apps/portal/src/content/quizzes.ts:22-25` gets quiz files from `listMarkdownFiles`; `apps/portal/src/content/loader.ts:90-99` sorts filenames alphabetically. This puts HLD quizzes before LLD quizzes in the quiz index, contrary to the rubric's prerequisite path (LLD before HLD). | Give the quiz index an intentional learner sequence (or topic/level groupings) based on prerequisites, then level and interview frequency; do not rely on filename order. |
| P1-QUIZZES-03-F04 | All 10 listed quiz pages | 6 | P1 | Evidence fields `prev_next_links: []`, `has_previous: false`, and `has_next: false` on all 10 pages; the quiz route `apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52` renders no previous/next control. Breadcrumb is `true`, so section return is available, but sibling navigation is not. | Add previous/next quiz links in the intended quiz order. Keep the existing breadcrumb for return to the quiz section. |
| P1-QUIZZES-03-F05 | `/quizzes/hld-concepts/`, `/quizzes/hld-projects/`, `/quizzes/infra-technologies/` | 7 | P1 | The quiz source contains repeated nonsensical distractor phrasing: `quizzes/hld-concepts-quiz.md:15,39,69` includes “Never clarify requirements ... during normal operations” and “Assuming that ... is the only solution”; `quizzes/hld-projects-quiz.md:15,41` and `quizzes/infra-technologies-quiz.md:15,24` show the same “only solution” construction. | Edit the distractors into plausible, grammatically clean alternatives. Remove template-like “Assuming that ... is the only solution” and “during normal operations” artifacts where they do not express a meaningful option. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/hld-concepts/` | None shown | Advanced | The 74-question quiz spans system-level trade-offs including consistency, sharding, scaling, reliability, and architecture choices; it assumes multiple distributed-systems concepts (`quizzes/hld-concepts-quiz.md:1-6,54-98`). |
| `/quizzes/hld-projects/` | None shown | Advanced | It compares architecture and failure/reliability decisions across several full system-design projects, including ride sharing, brokerage, collaborative editing, and streaming (`quizzes/hld-projects-quiz.md:1-10,12-42,86-108`). |
| `/quizzes/infra-technologies/` | None shown | Advanced | It spans storage, databases, stream processing, coordination, time-series and vector technologies, requiring cross-topic technology-selection knowledge (`quizzes/infra-technologies-quiz.md:1-10,54-60,98-109`). |
| `/quizzes/intervals-sweepline/` | None shown | Advanced | The source explicitly marks it Advanced and tests multiple interval/sweep-line patterns, including simultaneous events and calendar booking (`quizzes/intervals-sweepline-quiz.md:1-5,21-33,56-68`). |
| `/quizzes/lld-interview-framework/` | None shown | Intermediate | A structured LLD interview workflow is an applied interview skill built on basic design knowledge, rather than a single introductory concept (`quizzes/lld-interview-framework-quiz.md:1-5`). |
| `/quizzes/lld-machine-coding/` | None shown | Intermediate | Machine-coding questions test applying object-oriented design and implementation choices in standard interview scenarios (`quizzes/lld-machine-coding-quiz.md:1-5`). |
| `/quizzes/lld-projects/` | None shown | Intermediate | It applies multiple design and concurrency ideas across standard LLD project scenarios (`quizzes/lld-projects-quiz.md:1-11,15-21,25-41`). |
| `/quizzes/llm-agents-tool-use/` | None shown | Advanced | Agent tool selection, orchestration, memory and safe execution combine multiple GenAI-system concepts (`quizzes/llm-agents-tool-use-quiz.md:1-5,69-107`). |
| `/quizzes/llm-evaluation-safety/` | None shown | Advanced | Evaluation design, judge calibration, grounding, red-teaming and safety controls require several GenAI and security concepts (`quizzes/llm-evaluation-safety-quiz.md:1-5,13-35,45-82`). |
| `/quizzes/llm-inference-optimization/` | None shown | Advanced | The quiz covers serving bottlenecks and alternatives such as KV caching, batching, quantization, parallelism and attention optimization (`quizzes/llm-inference-optimization-quiz.md:1-5,5-19,45-67`). |

## Not checked

- Round B and Round C are pending and were not performed in this round.
- The live-page results above are based on the supplied rendered crawl and link-check evidence; I did not independently repeat the browser crawl.
- Interactive submit, retry/review, and answer-reveal behavior was not exercised in the supplied evidence. These flows are implemented in `apps/portal/src/components/quiz/QuizRunner.tsx` and `apps/portal/src/components/content/RevealPanel.tsx`, but source inspection is not live interaction verification.
