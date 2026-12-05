# P2-CODING-01 Findings

- Task ID: P2-CODING-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-01.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 5b219222). No external links were flagged in this task, so none were fetched. No interactive browser or viewport measurement was used.

## Finding check

Verdict tally: 33 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 33 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CODING-01-F01 | CONFIRMED | `apps/portal/src/app/coding/page.tsx` renders `PageHeader` (`<h1>` at `PageHeader.tsx` line 9) and then embeds `05-coding-problems/README.md`, whose line 1 is `# 💻 Coding Problems`. The two h1s also use different names (`🔁 Coding Patterns` vs `💻 Coding Problems`). |
| P1-CODING-01-F02 | CONFIRMED | `apps/portal/src/app/coding/page.tsx` contains no `metadata` or `generateMetadata` export (grep count 0); `layout.tsx` line 22 supplies `SITE_TITLE`. |
| P1-CODING-01-F03 | CONFIRMED | `05-coding-problems/README.md` lines 92 and 95 link `./TOP-20.md` and `./PATTERN-SD-MAP.md`; `apps/portal/src/content/resource-links.ts` line 21 (`SECTION_DOC_SEGMENT = /^[A-Z0-9][A-Z0-9-]*$/`) matches both names and line 273 maps them to `"/coding"`, a self-loop. |
| P1-CODING-01-F04 | CONFIRMED | `05-coding-problems/README.md` marks Tree, Hash Map and Math/Geometry as having no dedicated folder (lines 21, 24, 26) and line 85 lists them under "Coming Soon"; lines 39-55 promise `PROBLEMS.md`, `java/`, `python/` per folder, which the `[topic]` route never renders (see F10). |
| P1-CODING-01-F05 | CONFIRMED | `apps/portal/src/content/registry.ts` line 363 hardcodes `difficulty: "intermediate"` for every coding topic; `05-coding-problems/01-two-pointers/README.md` line 3 carries `difficulty: 1` frontmatter. |
| P1-CODING-01-F06 | CONFIRMED | `registry.ts` lines 354-370 iterates `listDirs("05-coding-problems")` (alphabetical, `loader.ts` line 86) and excludes only `problem-bank` and `collections` (`coding-policy.ts` lines 1-4); the tree holds 17 numbered folders plus 10 un-numbered reading-notes folders (backtracking, bfs-dfs, binary-search, dynamic-programming, greedy, heap-priority-queue, sliding-window, trie, two-pointers, union-find), listed flat. |
| P1-CODING-01-F07 | CONFIRMED | `PrevNext.tsx` lines 101-104 return `null` when no `contentId` is passed; the index page passes none. |
| P1-CODING-01-F08 | CONFIRMED | `05-coding-problems/01-two-pointers/README.md` line 11 contains raw `$O(N^2)$`, `$O(N)$`, `$O(1)$`; `apps/portal/src/content/loader.ts` lines 181-196 configure no math plugin. |
| P1-CODING-01-F09 | CONFIRMED | `05-coding-problems/01-two-pointers/README.md` line 7 is `# Two Pointers Theory`; `ContentArticlePage.tsx` line 66 adds the wrapper h1. |
| P1-CODING-01-F10 | CONFIRMED | `apps/portal/src/app/coding/[topic]/page.tsx` lines 46-66 load only `topic.markdownFile`; `05-coding-problems/01-two-pointers/` also holds `PROBLEMS.md`, `java/Solutions.java`, `java/SolutionsTest.java`, `python/solutions.py`, `python/test_solutions.py` (verified by directory listing). |
| P1-CODING-01-F11 | CONFIRMED | `05-coding-problems/01-two-pointers/README.md` is 41 lines with one definition paragraph, one flowchart and one small table; no worked example or code. |
| P1-CODING-01-F12 | CONFIRMED | `05-coding-problems/02-sliding-window/README.md` line 9 is `# 🪟 Sliding Window Pattern Pack`; second h1 from the wrapper. |
| P1-CODING-01-F13 | CONFIRMED | `[topic]/page.tsx` lines 57-60 call `renderPortalMarkdown(raw, topic.markdownFile, topic.href)` with no `solutionEntries` option; `resource-links.ts` lines 341-343 return `null` for `flashcards/`, which falls through to the GitHub rewrite at lines 401-405. |
| P1-CODING-01-F14 | CONFIRMED | `05-coding-problems/03-intervals/README.md` line 1 is `# Pattern 03: Intervals`; second h1 from the wrapper. |
| P1-CODING-01-F15 | CONFIRMED | `05-coding-problems/03-intervals/README.md` is 28 lines (about 185 words including Markdown syntax by `wc -w`, corroborating the crawl's 182); the folder's `PROBLEMS.md` and 4 code files are not rendered. |
| P1-CODING-01-F16 | CONFIRMED | `registry.ts` line 354 orders alphabetically, placing `03-intervals` 3rd; `05-coding-problems/README.md` line 83 puts Prefix Sum, Binary Search, Linked List and Stack in Week 1 alongside/before Intervals. |
| P1-CODING-01-F17 | CONFIRMED | The 03-intervals README (lines 1-28) has one paragraph, one Gantt diagram and one 3-row table; no templates or worked examples. |
| P1-CODING-01-F18 | CONFIRMED | `05-coding-problems/04-stacks/README.md` lines 11-22: the `sequenceDiagram` trace for `[2, 1, 5, 6, 2, 3]` ends at `Push 2 (pop 6: area=6*1, pop 5: area=5*2)` and never processes element `3` or the end-of-array pops. |
| P1-CODING-01-F19 | CONFIRMED | `05-coding-problems/04-stacks/README.md` line 1 is `# 🥞 Stacks & Monotonic Stack`; second h1 from the wrapper. |
| P1-CODING-01-F20 | CONFIRMED | `05-coding-problems/04-stacks/README.md` is 34 lines (about 160 words by `wc -w`, corroborating the crawl's 147); `PROBLEMS.md` and code files not rendered. |
| P1-CODING-01-F21 | CONFIRMED | The 04-stacks README is a 1-sentence overview, the incomplete trace (F18) and a 3-row table. |
| P1-CODING-01-F22 | CONFIRMED | `05-coding-problems/05-linked-list/README.md` line 1 is `# Pattern 05: Linked List`; second h1 from the wrapper. |
| P1-CODING-01-F23 | CONFIRMED | `05-coding-problems/05-linked-list/README.md` is 17 lines (about 92 words by `wc -w`, corroborating the crawl's 88); `PROBLEMS.md` and code files not rendered. |
| P1-CODING-01-F24 | CONFIRMED | Alphabetical ordering places `05-linked-list` 5th, after `03-intervals` and `04-stacks` (`registry.ts` line 354, `loader.ts` line 86). |
| P1-CODING-01-F25 | CONFIRMED | The 05-linked-list README (lines 1-17) holds 2 sentences, a 4-node diagram and 1 table row. |
| P1-CODING-01-F26 | CONFIRMED | `05-coding-problems/06-binary-search/README.md` line 1 is `# 🔎 Binary Search Pattern Pack`; second h1 from the wrapper. |
| P1-CODING-01-F27 | CONFIRMED | `05-coding-problems/06-binary-search/README.md` is 26 lines (about 136 words by `wc -w`, corroborating the crawl's 133); `PROBLEMS.md` and code files not rendered. |
| P1-CODING-01-F28 | CONFIRMED | Alphabetical ordering places `06-binary-search` 6th; `05-coding-problems/README.md` line 12 ranks Binary Search 3rd in the practice order. |
| P1-CODING-01-F29 | CONFIRMED | The 06-binary-search README (lines 1-26) ends in a 1-row table; no boundary templates or worked examples. |
| P1-CODING-01-F30 | CONFIRMED | `05-coding-problems/07-heap/README.md` line 1 is `# Pattern: Heap / Priority Queue`; second h1 from the wrapper. |
| P1-CODING-01-F31 | CONFIRMED | `05-coding-problems/07-heap/README.md` is 27 lines; `PROBLEMS.md` and code files not rendered. |
| P1-CODING-01-F32 | CONFIRMED | Alphabetical ordering places `07-heap` 7th, before `08-dfs`, `09-bfs`, `15-prefix-sum` and `16-matrices`; `05-coding-problems/README.md` line 84 classifies Heap/Priority Queue as Week 2. |
| P1-CODING-01-F33 | CONFIRMED | `slugToTitle("08-dfs")` yields `08 Dfs` (`apps/portal/src/lib/utils.ts` lines 2-7); the `[topic]` route passes only `markdownFile`, so numbered pages never reference their reading-notes siblings. |

## New findings

None beyond the Phase 1 list for these 8 pages. The defect classes I checked independently (duplicate h1, omitted folder files, link rewriting, ordering, thin stubs) were already on the P1 list.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CODING-01-F01 | `/coding/` | P1 | `apps/portal/src/app/coding/page.tsx` (single h1) |
| P1-CODING-01-F03 | `/coding/` | P1 | `apps/portal/src/content/resource-links.ts` (TOP-20/PATTERN-SD-MAP routing) |
| P1-CODING-01-F04 | `/coding/` | P1 | `apps/portal/src/app/coding/[topic]/page.tsx` plus registry/support-doc routing |
| P1-CODING-01-F06 | `/coding/` | P1 | `apps/portal/src/content/registry.ts` (grouping and ordering) |
| P1-CODING-01-F08 | `/coding/01-two-pointers/` | P1 | `05-coding-problems/01-two-pointers/README.md` line 11 or `apps/portal/src/content/loader.ts` (math support) |
| P1-CODING-01-F10 | `/coding/01-two-pointers/` | P1 | `apps/portal/src/app/coding/[topic]/page.tsx` (render PROBLEMS.md and code) |
| P1-CODING-01-F13 | `/coding/02-sliding-window/` | P1 | `apps/portal/src/app/coding/[topic]/page.tsx` (`solutionEntries`) and `resource-links.ts` (`flashcards/` route) |
| P1-CODING-01-F15 | `/coding/03-intervals/` | P1 | `[topic]/page.tsx` plus content expansion |
| P1-CODING-01-F18 | `/coding/04-stacks/` | P1 | `05-coding-problems/04-stacks/README.md` lines 11-22 (complete the trace) |
| P1-CODING-01-F20 | `/coding/04-stacks/` | P1 | `[topic]/page.tsx` plus content expansion |
| P1-CODING-01-F23 | `/coding/05-linked-list/` | P1 | `[topic]/page.tsx` plus content expansion |
| P1-CODING-01-F25 | `/coding/05-linked-list/` | P1 | `05-coding-problems/05-linked-list/README.md` (stub) |
| P1-CODING-01-F27 | `/coding/06-binary-search/` | P1 | `[topic]/page.tsx` plus content expansion |
| P1-CODING-01-F31 | `/coding/07-heap/` | P1 | `[topic]/page.tsx` plus content expansion |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/coding/` | intermediate | beginner | none (section index; per-topic cards should carry levels, matching the P2 case-studies position) | No |
| `/coding/01-two-pointers/` | intermediate | beginner | beginner (one technique, language basics only, `difficulty: 1` frontmatter) | Yes |
| `/coding/02-sliding-window/` | intermediate | intermediate | intermediate (worked problem, trade-offs, named prerequisite) | Yes |
| `/coding/03-intervals/` | intermediate | beginner | beginner as rendered (definition only; rises once PROBLEMS.md is surfaced) | Yes |
| `/coding/04-stacks/` | intermediate | beginner | beginner as rendered | Yes |
| `/coding/05-linked-list/` | intermediate | beginner | beginner as rendered | Yes |
| `/coding/06-binary-search/` | intermediate | beginner | beginner as rendered | Yes |
| `/coding/07-heap/` | intermediate | beginner | beginner as rendered | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts, `words_in_main` and `says_coming_soon` are confirmed from source and corroborating word counts, not re-measured on the rendered site.
- Visual quality of the rendered Mermaid diagrams, dark mode, and interactive UI.
- `/coding/` pages outside the 8 in scope (`08-dfs` onward and the reading-notes pages).
- Whether the self-looping `TOP-20.md` / `PATTERN-SD-MAP.md` links have a correct target route today (no dedicated route exists; that is the fix work).
