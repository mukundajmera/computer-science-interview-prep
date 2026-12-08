# P1-CODING-03 Findings

- Task ID: P1-CODING-03
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live portal (`https://mukundajmera.github.io/computer-science-interview-prep/coding/` and all 8 target pages) opened in headless Chromium at desktop width (`1440x900`) on 2026-12-09, HTTP status checks across all 190 unique internal and external links (`200` on all), SVG bounding-box checks on Mermaid diagrams, and comparison with `05-coding-problems/` source files.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CODING-03-F01 | `/coding/16-matrices/` | 2 Complete | P1 | Live page renders only `05-coding-problems/16-matrices/README.md` (206 words in `<article>`: 3 theory bullets, 1 Mermaid diagram, 4-row table). 5 source files in `05-coding-problems/16-matrices/` are omitted and unlinked: `PROBLEMS.md` (6 problems: Valid Sudoku, Spiral Matrix, Rotate Image, Set Matrix Zeroes, Game of Life, Search a 2D Matrix), `java/Solutions.java`, `java/SolutionsTest.java`, `python/solutions.py`, and `python/test_solutions.py`. | Render the 6 worked problem summaries and inline Java/Python solution tabs on the page instead of omitting code and practice problems. |
| P1-CODING-03-F02 | `/coding/16-matrices/` | 5 Order | P2 | Displays legacy numeric prefix `16 Matrices` in `<h1>` and `Pattern 16: Matrices` in `<h2>` while sitting at position 8 of 27 on `/coding/` (between `03 Intervals` and `08 DFS`); `PROBLEMS.md` (`Search a 2D Matrix`) also assumes Binary Search (`06-binary-search` at #4, `binary-search` at #13). | Remove the stale `16` / `Pattern 16:` prefix from the display title/heading and keep Matrices after linear/binary-search foundations (`01-two-pointers`, `15-prefix-sum`, `binary-search`, `03-intervals`) and before grid DFS/BFS (`08-dfs`, `09-bfs`). |
| P1-CODING-03-F03 | `/coding/16-matrices/` | 7 Tone | P2 | At 206 rendered words with 3 short bullets and no worked traversal (e.g., spiral boundary walk) or complexity breakdown, the page reads like a terse summary card rather than a full interview-prep lesson. | Expand with traversal invariants, common off-by-one pitfalls, complexity analysis, and at least one worked problem inline. |
| P1-CODING-03-F04 | `/coding/17-union-find/` | 2 Complete | P1 | Live page renders only `05-coding-problems/17-union-find/README.md` (148 words in `<article>`: 2-sentence definition, 2 optimization bullets, 1 Mermaid diagram, 3-row table). 5 source files in `05-coding-problems/17-union-find/` are omitted and unlinked: `PROBLEMS.md` (6 problems: Number of Provinces, Redundant Connection, Number of Connected Components in an Undirected Graph, Graph Valid Tree, Accounts Merge, Longest Consecutive Sequence), `java/Solutions.java`, `java/SolutionsTest.java`, `python/solutions.py`, and `python/test_solutions.py`, with no link to `/coding/union-find/`. | Render the 6 problem summaries and inline Java/Python code on the page, or merge `/coding/17-union-find/` and `/coding/union-find/` into a single unified lesson with code tabs. |
| P1-CODING-03-F05 | `/coding/17-union-find/` | 5 Order | P2 | Split from its duplicate companion `/coding/union-find/` (#27) as item 26 of 27 (`PREVIOUS: Trie`, `NEXT: Union Find`), and retains the stale `17` prefix in `<h1>17 Union Find</h1>` and `<h2>Pattern 17: Union-Find (Disjoint Set)</h2>`. | Keep Union-Find near the end of the intermediate track after `11-graphs` and `bfs-dfs`, and consolidate `/coding/17-union-find/` with `/coding/union-find/` (or drop the numeric prefix). |
| P1-CODING-03-F06 | `/coding/17-union-find/` | 7 Tone | P1 | At 148 rendered words with no `O(alpha(n))` complexity analysis, no pseudocode/implementation, and no worked union/find trace, the page reads as an unfinished stub. | Add `find`/`union` invariants, amortized complexity, cycle-detection walkthrough, and worked examples (or merge with `/coding/union-find/`). |
| P1-CODING-03-F07 | `/coding/backtracking/` | 2 Complete | P1 | Live page renders `05-coding-problems/backtracking/README.md` only (668 words). All 8 `Problem Track` walkthroughs (`01-overview.md`, `02-subsets.md`, `03-permutations.md`, `04-combination-sum.md`, `05-word-search.md`, `06-palindrome-partitioning.md`, `07-n-queens.md`, `08-sudoku-solver.md`) plus 2 cross-links (`Backtracking Flashcards`, `Coach Answer: Coding Backtracking`) — 10 files total — route off-site to GitHub, with no inline code or link to `/coding/10-backtracking/`. | Render the 8 walkthroughs (or expandable problem cards) and Java/Python code from `10-backtracking` directly on the site. |
| P1-CODING-03-F08 | `/coding/backtracking/` | 3 Links | P1 | Under `Cross-links`, `[Pattern to System Design Map]` (sourced from `../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`), which is the Coding Patterns index rather than the `PATTERN-SD-MAP.md` transfer table; `[Backtracking Flashcards]` routes out to GitHub (`.../blob/main/flashcards/backtracking.md`) even though `/flashcards/backtracking/` is live on the portal (HTTP 200). | Publish `05-coding-problems/PATTERN-SD-MAP.md` as an in-site page (and point `[Pattern to System Design Map]` to it), and rewrite `flashcards/backtracking.md` to `/flashcards/backtracking/`. |
| P1-CODING-03-F09 | `/coding/backtracking/` | 5 Order | P2 | Sits at #19 of 27 immediately after its duplicate code-track stub `/coding/10-backtracking/` (#18) and before `/coding/13-greedy/` (#20); placement after `bfs-dfs` and `11-graphs` and before `greedy`/`dynamic-programming` is sound, but splitting `10-backtracking` and `backtracking` creates redundant sequential pages. | Merge `/coding/10-backtracking/` and `/coding/backtracking/` into one Backtracking unit positioned after `11-graphs` and before `greedy`/`dynamic-programming`. |
| P1-CODING-03-F10 | `/coding/bfs-dfs/` | 2 Complete | P1 | Live page renders `05-coding-problems/bfs-dfs/README.md` only (701 words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-pacific-atlantic-water-flow.md`) plus 2 cross-links (`BFS/DFS Flashcards`, `Coach Answer: Coding BFS/DFS`) — 10 files total — route off-site to GitHub, with no inline code or links to `/coding/08-dfs/` and `/coding/09-bfs/`. | Render the 8 walkthroughs and Java/Python solutions from `08-dfs`/`09-bfs` inline on the site. |
| P1-CODING-03-F11 | `/coding/bfs-dfs/` | 3 Links | P1 | Under `Cross-links`, `[Pattern to System Design Map]` (`../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`) instead of a Pattern-to-System-Design-Map page; `[BFS/DFS Flashcards]` routes out to GitHub (`.../blob/main/flashcards/bfs-dfs.md`) even though `/flashcards/bfs-dfs/` is live on the portal (HTTP 200). | Route `[Pattern to System Design Map]` to a rendered `PATTERN-SD-MAP` page and rewrite `flashcards/bfs-dfs.md` to `/flashcards/bfs-dfs/`. |
| P1-CODING-03-F12 | `/coding/bfs-dfs/` | 5 Order | P2 | Sits at #15 of 27 (`PREVIOUS: 09 BFS`, `NEXT: Heap Priority Queue`), splitting traversal across `08-dfs` (#9, beginner), `09-bfs` (#14, intermediate), and `bfs-dfs` (#15, intermediate) before `11-graphs` (#17). | Keep `08-dfs`, `09-bfs`, and `bfs-dfs` contiguous (or merge them) immediately after `16-matrices`/`04-stacks` and directly before `11-graphs` and `heap-priority-queue`. |
| P1-CODING-03-F13 | `/coding/binary-search/` | 1 Renders | P2 | All 8 in-article headings (`🔎 Binary Search Pattern Pack`, `📖 Overview`, `✅ When to Use`, `🚫 When Not to Use`, `⚠️ Common Failure Modes`, `🧠 Interview Scoring Focus`, `📚 Problem Track`, `🔗 Cross-links`) include leading emojis, unlike the clean text headings on the other 5 pattern-pack pages. | Strip decorative emojis from `05-coding-problems/binary-search/README.md` headings to match sibling pattern packs. |
| P1-CODING-03-F14 | `/coding/binary-search/` | 2 Complete | P1 | Live page renders `05-coding-problems/binary-search/README.md` only (440 words), omits the `Pattern Taxonomy` table and `60-90 Second Answer` section found in the other 5 pattern packs, and sends all 8 `Problem Track` walkthroughs (`01-overview.md` through `08-search-a-2d-matrix.md`) plus 2 cross-links (`Binary Search Flashcards`, `Coach Answer: Coding Binary Search`) — 10 files total — to GitHub, with no inline code or link to `/coding/06-binary-search/`. | Add `Pattern Taxonomy` and `60-90 Second Answer` sections, render the 8 walkthroughs inline, and integrate code from `/coding/06-binary-search/`. |
| P1-CODING-03-F15 | `/coding/binary-search/` | 3 Links | P1 | Under `Cross-links`, `[Binary Search Flashcards]` routes out to GitHub (`.../blob/main/flashcards/binary-search.md`) even though `/flashcards/binary-search/` is live on the portal (HTTP 200). | Rewrite `flashcards/binary-search.md` cross-links to `/flashcards/binary-search/`. |
| P1-CODING-03-F16 | `/coding/binary-search/` | 5 Order | P1 | Sits at #13 of 27 (`PREVIOUS: Sliding Window`, `NEXT: 09 BFS`), separated by 8 unrelated pages (`05-linked-list`, `04-stacks`, `03-intervals`, `16-matrices`, `08-dfs`, `07-heap`, `02-sliding-window`, `sliding-window`) from its companion `/coding/06-binary-search/` (#4, beginner) and placed after `16-matrices` even though matrix search uses binary search. | Move `/coding/binary-search/` adjacent to (or merge with) `/coding/06-binary-search/` after `01-two-pointers` and `15-prefix-sum`, and before `16-matrices` and `09-bfs`. |
| P1-CODING-03-F17 | `/coding/dynamic-programming/` | 2 Complete | P1 | Live page renders `05-coding-problems/dynamic-programming/README.md` only (601 words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-unique-paths.md`) plus 2 cross-links (`Dynamic Programming Flashcards`, `Coach Answer: Coding Dynamic Programming`) — 10 files total — route off-site to GitHub, with no inline code or link to `/coding/12-dynamic-programming/`. | Render the 8 walkthroughs and Java/Python solutions from `12-dynamic-programming` directly on the site. |
| P1-CODING-03-F18 | `/coding/dynamic-programming/` | 3 Links | P1 | Under `Cross-links`, `[Pattern to System Design Map]` (`../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`) instead of the transfer map; `[Dynamic Programming Flashcards]` routes out to GitHub (`.../blob/main/flashcards/dynamic-programming.md`) even though `/flashcards/dynamic-programming/` is live on the portal (HTTP 200). | Route `[Pattern to System Design Map]` to a rendered `PATTERN-SD-MAP` page and rewrite `flashcards/dynamic-programming.md` to `/flashcards/dynamic-programming/`. |
| P1-CODING-03-F19 | `/coding/dynamic-programming/` | 5 Order | P2 | Sits at #23 of 27 (`PREVIOUS: 12 Dynamic Programming`, `NEXT: 14 Trie`), duplicated immediately after `/coding/12-dynamic-programming/` (#22); conceptual placement after `backtracking` and `greedy` is appropriate, but the duplicate pair splits the lesson. | Merge `/coding/12-dynamic-programming/` and `/coding/dynamic-programming/` into one DP page after `backtracking` and `greedy` and before `trie`/`union-find`. |
| P1-CODING-03-F20 | `/coding/greedy/` | 2 Complete | P1 | Live page renders `05-coding-problems/greedy/README.md` only (718 words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-minimum-arrows-burst-balloons.md`) plus 2 cross-links (`Greedy Flashcards`, `Coach Answer: Coding Greedy`) — 10 files total — route off-site to GitHub, with no inline code or link to `/coding/13-greedy/`. | Render the 8 walkthroughs and Java/Python solutions from `13-greedy` directly on the site. |
| P1-CODING-03-F21 | `/coding/greedy/` | 3 Links | P1 | Under `Cross-links`, `[Pattern to System Design Map]` (`../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`) instead of the transfer map; `[Greedy Flashcards]` routes out to GitHub (`.../blob/main/flashcards/greedy.md`) even though `/flashcards/greedy/` is live on the portal (HTTP 200). | Route `[Pattern to System Design Map]` to a rendered `PATTERN-SD-MAP` page and rewrite `flashcards/greedy.md` to `/flashcards/greedy/`. |
| P1-CODING-03-F22 | `/coding/greedy/` | 5 Order | P2 | Sits at #21 of 27 (`PREVIOUS: 13 Greedy`, `NEXT: 12 Dynamic Programming`), duplicated immediately after `/coding/13-greedy/` (#20); conceptual placement after `03-intervals`, `heap-priority-queue`, and `backtracking` and before `dynamic-programming` is sound, but the split duplicate remains. | Merge `/coding/13-greedy/` and `/coding/greedy/` into one Greedy page before Dynamic Programming. |
| P1-CODING-03-F23 | `/coding/heap-priority-queue/` | 2 Complete | P1 | Live page renders `05-coding-problems/heap-priority-queue/README.md` only (824 words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-k-closest-points.md`) plus 2 cross-links (`Heap / Priority Queue Flashcards`, `Coach Answer: Coding Heap / Priority Queue`) — 10 files total — route off-site to GitHub, with no inline code or link to `/coding/07-heap/`. | Render the 8 walkthroughs and Java/Python solutions from `07-heap` directly on the site. |
| P1-CODING-03-F24 | `/coding/heap-priority-queue/` | 3 Links | P1 | Under `Cross-links`, `[Pattern to System Design Map]` (`../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`) instead of the transfer map; `[Heap / Priority Queue Flashcards]` routes out to GitHub (`.../blob/main/flashcards/heap-priority-queue.md`) even though `/flashcards/heap-priority-queue/` is live on the portal (HTTP 200). | Route `[Pattern to System Design Map]` to a rendered `PATTERN-SD-MAP` page and rewrite `flashcards/heap-priority-queue.md` to `/flashcards/heap-priority-queue/`. |
| P1-CODING-03-F25 | `/coding/heap-priority-queue/` | 5 Order | P1 | Sits at #16 of 27 (`PREVIOUS: BFS DFS`, `NEXT: 11 Graphs`), separated by 5 pages (`02-sliding-window`, `sliding-window`, `binary-search`, `09-bfs`, `bfs-dfs`) from its companion `/coding/07-heap/` (#10, beginner) while interrupting `bfs-dfs` -> `11-graphs`. | Keep `/coding/heap-priority-queue/` contiguous with (or merged into) `/coding/07-heap/` after `05-linked-list` and without splitting `bfs-dfs` from `11-graphs`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/coding/16-matrices/` | beginner | beginner | Covers 1D-to-2D index math, basic in-place state encoding, and transpose-plus-reverse rotation on a 3x3 example without requiring prior site topics. |
| `/coding/17-union-find/` | intermediate | intermediate | Combines disjoint-set trees, path compression, union by rank, and graph-connectivity / entity-dedup applications; assumes tree/graph intuition. |
| `/coding/backtracking/` | intermediate | intermediate | Combines recursion, constraint pruning, 8 problem variants, complexity bounds, and pattern selection vs BFS, DP, and Greedy. |
| `/coding/bfs-dfs/` | intermediate | intermediate | Combines queues/stacks, graph modeling, visited-timing invariants, cycle detection, topological ordering, and BFS-vs-DFS trade-offs. |
| `/coding/binary-search/` | intermediate | intermediate | Focuses on monotonic-predicate proofs, rotated arrays, answer-space search, and boundary invariants (beyond basic lookup covered in `06-binary-search`). |
| `/coding/dynamic-programming/` | intermediate | intermediate | Combines state modeling, top-down vs bottom-up evaluation, state compression, and multi-dimensional recurrences; assumes recursion and complexity basics. |
| `/coding/greedy/` | intermediate | intermediate | Requires sorting and interval basics and teaches exchange, stays-ahead, and boundary proofs alongside DP-vs-greedy trade-offs. |
| `/coding/heap-priority-queue/` | intermediate | intermediate | Combines bounded size-k heaps, two-heap streaming medians, k-way merge, cooldown scheduling, lazy deletion, and sort-vs-heap trade-offs. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CODING-03-F01 | PENDING | |
| P1-CODING-03-F02 | PENDING | |
| P1-CODING-03-F03 | PENDING | |
| P1-CODING-03-F04 | PENDING | |
| P1-CODING-03-F05 | PENDING | |
| P1-CODING-03-F06 | PENDING | |
| P1-CODING-03-F07 | PENDING | |
| P1-CODING-03-F08 | PENDING | |
| P1-CODING-03-F09 | PENDING | |
| P1-CODING-03-F10 | PENDING | |
| P1-CODING-03-F11 | PENDING | |
| P1-CODING-03-F12 | PENDING | |
| P1-CODING-03-F13 | PENDING | |
| P1-CODING-03-F14 | PENDING | |
| P1-CODING-03-F15 | PENDING | |
| P1-CODING-03-F16 | PENDING | |
| P1-CODING-03-F17 | PENDING | |
| P1-CODING-03-F18 | PENDING | |
| P1-CODING-03-F19 | PENDING | |
| P1-CODING-03-F20 | PENDING | |
| P1-CODING-03-F21 | PENDING | |
| P1-CODING-03-F22 | PENDING | |
| P1-CODING-03-F23 | PENDING | |
| P1-CODING-03-F24 | PENDING | |
| P1-CODING-03-F25 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- Interactive UI controls not exercised: `Mark Complete` checkbox persistence, theme toggle, and header search dialog.
- Human visual review of rendered screenshots for the Mermaid diagrams on `/coding/16-matrices/` and `/coding/17-union-find/` (checked via DOM SVG dimensions, non-overlapping label bounding boxes, `<g>` element counts, and zero console/syntax errors).
- Content quality inside the off-site GitHub walkthrough files (`01-overview.md`..`08-*.md`), `PROBLEMS.md`, `solutions/coding-*.md`, and Java/Python source/test files beyond HTTP 200 verification and file counts.
