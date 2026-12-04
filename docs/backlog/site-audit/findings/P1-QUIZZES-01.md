# P1-QUIZZES-01

Round A: Copilot CLI

Round B: AGY CLI (Gemini 4 Hydrogen medium)

Date: 2026-12-04

Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-QUIZZES-01-F01 | `/quizzes/` | 5. ORDER | P1 | The live list starts in alphabetical sequence: Ai Coding Interview, Ai Coding Interviews, Api Gateway, Applied ML, Backtracking, Behavioral, Bfs, Binary Search, Bit Manipulation (evidence pack, `/quizzes/` excerpt). This is alphabetical rather than a prerequisite-first path. | Replace the alphabetical card order with a beginner-to-advanced learning path: coding fundamentals and traversal patterns before distributed-system and AI-system quizzes. |
| P1-QUIZZES-01-F02 | `/quizzes/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/`: breadcrumb is true and previous/next nav is false. | Add previous/next page links for neighboring quizzes where the list supports navigation. |
| P1-QUIZZES-01-F03 | `/quizzes/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/`: level badge shown is none. The page is a mixed-level section index, so it cannot carry one rubric level. | Label and organize cards by rubric level, or explicitly mark the index as a mixed-level section. |
| P1-QUIZZES-01-F04 | `/quizzes/ai-coding-interview/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/ai-coding-interview/`: 3 raw markdown markers. The excerpt shows `**A)**` answer syntax rather than fully rendered text. | Render the markdown answer choices instead of exposing markdown markers. |
| P1-QUIZZES-01-F05 | `/quizzes/ai-coding-interview/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/ai-coding-interview/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F06 | `/quizzes/ai-coding-interview/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/ai-coding-interview/`: level badge shown is none. Source marks the quiz four stars and 40 minutes (`quizzes/ai-coding-interview-quiz.md`, lines 1-6); the rubric requires a content-derived beginner, intermediate, or advanced label. | Add an Intermediate level badge and explain that it combines planning, execution, verification, and recovery. |
| P1-QUIZZES-01-F07 | `/quizzes/ai-coding-interviews/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/ai-coding-interviews/`: 3 raw markdown markers. | Render the markdown answer choices instead of exposing markers. |
| P1-QUIZZES-01-F08 | `/quizzes/ai-coding-interviews/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/ai-coding-interviews/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F09 | `/quizzes/ai-coding-interviews/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/ai-coding-interviews/`: level badge shown is none. Source states Medium-Hard (`quizzes/ai-coding-interviews-quiz.md`, line 6), but no rubric level is displayed. | Add an Intermediate level badge; the format, verification, codebase, and communication topics require interview basics and named prerequisites. |
| P1-QUIZZES-01-F10 | `/quizzes/api-gateway-rate-limiting/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/api-gateway-rate-limiting/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F11 | `/quizzes/api-gateway-rate-limiting/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/api-gateway-rate-limiting/`: level badge shown is none. Source states Difficulty: Medium (`quizzes/api-gateway-rate-limiting-quiz.md`, line 6). | Add an Intermediate level badge; the quiz combines algorithms, distributed Redis behavior, trade-offs, and gateway patterns. |
| P1-QUIZZES-01-F12 | `/quizzes/applied-ml-system-design/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/applied-ml-system-design/`: 3 raw markdown markers. | Render the markdown answer choices instead of exposing markers. |
| P1-QUIZZES-01-F13 | `/quizzes/applied-ml-system-design/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/applied-ml-system-design/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F14 | `/quizzes/applied-ml-system-design/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/applied-ml-system-design/`: level badge shown is none. Source states Medium-Hard (`quizzes/applied-ml-system-design-quiz.md`, line 6). | Add an Advanced level badge; the questions combine objective hierarchy, label quality, drift, calibration, policy, and failure costs. |
| P1-QUIZZES-01-F15 | `/quizzes/backtracking/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/backtracking/`: 10 raw markdown markers. The source also uses markdown formatting in quiz choices (`quizzes/backtracking-quiz.md`). | Render backtracking quiz markdown before it reaches the article text. |
| P1-QUIZZES-01-F16 | `/quizzes/backtracking/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/backtracking/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F17 | `/quizzes/backtracking/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/backtracking/`: level badge shown is none. Source states Difficulty: Intermediate (`quizzes/backtracking-quiz.md`, line 5). | Use an Intermediate badge; it assumes recursion and applies pruning, complexity, duplicate handling, and state rollback. |
| P1-QUIZZES-01-F18 | `/quizzes/behavioral-interviews/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/behavioral-interviews/`: 5 raw markdown markers. The source shows markdown list and section formatting (`quizzes/behavioral-interviews-quiz.md`). | Render answer choices and section formatting instead of displaying raw markdown. |
| P1-QUIZZES-01-F19 | `/quizzes/behavioral-interviews/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/behavioral-interviews/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F20 | `/quizzes/behavioral-interviews/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/behavioral-interviews/`: level badge shown is none. Source uses 36 questions and three-star difficulty (`quizzes/behavioral-interviews-quiz.md`, lines 1-5). | Add an Intermediate badge; it combines interview narrative structure, calibration, follow-up handling, and leadership trade-offs. |
| P1-QUIZZES-01-F21 | `/quizzes/bfs-dfs/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/bfs-dfs/`: 3 raw markdown markers. | Render markdown answer choices instead of showing markers. |
| P1-QUIZZES-01-F22 | `/quizzes/bfs-dfs/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/bfs-dfs/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F23 | `/quizzes/bfs-dfs/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/bfs-dfs/`: level badge shown is none. Source states Difficulty: Intermediate (`quizzes/bfs-dfs-quiz.md`, line 5). | Use an Intermediate badge; it requires graph traversal, visited-state invariants, cycles, complexity, and system-transfer knowledge. |
| P1-QUIZZES-01-F24 | `/quizzes/binary-search/` | 2. RENDERS | P1 | Evidence pack, `/quizzes/binary-search/`: 3 raw markdown markers. The excerpt includes `**A)**` syntax. | Render the markdown answer choices instead of exposing marker text. |
| P1-QUIZZES-01-F25 | `/quizzes/binary-search/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/binary-search/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F26 | `/quizzes/binary-search/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/binary-search/`: level badge shown is none. Source lists 32 questions and three-star difficulty (`quizzes/binary-search-quiz.md`, lines 1-5). | Add an Intermediate badge; it combines ordered-search invariants, boundary mechanics, monotonic predicates, and standard interview problems. |
| P1-QUIZZES-01-F27 | `/quizzes/bit-manipulation/` | 6. NAVIGATION | P1 | Evidence pack, `/quizzes/bit-manipulation/`: breadcrumb is true and previous/next nav is false. | Add previous/next quiz navigation alongside the breadcrumb. |
| P1-QUIZZES-01-F28 | `/quizzes/bit-manipulation/` | 4. LEVEL | P1 | Evidence pack, `/quizzes/bit-manipulation/`: level badge shown is none. Source explicitly says Advanced (`quizzes/bit-manipulation-quiz.md`, line 3). | The live page should show Intermediate unless advanced content is added; the quiz is a focused coding-pattern unit about XOR, masks, and Kernighan counting, without scale, failure, or concurrency depth. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/quizzes/` | None | Mixed / no single level | It is a section index containing beginner-adjacent and advanced applied-system quizzes, so the rubric's unit-level scheme does not assign one level. |
| `/quizzes/ai-coding-interview/` | None | Intermediate | It combines planning, RAG/prompting, testing, and recovery in a standard interview workflow. |
| `/quizzes/ai-coding-interviews/` | None | Intermediate | It applies coding-interview fundamentals to format, verification, and communication; it does not require three or more advanced cross-section topics in each question. |
| `/quizzes/api-gateway-rate-limiting/` | None | Intermediate | It combines algorithms and distributed gateway trade-offs that assume basic system-design concepts. |
| `/quizzes/applied-ml-system-design/` | None | Advanced | It covers senior-level objective hierarchies, labels, drift, guardrails, rollout, and failure-cost trade-offs. |
| `/quizzes/backtracking/` | None | Intermediate | It assumes recursion and applies state, pruning, duplicates, and complexity analysis. |
| `/quizzes/behavioral-interviews/` | None | Intermediate | It combines interview narrative structure, calibration, and follow-up discipline; it does not add distributed-systems or concurrency prerequisites. |
| `/quizzes/bfs-dfs/` | None | Intermediate | It combines graph recognition, invariants, complexity, and standard interview problems. |
| `/quizzes/binary-search/` | None | Intermediate | It combines boundary invariants and answer-space reasoning with standard coding interview problems. |
| `/quizzes/bit-manipulation/` | None | Intermediate | The source's Advanced label overstates the rubric: the page is a focused bitwise coding-pattern unit without production scale or failure-mode depth. |

## Round B

### Verification of Round A Findings

| Round A ID | Verdict | Note |
|---|---|---|
| P1-QUIZZES-01-F01 | CONFIRMED | Live `/quizzes/` excerpt lists quizzes in alphabetical order (`Ai Coding Interview`, `Ai Coding Interviews`, `Api Gateway Rate Limiting`, `Applied Ml System Design`, `Backtracking`, ...). |
| P1-QUIZZES-01-F02 | CONFIRMED | Evidence pack shows `breadcrumb: True; previous/next nav: False` on `/quizzes/` (note: as the section index, prev/next quiz nav is primarily needed on the individual quiz pages). |
| P1-QUIZZES-01-F03 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/`. |
| P1-QUIZZES-01-F04 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 3` and literal `**A)**` in `/quizzes/ai-coding-interview/` excerpt (note: RENDERS is check 1). |
| P1-QUIZZES-01-F05 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/ai-coding-interview/`. |
| P1-QUIZZES-01-F06 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/ai-coding-interview/` (see level-proposal disagreement below). |
| P1-QUIZZES-01-F07 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 3` on `/quizzes/ai-coding-interviews/`. |
| P1-QUIZZES-01-F08 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/ai-coding-interviews/`. |
| P1-QUIZZES-01-F09 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/ai-coding-interviews/`. |
| P1-QUIZZES-01-F10 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/api-gateway-rate-limiting/`. |
| P1-QUIZZES-01-F11 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/api-gateway-rate-limiting/`. |
| P1-QUIZZES-01-F12 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 3` on `/quizzes/applied-ml-system-design/`. |
| P1-QUIZZES-01-F13 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/applied-ml-system-design/`. |
| P1-QUIZZES-01-F14 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/applied-ml-system-design/`. |
| P1-QUIZZES-01-F15 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 10` on `/quizzes/backtracking/`. |
| P1-QUIZZES-01-F16 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/backtracking/`. |
| P1-QUIZZES-01-F17 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/backtracking/`. |
| P1-QUIZZES-01-F18 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 5` on `/quizzes/behavioral-interviews/` (plus P0 section-heading leak into Question 6 noted in `P1-QUIZZES-01-B01`). |
| P1-QUIZZES-01-F19 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/behavioral-interviews/`. |
| P1-QUIZZES-01-F20 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/behavioral-interviews/`. |
| P1-QUIZZES-01-F21 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 3` on `/quizzes/bfs-dfs/`. |
| P1-QUIZZES-01-F22 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/bfs-dfs/`. |
| P1-QUIZZES-01-F23 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/bfs-dfs/`. |
| P1-QUIZZES-01-F24 | CONFIRMED | Evidence pack shows `raw markdown markers in article text: 3` and literal `**A)**` in `/quizzes/binary-search/` excerpt. |
| P1-QUIZZES-01-F25 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/binary-search/`. |
| P1-QUIZZES-01-F26 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/binary-search/`. |
| P1-QUIZZES-01-F27 | CONFIRMED | Evidence pack shows `previous/next nav: False` on `/quizzes/bit-manipulation/`. |
| P1-QUIZZES-01-F28 | CONFIRMED | Evidence pack shows `level badge shown: none` on `/quizzes/bit-manipulation/`. |

### Missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-QUIZZES-01-B01 | `/quizzes/behavioral-interviews/` | 1. RENDERS | P0 | Evidence pack excerpt shows `## Section 2: Big-tech calibration (6)` leaking inside Question 6 (`6 . Strong manager conflict story includes: ## Section 2: Big-tech calibration (6) A ) Escalation only...`), caused by a missing blank line before `---` in `quizzes/behavioral-interviews-quiz.md` (lines 45-48). | Add a blank line before `---` after Question 6 in `quizzes/behavioral-interviews-quiz.md` and ensure the quiz parser splits section headers cleanly. |
| P1-QUIZZES-01-B02 | `/quizzes/bit-manipulation/` | 1. RENDERS | P1 | Although `raw markdown markers in article text` is `0`, the `/quizzes/bit-manipulation/` excerpt shows literal `- **A)**` through `- **D)**` and raw backticks (`` `n` ``, `` `n & (n - 1)` ``) in options. | Render list-prefixed answer choices and inline code backticks in the quiz view. |
| P1-QUIZZES-01-B03 | `/quizzes/` (and quiz H1s) | 1. RENDERS | P2 | Acronym titlecasing defects (`Ai`, `Api`, `Ml`, `Bfs Dfs`) in `/quizzes/` card titles and quiz page H1s, plus double spaces in quiz H1s (`📋  Ai Coding Interview  Quiz`). | Preserve uppercase acronyms in `slugToTitle` / quiz title mapping and normalize H1 spacing. |
| P1-QUIZZES-01-B04 | `/quizzes/ai-coding-interview/`, `/quizzes/ai-coding-interviews/` | 7. TONE | P1 | Two nearly identically named 24-question quizzes (`ai-coding-interview` and `ai-coding-interviews`) sit consecutively with overlapping scope. | Differentiate the titles/descriptions clearly or merge/archive the redundant quiz. |
| P1-QUIZZES-01-B05 | `/quizzes/backtracking/`, `/quizzes/behavioral-interviews/`, `/quizzes/bfs-dfs/`, `/quizzes/bit-manipulation/` | 2. COMPLETE | P2 | Live pages display `⏱️ Time suggested: 60 minutes` on all four, mismatching the Markdown sources (`40 minutes` in `backtracking-quiz.md` and `bfs-dfs-quiz.md`; `45 min` / `45 minutes` in `behavioral-interviews-quiz.md` and `bit-manipulation-quiz.md`). | Parse the suggested time from the Markdown metadata instead of defaulting to 60 minutes. |
| P1-QUIZZES-01-B06 | `/quizzes/api-gateway-rate-limiting/` | 2. COMPLETE | P2 | `quizzes/answers/api-gateway-rate-limiting-answers.md` header says `Detailed explanations for all 22 questions` while the quiz has 23 questions (Q23 is present in the answer file), and `quizzes/README.md` lists `30 min` vs `20 minutes` in `quizzes/api-gateway-rate-limiting-quiz.md`. | Update the answer-key header count to 23 and align the suggested time between `quizzes/README.md` and the quiz file. |

### Level-Proposal Disagreements

- `/quizzes/ai-coding-interview/`: Round A proposes `Intermediate`; Round B proposes `Advanced`. Per `LEVEL-RUBRIC.md`, the quiz covers production AI workflow design, canary/shadow prompt experiments, drift evaluation, adversarial prompt suites, and release quality gates (source: `⭐⭐⭐⭐`), which fits `Advanced` (production detail, failure modes, and senior-level judgment) rather than `Intermediate`.

## Not checked

- Desktop browser rendering and visual layout for all 10 pages: the evidence pack contains static HTML facts only.
- Whether raw markdown markers remain visible in the interactive or Markdown client-side views: static HTML marker counts are recorded, but client-side rendering was not observed.
- Mermaid rendering: none of the 10 evidence records contains mermaid code blocks, and client-side rendering was not observed.
- Link targets beyond reported dead/failing status: the evidence pack reports no dead links, but browser interaction and external redirect behavior were not observed.
- Whether answer sections are cut off after the static excerpt: the evidence pack lists article words and excerpts but does not prove the full interactive page, answer reveal, or scrolling behavior.
- Visual order and card layout on `/quizzes/`: the static excerpt shows an alphabetical sequence, but card layout and viewport behavior were not observed.
- Tone, filler, and toy wording in interactive views: the static excerpts contain serious interview language, but the unobserved interactive view cannot be fully checked.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/quizzes/` | 200 | 1 / 1 | 288 / 288 | matches crawl |
| `/quizzes/api-gateway-rate-limiting/` | 200 | 1 / 1 | 1731 / 1731 | matches crawl |
| `/quizzes/behavioral-interviews/` | 200 | 1 / 1 | 1142 / 1142 | matches crawl |

P0 rows re-checked: 1.
- P1-QUIZZES-01-B01: no URL in the row; claim rests on the evidence pack and source files, not re-fetched
