# P1-INTERVIEW-01 Findings

- Task ID: P1-INTERVIEW-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-01-F01 | `/interview/` | 4 | P1 | Evidence pack shows `level badge shown: advanced`, while `apps/portal/src/components/interview/interview-data.ts` and `apps/portal/src/content/interviews.ts` include beginner (`Parking Lot`), intermediate, and advanced items. | Remove the `advanced` badge from the `/interview/` hub page or label it as multi-level. |
| P1-INTERVIEW-01-F02 | `/interview/` | 5 | P1 | `apps/portal/src/content/interviews.ts` (lines 8-19, 91, 94-121) places `advanced` HLD items first, sorts LLD items alphabetically (`a.title.localeCompare(b.title)`) burying beginner `Parking Lot`, and places `dynamic-programming-pack` (`advanced`) 5th before 5 `intermediate` coding packs. | Order items by prerequisite and level (beginner to advanced) within each track, and move `dynamic-programming-pack` to the end of `CODING_PACK_ORDER`. |
| P1-INTERVIEW-01-F03 | `/interview/` | 2 | P2 | Evidence pack excerpt and `apps/portal/src/app/interview/page.tsx` (line 42) say "Practice system design and behavioral interviews", omitting Coding Patterns and GenAI HLD shown in `InterviewSetup`. | Update the `/interview/` description to mention system design, coding patterns, and behavioral interviews. |
| P1-INTERVIEW-01-F04 | `/interview/behavioral/*` (3 pages), `/interview/coding/*` (10 pages) | 2 | P1 | Evidence pack shows 96-107 words per page with only generic Step 1 text from `BEHAVIORAL_TEMPLATE` / `CODING_TEMPLATE` in `interview-data.ts`; problem-specific prompts and Coach Answers (`solutions/*.md`) are hidden behind client-side `Reveal Solution`. | Render a problem-specific prompt and overview in static HTML before the `Reveal Solution` toggle so each page is complete on load. |
| P1-INTERVIEW-01-F05 | `/interview/behavioral/*` (3 pages), `/interview/coding/*` (10 pages) | 4 | P1 | Evidence pack shows `level badge shown: none` on all 13 session pages, although `interview-data.ts` and `interviews.ts` assign `intermediate` or `advanced` to each item. | Render the item's difficulty level badge on each session page header. |
| P1-INTERVIEW-01-F06 | `/interview/behavioral/*` (3 pages), `/interview/coding/*` (10 pages) | 6 | P1 | Evidence pack shows `previous/next nav: False` and `links in main: site 2` on all 13 session pages; `Previous` / `Next` controls only step within the session. | Add page-level previous/next links to move between sessions in the same track without returning to `/interview/`. |
| P1-INTERVIEW-01-F07 | `/interview/coding/dynamic-programming-pack/` | 4 | P2 | `apps/portal/src/content/interviews.ts` (line 31) sets `dynamic-programming` to `advanced`, while `solutions/coding-dynamic-programming.md` (line 4) states `Difficulty: Intermediate`. | Align the difficulty metadata between `interviews.ts` and `solutions/coding-dynamic-programming.md`. |
| P1-INTERVIEW-01-F08 | `/interview/behavioral/behavioral-leadership-deep-dive/` | 2 | P2 | `solutions/behavioral-leadership-deep-dive.md` (lines 77-80) lists three `resources/interview-tips/*.md` paths as plain inline code instead of clickable portal links. | Convert the related resource paths into clickable portal links. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/` | advanced | none (hub) | Hub page hosting beginner, intermediate, and advanced items across tracks; rubric assigns levels per unit, not to a multi-level index. |
| `/interview/behavioral/behavioral-big-three/` | none | intermediate | `solutions/behavioral-big-three.md` covers three standard behavioral prompts with CARL structure, trade-offs, and metrics. |
| `/interview/behavioral/behavioral-leadership-deep-dive/` | none | advanced | `solutions/behavioral-leadership-deep-dive.md` targets senior IC and manager rounds with ambiguity, cross-team influence, and org-level impact. |
| `/interview/behavioral/behavioral-special-rounds/` | none | advanced | `solutions/behavioral-special-rounds.md` spans recruiter screens through project retrospectives and follow-up risk rounds; rubric picks the higher level. |
| `/interview/coding/backtracking-pack/` | none | intermediate | `solutions/coding-backtracking.md` combines recursion trees, state invariants, pruning, and duplicate-aware templates for standard interview problems. |
| `/interview/coding/bfs-dfs-pack/` | none | intermediate | `solutions/coding-bfs-dfs.md` combines graph modeling, multi-source BFS, and 3-color directed cycle detection for standard interview problems. |
| `/interview/coding/binary-search-pack/` | none | intermediate | `solutions/coding-binary-search.md` combines monotonic predicates, lower/upper bounds, and answer-space search for standard interview problems. |
| `/interview/coding/dynamic-programming-pack/` | none | advanced | `solutions/coding-dynamic-programming.md` covers 1D/2D state modeling, impossible-state transitions, and memoization vs tabulation trade-offs; `interviews.ts` also marks it `advanced`. |
| `/interview/coding/greedy-pack/` | none | intermediate | `solutions/coding-greedy.md` requires local-choice invariants, exchange/stays-ahead proof shapes, and counterexample analysis. |
| `/interview/coding/heap-priority-queue-pack/` | none | intermediate | `solutions/coding-heap-priority-queue.md` combines size-k heaps, k-way merge, frequency ranking, and tie-breaking for standard interview problems. |
| `/interview/coding/sliding-window-pack/` | none | intermediate | `solutions/coding-sliding-window.md` combines fixed and variable windows, validity predicates, and constraint-breaking cases. |
| `/interview/coding/trie-pack/` | none | intermediate | `solutions/coding-trie.md` combines prefix trees, wildcard DFS, and memory trade-offs for standard interview problems. |
| `/interview/coding/two-pointers-pack/` | none | intermediate | `solutions/coding-two-pointers.md` combines opposite-end elimination, fast/slow compaction, and 3-region partitioning. |
| `/interview/coding/union-find-pack/` | none | intermediate | `solutions/coding-union-find.md` combines path compression, union by rank/size, and applicability boundaries. |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-INTERVIEW-01-F01 | CONFIRMED | The crawl reports the hub badge as `advanced`; the page is an overview spanning multiple tracks, not an advanced lesson. My proposed label was beginner, rather than no label. |
| P1-INTERVIEW-01-F02 | NOT REPRODUCIBLE | Step 1 evidence does not expose the full live item order or the cited ordering source; the crawl excerpt is partial. |
| P1-INTERVIEW-01-F03 | CONFIRMED | The crawl excerpt's intro mentions system design and behavioral interviews, while the same page exposes Coding Patterns; the introductory copy omits coding. |
| P1-INTERVIEW-01-F04 | NOT REPRODUCIBLE | Static evidence shows a generic first step and a hidden-answer affordance, but does not establish whether the interactive page reveals all material in place. The corresponding coach-answer Markdown sources contain substantial material. |
| P1-INTERVIEW-01-F05 | CONFIRMED | The crawl reports no level badge on all 13 detail pages. |
| P1-INTERVIEW-01-F06 | CONFIRMED | The crawl reports no page-level previous/next navigation on all 13 detail pages; the breadcrumb is present. |
| P1-INTERVIEW-01-F07 | NOT REPRODUCIBLE | I read the coding DP answer source, which labels itself Intermediate, but Step 1 did not include the cited portal metadata source; the crawl reports no displayed detail-page level badge. |
| P1-INTERVIEW-01-F08 | CONFIRMED | The Leadership Deep Dive coach-answer source lists related resource paths as inline code, not Markdown links. I did not verify how the reveal renders live. |

### Round B findings not in Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|

No additional findings were substantiated by the Step 1 evidence.

### Level-proposal disagreements

| Page | Round A proposal | Round B proposal | Reason |
|---|---|---|---|
| `/interview/` | none (hub) | beginner | It is an index/overview with no advanced lesson content. |
| `/interview/behavioral/behavioral-leadership-deep-dive/` | advanced | intermediate | The source addresses leadership interviews and follow-ups, but does not show the rubric's advanced scale, failure-mode, or production-depth signals. |
| `/interview/behavioral/behavioral-special-rounds/` | advanced | intermediate | It surveys common interview rounds with practical advice, without the depth expected for an advanced level. |
| `/interview/coding/dynamic-programming-pack/` | advanced | intermediate | The source covers standard DP state/transition patterns and lacks advanced scale or production depth. Its own metadata says Intermediate. |
| `/interview/coding/two-pointers-pack/` | intermediate | beginner | The source introduces foundational pointer roles and standard problems without named site prerequisites. |

Other page-level proposals agree at the broad level: intermediate.

## Not checked

- Client-side rendering and interactive behavior on all 14 pages (tab filtering and search box on `/interview/`, step timer, notes textarea, `Previous`/`Next` step transitions, and `Reveal Solution` Coach Answer rendering), because the evidence pack contains static HTML only.
- Desktop visual layout, responsive alignment, and rendered styles, because no browser or screenshot was used.
- Whether the `Behavioral` and `Coding` segments in the static breadcrumb (`Home / Interview / Behavioral / ...`) are non-link text or interactive controls, because only link counts (`site 2`) were provided in the evidence pack.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/interview/` | 200 | 1 / 1 | 685 / 685 | matches crawl |
| `/interview/coding/backtracking-pack/` | 200 | 1 / 1 | 96 / 96 | matches crawl |
| `/interview/coding/greedy-pack/` | 200 | 1 / 1 | 96 / 96 | matches crawl |

P0 rows re-checked: 0.
- none
