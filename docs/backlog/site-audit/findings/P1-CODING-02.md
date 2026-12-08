# P1-CODING-02 Findings

- Task ID: P1-CODING-02
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live site opened in headless Chromium at desktop width (`1440x900`) on 2026-12-09 (`/coding/` and all 8 pages `/coding/08-dfs/` through `/coding/15-prefix-sum/`), HTTP status checks across all 17 unique non-fragment `<main>` URLs via `urllib`, and comparison against `05-coding-problems/` source files and `apps/portal/src/content/` registry/ordering config.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CODING-02-F01 | `/coding/08-dfs/` | 2 Complete | P1 | Live article renders only `05-coding-problems/08-dfs/README.md` (`109` words); omits `05-coding-problems/08-dfs/PROBLEMS.md` (8 curated problems with hints, complexity, and 5 `problem-bank` links), `java/Solutions.java` (135 lines), `java/SolutionsTest.java` (56 lines), `python/solutions.py` (118 lines), `python/test_solutions.py` (52 lines), and any in-page link to companion reading notes `/coding/bfs-dfs/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/08-dfs/`, and add a direct link to `/coding/bfs-dfs/`. |
| P1-CODING-02-F02 | `/coding/08-dfs/` | 7 Tone | P2 | At `109` live words (one 3-sentence Theory paragraph, one 8-node generic binary tree diagram, and a 3-row table), the page reads like an unfinished outline with no recursive vs. iterative DFS templates, visited-set invariants, or complexity analysis. | Expand with recursive and iterative DFS templates, cycle/visited-state handling, complexity bounds, and a worked traversal trace. |
| P1-CODING-02-F03 | `/coding/08-dfs/`, `/coding/09-bfs/` | 5 Order | P1 | Live `/coding/` order places `/coding/08-dfs/` (`beginner`, index 9; `PREVIOUS 16 Matrices`, `NEXT 07 Heap`) six steps before `/coding/09-bfs/` (`intermediate`, index 14; `PREVIOUS Binary Search`, `NEXT BFS DFS`), separated by `07-heap`, `02-sliding-window`, `sliding-window`, and `binary-search`. | Keep traversal packs contiguous in prerequisite order (`bfs-dfs` -> `08-dfs` -> `09-bfs`) after `16-matrices` and before `07-heap` and `11-graphs`. |
| P1-CODING-02-F04 | `/coding/09-bfs/` | 2 Complete | P1 | Live article renders only `05-coding-problems/09-bfs/README.md` (`284` words); omits `05-coding-problems/09-bfs/PROBLEMS.md` (8 problems with hints, complexity, and 6 `problem-bank` links), `java/Solutions.java` (206 lines), `java/SolutionsTest.java` (96 lines), `python/solutions.py` (158 lines), `python/test_solutions.py` (94 lines), and an in-page link to `/coding/bfs-dfs/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/09-bfs/`, and link directly to `/coding/bfs-dfs/`. |
| P1-CODING-02-F05 | `/coding/10-backtracking/` | 2 Complete | P1 | Live article renders only `05-coding-problems/10-backtracking/README.md` (`167` words); omits `05-coding-problems/10-backtracking/PROBLEMS.md` (8 problems with hints, complexity, and 8 `problem-bank` links), `java/Solutions.java` (195 lines), `java/SolutionsTest.java` (48 lines), `python/solutions.py` (163 lines), `python/test_solutions.py` (58 lines), and an in-page link to `/coding/backtracking/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/10-backtracking/`, and link directly to `/coding/backtracking/`. |
| P1-CODING-02-F06 | `/coding/10-backtracking/` | 7 Tone | P2 | At `167` live words, the heading `Mermaid Diagram` exposes the diagram tool name to readers, Theory contains awkward phrasing (`(by time, here, is referred to the time elapsed till reaching any level of the search tree)`), and the lesson omits pruning rules, exponential complexity bounds, and a worked example. | Rename `Mermaid Diagram` to `Search Tree Visualization`, tighten the definition, and add pruning criteria and a worked state-space example. |
| P1-CODING-02-F07 | `/coding/10-backtracking/`, `/coding/11-graphs/` | 5 Order | P1 | Live `/coding/` order places `/coding/11-graphs/` (index 17; `PREVIOUS Heap Priority Queue`, `NEXT 10 Backtracking`) before `/coding/10-backtracking/` (index 18; `PREVIOUS 11 Graphs`, `NEXT Backtracking`). Backtracking builds on recursion/DFS (`08-dfs`) rather than graph algorithms (Topological Sort, Dijkstra, Bellman-Ford). | Sequence `backtracking` -> `10-backtracking` after `08-dfs`/`09-bfs` and before `11-graphs`. |
| P1-CODING-02-F08 | `/coding/11-graphs/` | 2 Complete | P1 | Live article renders only `05-coding-problems/11-graphs/README.md` (`118` words); omits `05-coding-problems/11-graphs/PROBLEMS.md` (7 problems with hints, complexity, and 5 `problem-bank` links), `java/Solutions.java` (203 lines), `java/SolutionsTest.java` (31 lines), `python/solutions.py` (153 lines), `python/test_solutions.py` (37 lines), and provides no templates or steps for Kahn's Topological Sort or Bellman-Ford despite naming both in Theory. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/11-graphs/`, and add algorithm templates and trade-offs for Topological Sort, Dijkstra, and Bellman-Ford. |
| P1-CODING-02-F09 | `/coding/11-graphs/` | 7 Tone | P2 | At `118` live words (one 2-sentence Theory paragraph, two minimal 4-node diagrams without step commentary, a 2-row table, and one cross-link), the page reads as a thin stub rather than an interview-ready lesson. | Expand with adjacency-list modeling, cycle detection vs. Kahn's ordering, shortest-path algorithm selection, and complexity tables. |
| P1-CODING-02-F10 | `/coding/12-dynamic-programming/` | 2 Complete | P1 | Live article renders only `05-coding-problems/12-dynamic-programming/README.md` (`471` words); omits `05-coding-problems/12-dynamic-programming/PROBLEMS.md` (8 curated problems with hints, complexity, and 8 `problem-bank` links), `java/Solutions.java` (127 lines), `java/SolutionsTest.java` (73 lines), `python/solutions.py` (93 lines), `python/test_solutions.py` (73 lines), and an in-page link to `/coding/dynamic-programming/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/12-dynamic-programming/`, and link directly to `/coding/dynamic-programming/`. |
| P1-CODING-02-F11 | `/coding/12-dynamic-programming/`, `/coding/13-greedy/` | 5 Order | P1 | Live `/coding/` order places `/coding/13-greedy/` (index 20; `PREVIOUS Backtracking`, `NEXT Greedy`) and `/coding/greedy/` (index 21) ahead of `/coding/12-dynamic-programming/` (index 22; `PREVIOUS Greedy`, `NEXT Dynamic Programming`), even though `13-greedy` compares against DP (`Greedy vs Dynamic Programming` table referencing overlapping subproblems and optimal substructure) and `05-coding-problems/README.md` places DP before Greedy. | Place `dynamic-programming` -> `12-dynamic-programming` before `greedy` -> `13-greedy`. |
| P1-CODING-02-F12 | `/coding/13-greedy/` | 2 Complete | P1 | Live article renders only `05-coding-problems/13-greedy/README.md` (`218` words); omits `05-coding-problems/13-greedy/PROBLEMS.md` (7 curated problems with hints, complexity, and 7 `problem-bank` links), `java/Solutions.java` (110 lines), `java/SolutionsTest.java` (70 lines), `python/solutions.py` (83 lines), `python/test_solutions.py` (82 lines), and an in-page link to `/coding/greedy/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/13-greedy/`, and link directly to `/coding/greedy/`. |
| P1-CODING-02-F13 | `/coding/13-greedy/` | 7 Tone | P1 | `System Design Relevance` lists `Minimum Coins` (`Allocating blocks to a file system`) as a greedy application without noting that greedy coin change fails for arbitrary denominations (where DP is required, as in `12-dynamic-programming/PROBLEMS.md`), and Theory mentions the `exchange argument` without demonstrating one. | Replace or qualify `Minimum Coins` (canonical denominations only vs. DP in general) and add a short worked exchange-argument proof. |
| P1-CODING-02-F14 | `/coding/14-trie/` | 1 Renders | P1 | In the right-hand `On This Page` table of contents sidebar, `Radix Trees & Array vs Map Nodes` renders as `Radix Trees &#x26; Array vs Map Nodes` (literal HTML entity) and generates anchor `#radix-trees-x26-array-vs-map-nodes`. | Decode HTML entities when extracting heading labels for the TOC sidebar and normalize `&` cleanly in heading anchor slugs. |
| P1-CODING-02-F15 | `/coding/14-trie/` | 1 Renders | P2 | In the Mermaid trie diagram (`05-coding-problems/14-trie/README.md`), node `A2(((a)))` on the `bat` branch has a triple-parenthesis double border (marking `ba` as terminal), whereas the caption states `*Nodes with double borders denote terminal states (e.g., apple, bat).*` | Change `A2(((a)))` to `A2((a))` so only `e` (`apple`) and `t` (`bat`) have terminal double borders, or list `ba` in the caption. |
| P1-CODING-02-F16 | `/coding/14-trie/` | 2 Complete | P1 | Live article renders only `05-coding-problems/14-trie/README.md` (`444` words); omits `05-coding-problems/14-trie/PROBLEMS.md` (6 curated problems with hints, complexity, and 2 `problem-bank` links), `java/Solutions.java` (237 lines), `java/SolutionsTest.java` (123 lines), `python/solutions.py` (210 lines), `python/test_solutions.py` (85 lines), and an in-page link to `/coding/trie/`. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/14-trie/`, and link directly to `/coding/trie/`. |
| P1-CODING-02-F17 | `/coding/15-prefix-sum/` | 2 Complete | P1 | Live article renders only `05-coding-problems/15-prefix-sum/README.md` (`320` words); omits `05-coding-problems/15-prefix-sum/PROBLEMS.md` (6 curated problems with hints, complexity, and 1 `problem-bank` link), `java/Solutions.java` (117 lines), `java/SolutionsTest.java` (105 lines), `python/solutions.py` (85 lines), and `python/test_solutions.py` (67 lines). Theory also mentions combining prefix sums with Hash Maps, 2D grids, and difference arrays without providing formulas or worked examples for any of those three. | Render `PROBLEMS.md` and Java/Python code inline on `/coding/15-prefix-sum/`, and add worked examples/formulas for prefix-sum + HashMap, 2D prefix sums, and difference arrays. |
| P1-CODING-02-F18 | `/coding/15-prefix-sum/` | 7 Tone | P2 | Heading `Architecture Diagram (Mermaid)` mislabels an array prefix-sum computation flowchart as an architecture diagram and exposes `(Mermaid)` in reader-facing copy. | Rename the heading to `Prefix Sum Query Flow` or `Visualizing Range Queries`. |
| P1-CODING-02-F19 | `/coding/09-bfs/`, `/coding/10-backtracking/`, `/coding/12-dynamic-programming/`, `/coding/13-greedy/`, `/coding/14-trie/` | 5 Order | P2 | In `CODING_TOPIC_ORDER` and live `PREVIOUS`/`NEXT` navigation, each numbered code-track pack precedes its un-numbered reading-notes page (`09-bfs` -> `bfs-dfs`, `10-backtracking` -> `backtracking`, `12-dynamic-programming` -> `dynamic-programming`, `13-greedy` -> `greedy`, `14-trie` -> `trie`), contradicting `/coding/` guidance that *"most people read the notes, then do the matching code track."* | Order each reading-notes page immediately before its matching numbered code-track pack (or combine them into one page per pattern). |

## Level proposals

Note: The `P1-CODING-02` task prompt table (from the 2026-12-04 baseline) listed all 8 pages as `intermediate`, whereas the live site on 2026-12-09 already displays `beginner` on `/coding/08-dfs/` and `/coding/15-prefix-sum/` (`apps/portal/src/content/unit-levels.ts`). `Level now` below reflects what is live on 2026-12-09.

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/coding/08-dfs/` | beginner | beginner | Defines DFS from scratch using recursion/stack and one call-tree diagram with no site prerequisites or worked interview problems. |
| `/coding/09-bfs/` | intermediate | intermediate | Builds on queue/tree/graph basics to combine single-source and multi-source BFS (`d=0` queue multiplexing) across 5 standard interview variants. |
| `/coding/10-backtracking/` | intermediate | intermediate | Assumes recursion and DFS (`08-dfs`) and introduces the Choose-Explore-Unchoose incremental search-tree pattern. |
| `/coding/11-graphs/` | intermediate | intermediate | Assumes DFS (`08-dfs`), BFS (`09-bfs`), and priority queues (`07-heap`) for Topological Sort (Kahn's), Dijkstra's, and Bellman-Ford. |
| `/coding/12-dynamic-programming/` | intermediate | intermediate | Assumes recursion and complexity analysis; covers overlapping subproblems, memoization vs. tabulation trade-offs, space optimization, and a Coin Change DP table trace. |
| `/coding/13-greedy/` | intermediate | intermediate | Assumes interval/DP concepts (`03-intervals`, `12-dynamic-programming`); introduces exchange-argument reasoning and Greedy vs. DP trade-offs. |
| `/coding/14-trie/` | intermediate | intermediate | Assumes trees, hash maps, and DFS (`08-dfs`); covers Radix Trees, Array vs. Map node trade-offs, and 7 trie problem variants. |
| `/coding/15-prefix-sum/` | beginner | beginner | Defines 1D cumulative sum arrays with a 5-element trace table and diagram, assuming only basic array indexing. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CODING-02-F01 | PENDING | |
| P1-CODING-02-F02 | PENDING | |
| P1-CODING-02-F03 | PENDING | |
| P1-CODING-02-F04 | PENDING | |
| P1-CODING-02-F05 | PENDING | |
| P1-CODING-02-F06 | PENDING | |
| P1-CODING-02-F07 | PENDING | |
| P1-CODING-02-F08 | PENDING | |
| P1-CODING-02-F09 | PENDING | |
| P1-CODING-02-F10 | PENDING | |
| P1-CODING-02-F11 | PENDING | |
| P1-CODING-02-F12 | PENDING | |
| P1-CODING-02-F13 | PENDING | |
| P1-CODING-02-F14 | PENDING | |
| P1-CODING-02-F15 | PENDING | |
| P1-CODING-02-F16 | PENDING | |
| P1-CODING-02-F17 | PENDING | |
| P1-CODING-02-F18 | PENDING | |
| P1-CODING-02-F19 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- Interactive UI controls not exercised: `Mark Complete` checkbox persistence, theme toggle, header search dialog, and in-page `#` heading anchor scrolling behavior.
- Pixel-by-pixel visual inspection of rendered Mermaid SVGs by a human eye (verified via DOM bounding boxes, `<g>` counts, absence of `article` horizontal clipping, and zero Mermaid syntax/parse error messages).
- Pages outside the 8 assigned routes beyond verifying HTTP 200 targets of `PREVIOUS`/`NEXT` and cross-links (`/coding/` was inspected for list ordering only; reading-notes pages such as `/coding/bfs-dfs/` and `/coding/trie/` were not audited for Checks 1–7).
