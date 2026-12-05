# P1-REVEAL-03

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-03-F01 | All 12 listed answer pages | 1 | P2 | Evidence: each page record has `"title_tag": "System Design Prep"` despite a topic-specific `h1`. The reveal route renders the article without page metadata (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:14-27`); only the generic default is defined in `apps/portal/src/app/layout.tsx:20-25`. | Generate per-answer metadata from the answer document title, retaining the site name as a suffix. |
| P1-REVEAL-03-F02 | All 12 listed answer pages | 4 | P1 | Evidence: every record has `"level_badges_shown": []` and `"level_badge_count": 0`; the task inventory lists `Level now` as `-` for every page. | Display a level on each answer page and align it with the proposals below; keep the same label on its matching quiz. |
| P1-REVEAL-03-F03 | All 12 listed answer pages | 6 | P1 | Evidence: every record has `"prev_next_links": []`, `"has_previous": false`, and `"has_next": false`. The reveal route renders only `MarkdownRenderer` (`apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx:24-27`), not the `PrevNext` navigation used by article pages (`apps/portal/src/components/content/ContentArticlePage.tsx:94`). | Add previous/next answer links (and a direct link to the corresponding quiz) or a navigable answer-key index, so readers need not rely on browser history. |
| P1-REVEAL-03-F04 | `/reveal/quiz-answer/message-queues-streaming/`; `/reveal/quiz-answer/salary-negotiation/` | 1 | P2 | Evidence: `headings_with_no_body` contains `"Answers"` on message queues and `"Detailed Answers"` on salary negotiation. The source headings are `quizzes/answers/message-queues-streaming-answers.md:3` and `quizzes/answers/salary-negotiation-answers.md:3`; each is immediately followed by another heading rather than body text. | Remove these redundant headings or restructure them to introduce a meaningful subsection. |
| P1-REVEAL-03-F05 | All 12 answer pages (their quiz-list order) | 5 | P1 | `listQuizEntries()` consumes `listMarkdownFiles("quizzes")` (`apps/portal/src/content/quizzes.ts:19-25`), and `listMarkdownFiles()` sorts filenames alphabetically (`apps/portal/src/content/loader.ts:89-100`). The quiz collection therefore follows title/slug order, not prerequisite or difficulty order. | Use an explicit curriculum order or grouped sections: fundamentals before dependent LLD/distributed-systems/GenAI material, with unrelated interview-skills material separated. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/quiz-answer/lld-machine-coding/` | - | Advanced | Combines LLD patterns with concurrency, cache mechanics, and low-level systems topics (quiz overview: `quizzes/lld-machine-coding-quiz.md:3`). |
| `/reveal/quiz-answer/lld-projects/` | - | Advanced | The 52-question key spans design decisions, scaling trade-offs, concurrency, and several project types (`quizzes/answers/lld-projects-answers.md:3,512-579`). |
| `/reveal/quiz-answer/llm-agents-tool-use/` | - | Intermediate | Applies several agent patterns and tool-use mechanisms, but the overview does not indicate production-scale or senior-level depth (`quizzes/llm-agents-tool-use-quiz.md:3`). |
| `/reveal/quiz-answer/llm-evaluation-safety/` | - | Advanced | Combines evaluation calibration, hallucination mitigation, prompt-injection defense, and red-team techniques (`quizzes/llm-evaluation-safety-quiz.md:3`). |
| `/reveal/quiz-answer/llm-inference-optimization/` | - | Advanced | Covers serving-scale memory and throughput techniques, including PagedAttention, batching, quantization, and FlashAttention (`quizzes/llm-inference-optimization-quiz.md:3`). |
| `/reveal/quiz-answer/message-queues-streaming/` | - | Advanced | Kafka partitioning and exactly-once streaming require distributed-systems reasoning and failure/consistency trade-offs (`quizzes/answers/message-queues-streaming-answers.md:5-16`). |
| `/reveal/quiz-answer/monotonic-stack/` | - | Intermediate | Applies a standard interview pattern to multiple problems; it assumes stack/array basics rather than senior production knowledge (`quizzes/monotonic-stack-quiz.md:3-5`). |
| `/reveal/quiz-answer/networking-fundamentals/` | - | Intermediate | Moves from network fundamentals into applied trade-offs, beyond a single introductory idea (`quizzes/networking-fundamentals-quiz.md:3-6`). |
| `/reveal/quiz-answer/os-concurrency/` | - | Intermediate | Combines operating-system and concurrency fundamentals with applied scalability concepts such as event loops (`quizzes/os-concurrency-quiz.md:3-10`). |
| `/reveal/quiz-answer/rag-vector-db/` | - | Advanced | Though short, the four questions assume RAG and vector-search knowledge and include billion-scale indexing and tenant-isolation trade-offs (`quizzes/answers/rag-vector-db-answers.md:13-35`). |
| `/reveal/quiz-answer/salary-negotiation/` | - | Intermediate | Applies negotiation strategy across offer components, stakeholders, and scenario trade-offs (`quizzes/salary-negotiation-quiz.md:3-10`). |
| `/reveal/quiz-answer/security-auth/` | - | Intermediate | Combines OAuth/OIDC, token security, browser attacks, and service authentication; it is broader than a one-concept beginner unit (`quizzes/answers/security-auth-answers.md:3-19,123-151`). |

## Not checked

- No page was unreachable in the supplied crawl: all 12 records report `http_status: 200` and `load_error: null`.
- Order was reviewed from the quiz-list registry source; the current alphabetical sort is recorded as F05.
- I did not independently open the live site in a browser during this round; live-page judgments rely on the supplied rendered Playwright evidence. The evidence reports zero raw Markdown, unrendered Mermaid, layout overflow, console errors, or broken/blocked links across the pages. Its link counts show one internal link and no GitHub or external links on each page, so there were no external destinations to verify interactively.
- The answer counts were compared with their source quizzes; all 12 answer files appear to cover the corresponding question counts. I did not independently grade every answer's technical correctness.
