# P2-CODING-03 Findings

- Task ID: P2-CODING-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-03.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit f5fea720). No external links were flagged in this task, so none were fetched. No interactive browser or viewport measurement was used.

## Finding check

Verdict tally: 23 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 23 findings in all. Counts such as `h1_count` and `words_in_main` come from the Phase 1 crawl and are corroborated by source, not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CODING-03-F01 | CONFIRMED | `ContentArticlePage.tsx` line 66 renders the wrapper `<h1>`. `apps/portal/src/app/coding/[topic]/page.tsx` renders the README as is. All 8 READMEs open with a `# ` heading on line 1 (`# Pattern 16: Matrices`, `# Pattern 17: Union-Find (Disjoint Set)`, `# Backtracking Pattern Pack`, `# BFS / DFS Pattern Pack`, `# 🔎 Binary Search Pattern Pack`, `# Dynamic Programming Pattern Pack`, `# Greedy Pattern Pack`, `# Heap / Priority Queue Pattern Pack`). |
| P1-CODING-03-F02 | CONFIRMED | `registry.ts` line 361 sets `title: slugToTitle(topic)`, which gives `Bfs Dfs` for `bfs-dfs`. `interviews.ts` lines 21-25 already hold an override map (`"bfs-dfs": "BFS/DFS"`, `"heap-priority-queue": "Heap / Priority Queue"`), so the coding route lacks the same fix. |
| P1-CODING-03-F03 | CONFIRMED | `16-matrices/` holds `README.md` (238 words in source), `PROBLEMS.md` (586 words), and 4 code files (`python/solutions.py` 141 lines, `python/test_solutions.py` 153, `java/Solutions.java` 197, `java/SolutionsTest.java` 157). The `[topic]` route loads only the README. `PROBLEMS.md` links 6 `problem-bank/` entries (for example `lc-0054-spiral-matrix`). |
| P1-CODING-03-F04 | CONFIRMED | `17-union-find/` holds `README.md` (182 words in source), `PROBLEMS.md` (404 words), and 4 code files (110, 91, 166, 88 lines). Only the README is loaded. An unnumbered `union-find/` folder also exists under `05-coding-problems/`. |
| P1-CODING-03-F05 | CONFIRMED | `backtracking/` holds 8 Problem Track files (`01-overview.md` to `08-sudoku-solver.md`, 4,424 words by `wc -w`). README lines 93-100 link them as `./01-overview.md` and so on. `resource-links.ts` lines 269-279 (the `05-coding-problems` branch) returns `null` for a 3-segment path that is not `README`, so the links go to GitHub. |
| P1-CODING-03-F06 | CONFIRMED | `bfs-dfs/` has 8 Problem Track files (4,099 words by `wc -w`), linked the same way. |
| P1-CODING-03-F07 | CONFIRMED | `binary-search/` has 8 Problem Track files (3,360 words by `wc -w`), linked the same way. |
| P1-CODING-03-F08 | CONFIRMED | `dynamic-programming/` has 8 Problem Track files (3,776 words by `wc -w`), linked the same way. |
| P1-CODING-03-F09 | CONFIRMED | `greedy/` has 8 Problem Track files (4,519 words by `wc -w`), linked the same way. |
| P1-CODING-03-F10 | CONFIRMED | `heap-priority-queue/` has 8 Problem Track files (4,925 words by `wc -w`), linked the same way. |
| P1-CODING-03-F11 | CONFIRMED | Each of the 6 pack READMEs has a `../../flashcards/<topic>.md` link and a `../../solutions/coding-<topic>.md` link (backtracking README lines 108-109). `resource-links.ts` ends its `flashcards` branch with `return null`. `[topic]/page.tsx` calls `renderPortalMarkdown(raw, topic.markdownFile, topic.href)` with no `solutionEntries`. The portal does have `app/flashcards/[deck]/page.tsx`. I did not trace the `solutions` route branch beyond that omission. |
| P1-CODING-03-F12 | CONFIRMED | `backtracking`, `bfs-dfs`, `dynamic-programming`, `greedy` and `heap-priority-queue` READMEs each contain one `PATTERN-SD-MAP` link; `binary-search`, `16-matrices` and `17-union-find` have none, matching Phase 1's list of 5. `SECTION_DOC_SEGMENT` (`resource-links.ts` line 21) matches `PATTERN-SD-MAP`, so it maps to `/coding`. `coding/page.tsx` loads only `05-coding-problems/README.md`. |
| P1-CODING-03-F13 | CONFIRMED | `registry.ts` line 363 hardcodes `difficulty: "intermediate"`. `05-coding-problems/README.md` line 83 lists Matrix under Week 1 (Foundation). The README has theory bullets and a 3x3 example only (lines 5-9 are index math, in-place encoding, rotation). |
| P1-CODING-03-F14 | CONFIRMED | `interviews.ts` lines 29-32 set `"dynamic-programming": "advanced"` for the interview pack, while `registry.ts` line 363 gives `intermediate` to the coding page. Whether the gap is a defect or intended is a content decision; the mismatch itself is real. |
| P1-CODING-03-F15 | CONFIRMED | `registry.ts` line 354 lists directories in name order (`loader.ts` line 86 sorts). `16-matrices` follows `15-prefix-sum` and comes after `12-dynamic-programming`, `13-greedy` and `14-trie`. |
| P1-CODING-03-F16 | CONFIRMED | Directory order is `16-matrices`, `17-union-find`, `backtracking`, then `bfs-dfs`, `binary-search`, `dynamic-programming`, `greedy`, `heap-priority-queue`, `sliding-window`, `trie`, `two-pointers`, `union-find`. `union-find` is the 27th entry. |
| P1-CODING-03-F17 | CONFIRMED | `backtracking` sits after `17-union-find` and before `bfs-dfs` and `binary-search`; `10-backtracking` also exists. |
| P1-CODING-03-F18 | CONFIRMED | `bfs-dfs` sits between `backtracking` and `binary-search`; `08-dfs` and `09-bfs` exist separately. |
| P1-CODING-03-F19 | CONFIRMED | `binary-search` is 5th in the unnumbered group, after `backtracking` and `bfs-dfs`; `06-binary-search` exists. |
| P1-CODING-03-F20 | CONFIRMED | `dynamic-programming` precedes `greedy`, `heap-priority-queue`, `sliding-window` and `two-pointers`; `12-dynamic-programming` exists. |
| P1-CODING-03-F21 | CONFIRMED | `greedy` follows `dynamic-programming`; `13-greedy` exists. |
| P1-CODING-03-F22 | CONFIRMED | `heap-priority-queue` follows `greedy` and precedes `sliding-window`; `07-heap` exists. |
| P1-CODING-03-F23 | CONFIRMED | In `binary-search/README.md` all 8 headings contain non-ASCII emoji (lines 1, 7, 21, 42, 54, 67, 80, 93). The other 5 packs have none (script check: 0 emoji headings of 10 each for `backtracking`, `bfs-dfs`, `dynamic-programming`, `greedy`, `heap-priority-queue`). |

## New findings

None beyond the Phase 1 list for these 8 pages. The recommended orderings in F15-F22 are Phase 1 opinions about prerequisite order; this pass confirms the current order and the duplicate folders, not which new order is best.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CODING-03-F01 | 8 pages | P1 | `ContentArticlePage.tsx` / Markdown h1 handling |
| P1-CODING-03-F02 | `/coding/bfs-dfs/` | P2 | `apps/portal/src/content/registry.ts` (title overrides) |
| P1-CODING-03-F03 | `/coding/16-matrices/` | P1 | `[topic]/page.tsx` |
| P1-CODING-03-F04 | `/coding/17-union-find/` | P1 | `[topic]/page.tsx`, `registry.ts` |
| P1-CODING-03-F05 to F10 | 6 pattern packs | P1 | `[topic]/page.tsx`, `resource-links.ts` |
| P1-CODING-03-F11 | 6 pattern packs | P1 | `resource-links.ts`, `[topic]/page.tsx` |
| P1-CODING-03-F12 | 5 pattern packs | P1 | `apps/portal/src/app/coding/page.tsx`, `resource-links.ts` |
| P1-CODING-03-F13 | `/coding/16-matrices/` | P1 | `registry.ts` (per-topic level) |
| P1-CODING-03-F14 | `/coding/dynamic-programming/` | P2 | `registry.ts`, `interviews.ts` |
| P1-CODING-03-F15 to F22 | 8 pages | P1 | `registry.ts` (explicit ordering) |
| P1-CODING-03-F23 | `/coding/binary-search/` | P2 | `05-coding-problems/binary-search/README.md` headings |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/coding/16-matrices/` | intermediate | beginner | beginner (index math and one rotation example; Week 1 per `05-coding-problems/README.md` line 83) | Yes |
| `/coding/17-union-find/` | intermediate | intermediate | intermediate | Yes |
| `/coding/backtracking/` | intermediate | intermediate | intermediate | Yes |
| `/coding/bfs-dfs/` | intermediate | intermediate | intermediate | Yes |
| `/coding/binary-search/` | intermediate | intermediate | intermediate | Yes |
| `/coding/dynamic-programming/` | intermediate | intermediate | intermediate (the `advanced` label in `interviews.ts` applies to the timed drill) | Yes |
| `/coding/greedy/` | intermediate | intermediate | intermediate | Yes |
| `/coding/heap-priority-queue/` | intermediate | intermediate | intermediate | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts, `words_in_main` and link counts are confirmed from source, not re-measured on the rendered site.
- Correctness of the unrendered `PROBLEMS.md`, Problem Track, Java and Python files (presence, size and links verified; content not audited or run).
- The 60 `github.com` link targets and the portal routes they could map to were not fetched.
- Mermaid SVG legibility, dark mode, and interactive UI.
