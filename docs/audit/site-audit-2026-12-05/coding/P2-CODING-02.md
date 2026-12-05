# P2-CODING-02 Findings

- Task ID: P2-CODING-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-02.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 444fafb0). No external links were flagged in this task, so none were fetched. No interactive browser or viewport measurement was used.

## Finding check

Verdict tally: 20 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 20 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CODING-02-F01 | CONFIRMED | All 8 READMEs open with a `# ...` h1 on line 1 (`08-dfs`: `# Pattern 08: Depth-First Search (DFS)`, `09-bfs`: `# Pattern 09: Breadth-First Search`, `10-backtracking`: `# Backtracking`, `11-graphs`: `# Pattern: Graphs`, `12-dynamic-programming`: `# Dynamic Programming Theory`, `13-greedy`: `# Pattern 13: Greedy`, `14-trie`: `# Trie Pattern Pack`, `15-prefix-sum`: `# Pattern 15: Prefix Sum`); `ContentArticlePage.tsx` line 66 renders the wrapper `<h1>` and `slugToTitle` (`utils.ts` lines 2-7) produces `08 Dfs`-style titles. |
| P1-CODING-02-F02 | CONFIRMED | `05-coding-problems/09-bfs/README.md` line 11 contains raw `$d=0$` and `$d=1$`; `apps/portal/src/content/loader.ts` lines 181-196 configure no math plugin. |
| P1-CODING-02-F03 | CONFIRMED | `05-coding-problems/12-dynamic-programming/README.md` line 17 has `$dp[i]$`, `$dp[i-1]$`, `$dp[i-2]$`, `$O(N)$`, `$O(N^2)$`, `$O(1)$ and line 48 has five `$\infty$` table cells. |
| P1-CODING-02-F04 | CONFIRMED | `05-coding-problems/13-greedy/README.md` line 11 has raw `$O(N)$`, `$O(N \log N)$`, `$O(N^2)$` in the Greedy vs DP table. |
| P1-CODING-02-F05 | CONFIRMED | `[topic]/page.tsx` lines 46-66 load only `README.md`; `05-coding-problems/08-dfs/` also holds `PROBLEMS.md` (62 lines), `java/Solutions.java`, `java/SolutionsTest.java`, `python/solutions.py`, `python/test_solutions.py`. The mislink is real: `08-dfs/PROBLEMS.md` line 22 links the "Path Sum" problem to `../problem-bank/lc-0064-minimum-path-sum/README.md` while `problem-bank/lc-0112-path-sum/` exists. |
| P1-CODING-02-F06 | CONFIRMED | `05-coding-problems/09-bfs/` holds `PROBLEMS.md` (125 lines) plus 4 Java/Python files, none rendered by the `[topic]` route. |
| P1-CODING-02-F07 | CONFIRMED | `05-coding-problems/10-backtracking/` holds `PROBLEMS.md` plus 4 Java/Python files, none rendered. |
| P1-CODING-02-F08 | CONFIRMED | `05-coding-problems/11-graphs/README.md` is 36 lines and the folder's `PROBLEMS.md` (83 lines) plus 4 code files are not rendered; grep of the README shows no topological-sort, Bellman-Ford or MST sections. |
| P1-CODING-02-F09 | CONFIRMED | `05-coding-problems/12-dynamic-programming/` holds `PROBLEMS.md` (127 lines) plus 4 code files, none rendered. |
| P1-CODING-02-F10 | CONFIRMED | `05-coding-problems/13-greedy/` holds `PROBLEMS.md` (78 lines) plus 4 code files, none rendered. |
| P1-CODING-02-F11 | CONFIRMED | `05-coding-problems/14-trie/` holds `PROBLEMS.md` (81 lines) plus 4 code files, none rendered. |
| P1-CODING-02-F12 | CONFIRMED | `05-coding-problems/15-prefix-sum/` holds `PROBLEMS.md` (62 lines) plus 4 code files, none rendered. |
| P1-CODING-02-F13 | CONFIRMED | `registry.ts` line 363 hardcodes `difficulty: "intermediate"`; the 08-dfs README (about 133 words rendered) introduces one traversal idea with no named site prerequisites. |
| P1-CODING-02-F14 | CONFIRMED | Same hardcode; `05-coding-problems/README.md` line 83 lists Prefix Sum under Week 1 (Foundation). |
| P1-CODING-02-F15 | CONFIRMED | `registry.ts` line 354 orders by directory name, so `15-prefix-sum` sits 15th, after `12-dynamic-programming`, `13-greedy` and `14-trie`. |
| P1-CODING-02-F16 | CONFIRMED | Alphabetical order places `08-dfs` after `07-heap` and `10-backtracking` between `09-bfs` and `11-graphs`. |
| P1-CODING-02-F17 | CONFIRMED | `05-coding-problems/08-dfs/README.md` line 6 is `### Recursion-Tree Mermaid` and lines 13-15 label leaf nodes `((Done))`. |
| P1-CODING-02-F18 | CONFIRMED | `05-coding-problems/10-backtracking/README.md` line 12 is `### Mermaid Diagram`, lines 3 and 27 are emoji headings (`## 📖 Theory`, `## 🧭 System Design Relevance`), and line 4 contains the quoted boilerplate aside verbatim. |
| P1-CODING-02-F19 | CONFIRMED | `05-coding-problems/11-graphs/README.md` lines 17-27 present `### Dijkstra Step` with a one-sentence mention of non-negative weights and no explanation of relaxation or priority-queue use; line 35 is `## 🔗 Cross-links`. |
| P1-CODING-02-F20 | CONFIRMED | `05-coding-problems/15-prefix-sum/README.md` line 24 is `## Architecture Diagram (Mermaid)` above a 4-element array diagram, and line 5 opens with "a powerful technique". |

## New findings

None beyond the Phase 1 list for these 8 pages. The defect classes I checked independently (duplicate h1, raw LaTeX, omitted folder files, ordering, tone) were already on the P1 list.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CODING-02-F01 | All 8 pages | P1 | `apps/portal/src/content/registry.ts` (display titles) and `ContentArticlePage.tsx` / Markdown h1 handling |
| P1-CODING-02-F02 | `/coding/09-bfs/` | P1 | `05-coding-problems/09-bfs/README.md` line 11 or `apps/portal/src/content/loader.ts` (math support) |
| P1-CODING-02-F03 | `/coding/12-dynamic-programming/` | P1 | `05-coding-problems/12-dynamic-programming/README.md` lines 17, 48 or loader math support |
| P1-CODING-02-F04 | `/coding/13-greedy/` | P1 | `05-coding-problems/13-greedy/README.md` line 11 or loader math support |
| P1-CODING-02-F05 | `/coding/08-dfs/` | P1 | `apps/portal/src/app/coding/[topic]/page.tsx` plus `05-coding-problems/08-dfs/PROBLEMS.md` line 22 (mislink) |
| P1-CODING-02-F06 | `/coding/09-bfs/` | P1 | `[topic]/page.tsx` (render PROBLEMS.md and code) |
| P1-CODING-02-F07 | `/coding/10-backtracking/` | P1 | `[topic]/page.tsx` |
| P1-CODING-02-F08 | `/coding/11-graphs/` | P1 | `[topic]/page.tsx` plus `11-graphs/README.md` expansion |
| P1-CODING-02-F09 | `/coding/12-dynamic-programming/` | P1 | `[topic]/page.tsx` |
| P1-CODING-02-F10 | `/coding/13-greedy/` | P1 | `[topic]/page.tsx` |
| P1-CODING-02-F11 | `/coding/14-trie/` | P1 | `[topic]/page.tsx` |
| P1-CODING-02-F12 | `/coding/15-prefix-sum/` | P1 | `[topic]/page.tsx` |
| P1-CODING-02-F13 | `/coding/08-dfs/` | P1 | `apps/portal/src/content/registry.ts` (per-topic level) |
| P1-CODING-02-F14 | `/coding/15-prefix-sum/` | P1 | `apps/portal/src/content/registry.ts` (per-topic level) |
| P1-CODING-02-F15 | `/coding/15-prefix-sum/` | P1 | `apps/portal/src/content/registry.ts` (explicit ordering) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/coding/08-dfs/` | intermediate | beginner | beginner (one traversal idea, no site prerequisites on the rendered page) | Yes |
| `/coding/09-bfs/` | intermediate | intermediate | intermediate (multi-source BFS and shortest-path patterns) | Yes |
| `/coding/10-backtracking/` | intermediate | intermediate | intermediate (builds on DFS recursion with pruning) | Yes |
| `/coding/11-graphs/` | intermediate | intermediate | intermediate (combines DFS, BFS, topological sort, weighted paths) | Yes |
| `/coding/12-dynamic-programming/` | intermediate | intermediate | intermediate (memoization vs tabulation trade-offs) | Yes |
| `/coding/13-greedy/` | intermediate | intermediate | intermediate (exchange argument, DP contrast) | Yes |
| `/coding/14-trie/` | intermediate | intermediate | intermediate (implementation trade-offs, DFS pruning variants) | Yes |
| `/coding/15-prefix-sum/` | intermediate | beginner | beginner (one cumulative-sum idea; Week 1 per `05-coding-problems/README.md` line 83) | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts and `words_in_main` are confirmed from source and corroborating file sizes, not re-measured on the rendered site.
- Correctness of the unrendered `PROBLEMS.md`, Java and Python files (presence and line counts verified; code not audited or run, matching Phase 1's scope).
- Mermaid SVG visual legibility, dark mode, and interactive UI.
- Un-numbered reading-notes pages (`/coding/bfs-dfs/`, `/coding/backtracking/`, etc.), which are outside this task's 8 pages.
