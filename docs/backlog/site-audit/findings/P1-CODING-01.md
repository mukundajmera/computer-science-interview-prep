# P1-CODING-01

Round A: Copilot CLI

Round B: AGY CLI (Gemini 4 Hydrogen medium)

Date: 2026-12-04

Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CODING-01-F01 | /coding/ | 1 Renders | P1 | The crawl reports two h1 elements: "Coding Patterns" and "Coding Problems" in the evidence excerpt for /coding/. | Use one clear page h1 and demote the secondary phrase to a heading below h1. |
| P1-CODING-01-F02 | /coding/ | 6 Navigation | P1 | The /coding/ evidence reports `previous/next nav: False`; it also reports a breadcrumb. | Add previous/next links to the first and last coding-pattern pages, or to the nearest logical entry points. |
| P1-CODING-01-F03 | /coding/ | 4 Level | P2 | The badge is intermediate. The source is a 19-item section index and overview, not a lesson that combines a named prerequisite set, trade-offs, or a worked problem: 05-coding-problems/README.md. | Label the index beginner or remove the lesson-level badge from the index. |
| P1-CODING-01-F04 | /coding/ | 5 Order | P2 | The 19-pattern table starts Two Pointers, Sliding Window, Binary Search, BFS/DFS, Dynamic Programming, and Greedy: 05-coding-problems/README.md. It does not follow prerequisites. The 2-week plan says Prefix Sum and Binary Search are foundation topics before Linked List, Stack, Intervals, and Matrix, also in 05-coding-problems/README.md. | Reorder by prerequisite and difficulty. Put array and linear-scan basics first, then core data structures, then graph and dynamic-programming topics. |
| P1-CODING-01-F05 | /coding/01-two-pointers/ | 1 Renders | P2 | The crawl reports h1 elements "01 Two Pointers" and "Two Pointers Theory". | Use one page h1 and make "Two Pointers Theory" a section heading below h1. |
| P1-CODING-01-F06 | /coding/01-two-pointers/ | 3 Complete | P1 | The live article has 271 words. The displayed source is 05-coding-problems/01-two-pointers/README.md, which contains only theory and a system-design table. The separate 05-coding-problems/01-two-pointers/PROBLEMS.md has 7 problem summaries. | Include a problem track or add one clear link to the 7 practice problems on the lesson page. |
| P1-CODING-01-F07 | /coding/02-sliding-window/ | 1 Renders | P2 | The crawl reports h1 elements "02 Sliding Window" and "Sliding Window Pattern Pack". | Use one page h1 and demote "Sliding Window Pattern Pack" to a section heading or subtitle. |
| P1-CODING-01-F08 | /coding/03-intervals/ | 1 Renders | P2 | The crawl reports h1 elements "03 Intervals" and "Pattern 03: Intervals". | Use one page h1 and change "Pattern 03: Intervals" to a section heading below h1. |
| P1-CODING-01-F09 | /coding/03-intervals/ | 2 Complete | P1 | The article is 182 words. 05-coding-problems/03-intervals/README.md contains only theory and three system-design examples, while 05-coding-problems/03-intervals/PROBLEMS.md contains 7 problem summaries. | Add the 7 problem summaries or a direct in-page problem track. |
| P1-CODING-01-F10 | /coding/04-stacks/ | 1 Renders | P2 | The crawl reports h1 elements "04 Stacks" and "Stacks & Monotonic Stack". | Use one page h1 and demote "Stacks & Monotonic Stack" below it. |
| P1-CODING-01-F11 | /coding/04-stacks/ | 2 Complete | P1 | The article is 152 words. 05-coding-problems/04-stacks/README.md contains an overview, one Mermaid block, and a system-design table, while 05-coding-problems/04-stacks/PROBLEMS.md contains 7 problem summaries. | Add the 7 problem summaries or a clear in-page problem track. |
| P1-CODING-01-F12 | /coding/05-linked-list/ | 1 Renders | P2 | The crawl reports h1 elements "05 Linked List" and "Pattern 05: Linked List". | Use one page h1 and demote "Pattern 05: Linked List" below it. |
| P1-CODING-01-F13 | /coding/05-linked-list/ | 2 Complete | P1 | The article is 90 words. 05-coding-problems/05-linked-list/README.md contains one diagram and one LRU sentence, while 05-coding-problems/05-linked-list/PROBLEMS.md contains 8 problem summaries. | Add the 8 problem summaries or a direct in-page problem track. |
| P1-CODING-01-F14 | /coding/06-binary-search/ | 1 Renders | P2 | The crawl reports h1 elements "06 Binary Search" and "Binary Search Pattern Pack". | Use one page h1 and demote "Binary Search Pattern Pack" below it. |
| P1-CODING-01-F15 | /coding/06-binary-search/ | 2 Complete | P1 | The article is 139 words. 05-coding-problems/06-binary-search/README.md contains a short definition and one diagram, while 05-coding-problems/06-binary-search/PROBLEMS.md contains 7 problem summaries. | Add the 7 problem summaries or a clear in-page problem track. |
| P1-CODING-01-F16 | /coding/07-heap/ | 1 Renders | P2 | The crawl reports h1 elements "07 Heap" and "Pattern: Heap / Priority Queue". | Use one page h1 and demote "Pattern: Heap / Priority Queue" below it. |
| P1-CODING-01-F17 | /coding/07-heap/ | 2 Complete | P1 | The article is 224 words. 05-coding-problems/07-heap/README.md contains theory and a system-design table, while 05-coding-problems/07-heap/PROBLEMS.md contains 7 problem summaries. | Add the 7 problem summaries or a direct in-page problem track. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| /coding/ | intermediate | beginner | It is a navigational overview of 19 patterns and is not a prerequisite-dependent lesson. |
| /coding/01-two-pointers/ | intermediate | intermediate | It combines pointer movement, invariants, complexity, and interview variants. |
| /coding/02-sliding-window/ | intermediate | intermediate | It combines several window types, invariant repair, state maintenance, and trade-offs. |
| /coding/03-intervals/ | intermediate | intermediate | It requires sorting plus merge, intersection, and greedy decisions. |
| /coding/04-stacks/ | intermediate | intermediate | It combines LIFO behavior with monotonic-stack proofs and interview variants. |
| /coding/05-linked-list/ | intermediate | intermediate | It requires pointer manipulation and applies the pattern to LRU Cache. |
| /coding/06-binary-search/ | intermediate | intermediate | It requires monotonic-predicate reasoning and boundary-proof techniques. |
| /coding/07-heap/ | intermediate | intermediate | It combines heap variants, priority keys, bounded heaps, and K-way merge trade-offs. |

## Round B

### Round A Verification

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CODING-01-F01 | CONFIRMED | `/coding/` static HTML has two `<h1>` elements (`['🔁 Coding Patterns', '💻 Coding Problems']`). |
| P1-CODING-01-F02 | CONFIRMED | `/coding/` evidence reports `previous/next nav: False` and `breadcrumb: True` (section index page). |
| P1-CODING-01-F03 | CONFIRMED | `/coding/` displays `intermediate` badge despite `05-coding-problems/README.md` being a section index/overview. |
| P1-CODING-01-F04 | CONFIRMED | `05-coding-problems/README.md` 19-pattern table order does not match its own Week 1 / Week 2 prerequisite progression. |
| P1-CODING-01-F05 | CONFIRMED | `/coding/01-two-pointers/` has two `<h1>` elements (`['01 Two Pointers', 'Two Pointers Theory']`). |
| P1-CODING-01-F06 | CONFIRMED | `/coding/01-two-pointers/` renders 271 words (`README.md` only) and omits `PROBLEMS.md` (note: Check is `2 Complete`, labeled `3 Complete` by Round A). |
| P1-CODING-01-F07 | CONFIRMED | `/coding/02-sliding-window/` has two `<h1>` elements (`['02 Sliding Window', '🪟 Sliding Window Pattern Pack']`). |
| P1-CODING-01-F08 | CONFIRMED | `/coding/03-intervals/` has two `<h1>` elements (`['03 Intervals', 'Pattern 03: Intervals']`). |
| P1-CODING-01-F09 | CONFIRMED | `/coding/03-intervals/` renders 182 words (`README.md` only) and omits `PROBLEMS.md`. |
| P1-CODING-01-F10 | CONFIRMED | `/coding/04-stacks/` has two `<h1>` elements (`['04 Stacks', '🥞 Stacks & Monotonic Stack']`). |
| P1-CODING-01-F11 | CONFIRMED | `/coding/04-stacks/` renders 152 words (`README.md` only) and omits `PROBLEMS.md`. |
| P1-CODING-01-F12 | CONFIRMED | `/coding/05-linked-list/` has two `<h1>` elements (`['05 Linked List', 'Pattern 05: Linked List']`). |
| P1-CODING-01-F13 | CONFIRMED | `/coding/05-linked-list/` renders 90 words (`README.md` only) and omits `PROBLEMS.md`. |
| P1-CODING-01-F14 | CONFIRMED | `/coding/06-binary-search/` has two `<h1>` elements (`['06 Binary Search', '🔎 Binary Search Pattern Pack']`). |
| P1-CODING-01-F15 | CONFIRMED | `/coding/06-binary-search/` renders 139 words (`README.md` only) and omits `PROBLEMS.md`. |
| P1-CODING-01-F16 | CONFIRMED | `/coding/07-heap/` has two `<h1>` elements (`['07 Heap', 'Pattern: Heap / Priority Queue']`). |
| P1-CODING-01-F17 | CONFIRMED | `/coding/07-heap/` renders 224 words (`README.md` only) and omits `PROBLEMS.md`. |

### Additional Findings (Missed by Round A)

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CODING-01-B01 | /coding/01-two-pointers/ | 1 Renders | P1 | Raw LaTeX `$` delimiters render literally in static HTML article text (`from $O(N^2)$ to $O(N)$ and requiring $O(1)$ space` in `05-coding-problems/01-two-pointers/README.md`). | Replace `$O(...)$` with backticked `` `O(...)` `` or enable math rendering in the portal. |
| P1-CODING-01-B02 | /coding/ | 2 Complete | P1 | 3 of 19 patterns (Tree, Hash Map, Math/Geometry) are `🔜 Coming Soon` without pattern folders, 7 topics lack reading-notes folders, and `Implementation Plan` / `Problem Bank` / `problem-bank` (7 links) route to GitHub. | Render problem-bank and implementation-plan pages in-site or mark external GitHub links clearly. |
| P1-CODING-01-B03 | /coding/02-sliding-window/ | 2 Complete | P1 | Only `README.md` (742 words) is rendered; `05-coding-problems/02-sliding-window/PROBLEMS.md` and `java/`/`python/` code are omitted, and 2 links (`Coach Answer: Coding Sliding Window`, `Sliding Window Flashcards`) route to GitHub. | Render `PROBLEMS.md` and code examples in-page, and route flashcards/coach answers in-site. |
| P1-CODING-01-B04 | /coding/04-stacks/ | 1 Renders | P1 | `sequenceDiagram` in `05-coding-problems/04-stacks/README.md` ends abruptly mid-trace on `[2, 1, 5, 6, 2, 3]` (`Push 2 (pop 6: area=6*1, pop 5: area=5*2)`) without pushing `3` or finishing the remaining pops. | Complete the sequence diagram trace for element `3` and final stack pops. |
| P1-CODING-01-B05 | /coding/05-linked-list/ | 7 Tone | P1 | At 90 words (2-sentence definition, 4-node graph, 1-row table), the page reads as an unfinished stub rather than a serious interview-prep lesson. | Expand with pointer-manipulation techniques, fast/slow pointers, dummy-head patterns, and worked examples. |
| P1-CODING-01-B06 | /coding/03-intervals/, /coding/04-stacks/, /coding/06-binary-search/ | 7 Tone | P2 | Short stub-like pages (182, 152, and 139 words respectively; `06-binary-search` has only a 1-row table `Binary Search \| Essential for log n lookups`) lacking worked examples and trade-offs. | Expand each page with core templates, common pitfalls, and worked examples. |
| P1-CODING-01-B07 | /coding/05-linked-list/, /coding/06-binary-search/ | 5 Order | P2 | Placed at `05` and `06` after Intervals (`03`) and Monotonic Stack (`04`), despite Linked List and Binary Search being foundational Week 1 topics with no prerequisites (and Linked List being a prerequisite for `07-heap` Merge K Sorted Lists). | Order foundational linear/search topics (`05-linked-list`, `06-binary-search`) before `03-intervals` and `04-stacks`. |
| P1-CODING-01-B08 | /coding/ | 1 Renders | P2 | Static HTML `<title>` tag is generic `System Design Prep` instead of a page-specific title. | Set a page-specific `<title>` for `/coding/`. |

### Level-Proposal Disagreements

- `/coding/`: Round A proposes `beginner`; Round B keeps `intermediate` (section overview covering both Week 1 foundation and Week 2 advanced patterns with system design mapping).
- `/coding/01-two-pointers/`: Round A proposes `intermediate`; Round B proposes `beginner` (`difficulty: 1` in frontmatter, no site prerequisites, defines Two Pointers from scratch for linear traversal).
- `/coding/03-intervals/`: Round A proposes `intermediate`; Round B proposes `beginner` (no named site prerequisites; introduces basic interval sorting and merging).
- `/coding/05-linked-list/`: Round A proposes `intermediate`; Round B proposes `beginner` (only 90 words defining linked list nodes/pointers with no site prerequisites or worked problems).
- `/coding/06-binary-search/`: Round A proposes `intermediate`; Round B proposes `beginner` (current page has no named site prerequisites and only a 1-paragraph overview).

## Not checked

- Desktop browser layout and visual breakage were not checked; the evidence pack contains static HTML facts only.
- How Mermaid diagrams render once hydrated in the browser was not checked.
- Client-side search, dialogs, and other JavaScript-only behavior were not checked.
- Exact external and GitHub targets beyond the link texts in the evidence pack were not checked.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/coding/` | 200 | 2 / 2 | 791 / 791 | matches crawl |
| `/coding/02-sliding-window/` | 200 | 2 / 2 | 742 / 742 | matches crawl |
| `/coding/04-stacks/` | 200 | 2 / 2 | 152 / 152 | matches crawl |

P0 rows re-checked: 0.
- none
