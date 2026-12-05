# P1-INTERVIEW-01

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-01-F01 | `/interview/` | 2 | P2 | `apps/portal/src/app/interview/page.tsx:40-43` describes practice as “system design and behavioral interviews”; `interview-setup.tsx:32-40` also exposes Low-Level Design, Coding Patterns, and High-Level Design (including GenAI HLD). | Update the intro to accurately describe all the tracks available from the hub. |
| P1-INTERVIEW-01-F02 | `/interview/` | 5 | P1 | `apps/portal/src/components/interview/interview-data.ts:475-507` starts the displayed catalog with four advanced HLD entries before the beginner Parking Lot entry at lines 531-537; `apps/portal/src/content/interviews.ts:74-91` sorts LLD items alphabetically, while lines 8-19 put advanced-tagged Dynamic Programming fifth in the coding sequence. | Present a beginner-to-advanced path within tracks, ordering by prerequisites before frequency; keep the hub's “All” view from leading with advanced material. |
| P1-INTERVIEW-01-F03 | `/interview/behavioral/behavioral-big-three/`, `/interview/behavioral/behavioral-leadership-deep-dive/`, `/interview/behavioral/behavioral-special-rounds/`, `/interview/coding/backtracking-pack/`, `/interview/coding/bfs-dfs-pack/`, `/interview/coding/binary-search-pack/`, `/interview/coding/dynamic-programming-pack/`, `/interview/coding/greedy-pack/`, `/interview/coding/heap-priority-queue-pack/`, `/interview/coding/sliding-window-pack/`, `/interview/coding/trie-pack/`, `/interview/coding/two-pointers-pack/`, `/interview/coding/union-find-pack/` | 4 | P1 | The evidence reports `level_badge_count: 0` and `level_badges_shown: []` on each of these 13 pages. The shared detail page renders only `InterviewStepper` and `SolutionReveal` (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`); `InterviewStepper.tsx:55-60` shows the problem title and interview type/time but no difficulty. | Show each item's difficulty on the session page, consistent with the difficulty shown for that item on the hub. |
| P1-INTERVIEW-01-F04 | `/interview/behavioral/behavioral-big-three/`, `/interview/behavioral/behavioral-leadership-deep-dive/`, `/interview/behavioral/behavioral-special-rounds/`, `/interview/coding/backtracking-pack/`, `/interview/coding/bfs-dfs-pack/`, `/interview/coding/binary-search-pack/`, `/interview/coding/dynamic-programming-pack/`, `/interview/coding/greedy-pack/`, `/interview/coding/heap-priority-queue-pack/`, `/interview/coding/sliding-window-pack/`, `/interview/coding/trie-pack/`, `/interview/coding/two-pointers-pack/`, `/interview/coding/union-find-pack/` | 6 | P1 | The evidence reports `prev_next_links: []`, `has_previous: false`, and `has_next: false` for each page. `InterviewStepper.tsx:168-188` provides Previous/Next only between steps of the current session. | Add navigation between sessions in the same track; retain the existing section breadcrumb. |
| P1-INTERVIEW-01-F05 | `/interview/coding/dynamic-programming-pack/` | 4 | P1 | `apps/portal/src/content/interviews.ts:27-32` assigns Dynamic Programming `advanced`, but `solutions/coding-dynamic-programming.md:1-5` says `Difficulty: Intermediate`; the evidence reports no level badge on the page. | Reconcile the metadata and coach-answer label; based on the content's standard state/transition patterns and its own label, use intermediate unless the material is extended to advanced depth. |
| P1-INTERVIEW-01-F06 | `/interview/behavioral/behavioral-leadership-deep-dive/` | 3 | P2 | `solutions/behavioral-leadership-deep-dive.md:77-80` lists three related `resources/interview-tips/*.md` paths as inline code, not links. The crawl reports `github_link_samples: []` and no broken/blocked links, but does not show these resource references as navigable links. | Link the related resources from the coach answer so readers can open them directly. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/` | Mixed item badges; no single hub level | None (hub) | It is an index of different tracks and levels, not a lesson unit. |
| `/interview/behavioral/behavioral-big-three/` | Not shown (hub metadata: intermediate) | Intermediate | Applies a response framework to three standard behavioral prompts. |
| `/interview/behavioral/behavioral-leadership-deep-dive/` | Not shown (hub metadata: advanced) | Intermediate | Covers senior leadership behaviors and trade-offs, but does not reach the rubric's scale, failure-mode, or production-depth signals. |
| `/interview/behavioral/behavioral-special-rounds/` | Not shown (hub metadata: advanced) | Intermediate | Surveys common interview rounds and follow-up tactics without advanced technical or production depth. |
| `/interview/coding/backtracking-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Combines recursion state, invariants, pruning, and duplicate handling for standard interview problems. |
| `/interview/coding/bfs-dfs-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Combines graph modeling with standard BFS/DFS applications such as cycles and multi-source traversal. |
| `/interview/coding/binary-search-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Covers boundary contracts, monotonic predicates, and answer-space search for interview problems. |
| `/interview/coding/dynamic-programming-pack/` | Not shown (hub metadata: advanced; coach answer: intermediate) | Intermediate | Its state, transition, and memoization/tabulation material is standard interview depth and the answer file labels it intermediate. |
| `/interview/coding/greedy-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Combines local-choice invariants with common proof shapes and counterexample analysis. |
| `/interview/coding/heap-priority-queue-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Applies heap invariants to size-k, merge, ranking, and tie-breaking interview patterns. |
| `/interview/coding/sliding-window-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Covers fixed and variable windows, validity predicates, and limits of the technique. |
| `/interview/coding/trie-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Combines prefix-tree operations, wildcard search, and memory trade-offs. |
| `/interview/coding/two-pointers-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Combines opposite-end, fast/slow, and partitioning patterns beyond a single introductory idea. |
| `/interview/coding/union-find-pack/` | Not shown (hub metadata: intermediate) | Intermediate | Covers path compression, union by rank/size, and boundaries of DSU applicability. |

## Changes since 2026-12-04

- Earlier F01 (a single `advanced` label on the hub): dropped. Today's evidence shows `level_badges_shown: ["advanced", "beginner", "intermediate"]` and `level_badge_count: 104`; these are catalog item badges, not evidence of one hub-level rating.
- Earlier F02 (hub ordering): retained as F02. This pass checked the live rendered crawl record and the current catalog ordering source; the beginner-to-advanced sequence issue remains.
- Earlier F03 (hub description): retained as F01; the description still omits available coding, LLD, and GenAI HLD tracks.
- Earlier F04 (lesson content hidden behind Reveal Solution): dropped. The source shows the reveal fetches the solution into the current page (`apps/portal/src/components/content/RevealPanel.tsx:51-80, 103-110`), and the per-page coach-answer Markdown exists. The provided crawl does not establish that the interactive fetch was exercised, so this is not reported as a live interaction result.
- Earlier F05 (detail-page difficulty absent): retained as F03.
- Earlier F06 (no previous/next session navigation): retained as F04.
- Earlier F07 (Dynamic Programming level mismatch): retained as F05.
- Earlier F08 (Leadership Deep Dive related resources are plain paths): retained as F06; today's source still contains the paths as inline code.

## Not checked

- I did not independently operate the live UI or trigger the timer, notes, step transitions, search/filter tabs, or Reveal Solution. I used the supplied rendered crawl as today's live-page observation; source inspection confirms the reveal is designed to load coach-answer content into the same page, but successful interaction was not verified here.
- The supplied link-check record reports no broken or blocked links for these pages; there were no external links on the listed pages to test against the noted 403/429 bot-blocking caveat. I did not make a second live request.
- No mobile device or visual screenshot was inspected beyond the supplied crawl fields; its 390px and 1280px overflow values were used as the layout observation.
