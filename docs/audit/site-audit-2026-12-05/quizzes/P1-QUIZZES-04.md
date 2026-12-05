# P1-QUIZZES-04 — Quizzes pages 4 of 5

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-QUIZZES-04-F01 | All ten listed quiz pages; notably `/quizzes/os-concurrency/` and `/quizzes/rag-vector-db/` | 1 | P2 | Evidence JSON: each record has `title_tag: "System Design Prep"`; the OS and RAG `h1` values are `"📋 Os Concurrency Quiz"` and `"📋 Rag Vector Db Quiz"` respectively (each has `h1_count: 1`). Root metadata supplies only `SITE_TITLE` at `apps/portal/src/app/layout.tsx:20-23`; `slugToTitle` title-cases words without acronym/alias handling (`apps/portal/src/lib/utils.ts:1-6`) and the route uses it for H1 at `apps/portal/src/app/quizzes/[quiz]/page.tsx:39-41`. | Add route-specific document titles and curated display names for acronyms/aliases (e.g. “OS & Concurrency Quiz”, “RAG and Vector DB Quiz”), while keeping one clear visible H1. |
| P1-QUIZZES-04-F02 | All ten listed quiz pages | 4 | P1 | Evidence JSON: every listed record has `level_badges_shown: []` and `level_badge_count: 0`; the task table records `Level now: -`. Quiz source difficulty labels, where present, use terms such as `Medium`, `Medium-Hard`, or `Advanced`, not the rubric's Beginner/Intermediate/Advanced scale (e.g. `quizzes/message-queues-streaming-quiz.md:3-6`, `quizzes/monotonic-stack-quiz.md:3`). | Add a visible rubric-aligned level label on each quiz page; use the proposed levels below. |
| P1-QUIZZES-04-F03 | All ten listed quiz pages | 5 | P1 | `apps/portal/src/content/loader.ts:90-99` sorts quiz Markdown filenames alphabetically; `apps/portal/src/content/quizzes.ts:19-25` uses that order for the quiz catalog. The rubric says ordering should follow prerequisites and level, never alphabetically. | Replace alphabetical ordering with prerequisite/level groupings. Suggested grouping: fundamentals (Networking, OS & Concurrency, Security & Auth); coding patterns (Sliding Window before Monotonic Stack, then Trie); system design (Message Queues before Sharding); advanced GenAI (RAG/Vector DB); career prep (Salary Negotiation, as a separate track). Make unrelated tracks skippable rather than implying prerequisites. |
| P1-QUIZZES-04-F04 | All ten listed quiz pages | 6 | P1 | Evidence JSON: every record has `breadcrumb: true` but `prev_next_links: []`, `has_previous: false`, and `has_next: false`. The quiz route renders the title and viewer without section-neighbor navigation (`apps/portal/src/app/quizzes/[quiz]/page.tsx:37-52`). | Preserve the working breadcrumb and provide previous/next quiz links based on an explicit learner-oriented sequence (or clearly labeled track), including appropriate first/last behavior. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/message-queues-streaming/` | - | Intermediate | Applies Kafka and RabbitMQ concepts to delivery semantics, ordering, consumer behavior, and operational trade-offs; standard system-design interview depth. |
| `/quizzes/monotonic-stack/` | - | Intermediate | Covers several standard coding problems, invariants, and complexity, but not senior-scale production design. The source's `Advanced` label is higher than the content supports. |
| `/quizzes/networking-fundamentals/` | - | Intermediate | Combines foundational networking with applied protocol and performance trade-offs; assumes networking vocabulary. |
| `/quizzes/os-concurrency/` | - | Intermediate | Tests OS and concurrency mechanisms together, including synchronization and event-loop trade-offs; assumes core systems basics. |
| `/quizzes/rag-vector-db/` | - | Advanced | Its four questions focus on billion-vector scale, memory/latency trade-offs, hybrid retrieval, and tenant isolation—senior production concerns, despite the short quiz. |
| `/quizzes/salary-negotiation/` | - | Intermediate | Applies compensation strategy, stakeholder routing, and offer-stage trade-offs to a standard interview/career-prep scenario. |
| `/quizzes/security-auth/` | - | Intermediate | Combines OAuth/OIDC, token validation, cryptography, and web defenses at standard applied interview depth. |
| `/quizzes/sharding-partitioning/` | - | Intermediate | Covers shard-key and partitioning choices, hashing, hot shards, and rebalancing; standard distributed-systems interview material. |
| `/quizzes/sliding-window/` | - | Intermediate | Tests reusable algorithm invariants, edge cases, complexity arguments, and a few system-design applications. |
| `/quizzes/trie/` | - | Intermediate | Combines trie invariants, coding patterns, complexity, and autocomplete trade-offs; useful applied interview depth without extensive production design. |

## Not checked

- Round B and Round C verification are pending; this report records Round A only.
- I did not independently operate a live browser or submit/reveal answers interactively. The supplied 2026-12-05 rendered Playwright crawl is treated as the live-page observation. Its records show all ten pages returned HTTP 200, no raw Markdown, no unrendered Mermaid, no empty headings, no overflow or console errors, and no broken/blocked links. The evidence reports two internal links and no external or GitHub links per page.
