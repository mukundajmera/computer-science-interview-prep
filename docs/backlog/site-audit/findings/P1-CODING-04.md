# P1-CODING-04 Findings

- Task ID: P1-CODING-04
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live portal (`https://mukundajmera.github.io/computer-science-interview-prep/coding/` and all 4 target pages) opened in headless Chromium at desktop width (`1440x900`) on 2026-12-09, HTTP status checks across all 77 unique `<main>` URLs plus live `/flashcards/`, `/interview/coding/`, and `/reveal/solution/coding/` routes (`200` on all verified targets), DOM heading/table/overflow checks, and comparison against `05-coding-problems/` source files and `apps/portal/src/content/` config.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CODING-04-F01 | `/coding/sliding-window/` | 1 Renders | P2 | All 10 in-article headings (`🪟 Sliding Window Pattern Pack` through `🔗 Cross-links`) carry leading emojis, inconsistent with clean-text sibling pattern packs (`/coding/trie/`, `/coding/union-find/`). | Strip decorative emojis from headings in `05-coding-problems/sliding-window/README.md` to standardize pattern-pack presentation. |
| P1-CODING-04-F02 | `/coding/sliding-window/` | 2 Complete | P1 | Live `<article>` renders only `05-coding-problems/sliding-window/README.md` (`660` words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-sliding-window-maximum.md`, 77–102 lines each) link off-site to GitHub using raw `.md` filenames, 2 `Cross-links` (`Sliding Window Flashcards`, `Coach Answer: Coding Sliding Window`) also route to GitHub (`10` off-site GitHub links total), and the page omits inline Java/Python code, `PROBLEMS.md` summaries, and any in-article link to companion `/coding/02-sliding-window/`. | Render the 8 walkthroughs and Java/Python code from `02-sliding-window` inline on a unified Sliding Window lesson page (or link directly to `/coding/02-sliding-window/` and use descriptive titles instead of raw `.md` filenames). |
| P1-CODING-04-F03 | `/coding/sliding-window/` | 3 Links | P1 | Under `Cross-links`, `Sliding Window Flashcards` routes to GitHub (`.../blob/main/flashcards/sliding-window.md`) even though `/flashcards/sliding-window/` is live on the portal (`HTTP 200`), and `Coach Answer: Coding Sliding Window` routes to GitHub (`.../blob/main/solutions/coding-sliding-window.md`) even though `/interview/coding/sliding-window-pack/` and `/reveal/solution/coding/sliding-window-pack/` are live (`HTTP 200`) because `apps/portal/src/app/coding/[topic]/page.tsx` calls `renderPortalMarkdown` without `solutionEntries` and `apps/portal/src/content/resource-links.ts` returns `null` for `flashcards/`. | Pass `solutionEntries` in `apps/portal/src/app/coding/[topic]/page.tsx` and map `flashcards/<slug>.md` to `/flashcards/<slug>/` in `apps/portal/src/content/resource-links.ts`. |
| P1-CODING-04-F04 | `/coding/sliding-window/` | 5 Order | P1 | Sits at position 12 of 27 on `/coding/` (`PREVIOUS: 02 Sliding Window` at #11, `NEXT: Binary Search` at #13), eight steps downstream of `two-pointers` (#2) and after `06-binary-search`, `05-linked-list`, `04-stacks`, `03-intervals`, `16-matrices`, `08-dfs`, and `07-heap`, contradicting the `Week 1 (Foundation)` sequence in `05-coding-problems/README.md`. In addition, `02-sliding-window` (#11) precedes `sliding-window` (#12), reversing `/coding/` guidance (*"read the notes, then do the matching code track"*). | Place Sliding Window immediately after Two Pointers (`two-pointers` -> `01-two-pointers` -> `sliding-window` -> `02-sliding-window`) and before Binary Search / Stacks / Graphs, or merge each reading-notes page with its numbered code-track pack. |
| P1-CODING-04-F05 | `/coding/trie/` | 2 Complete | P1 | Live `<article>` renders only `05-coding-problems/trie/README.md` (`732` words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-longest-word-in-dictionary.md`, 103–116 lines each) link off-site to GitHub with raw `.md` filenames, 2 `Cross-links` (`Trie Flashcards`, `Coach Answer: Coding Trie`) route to GitHub (`10` off-site GitHub links total), and the page omits inline Java/Python code, `PROBLEMS.md` summaries, and any in-article link to companion `/coding/14-trie/`. | Render the 8 walkthroughs and Java/Python code from `14-trie` inline on one unified Trie page (or link directly to `/coding/14-trie/` with descriptive problem titles). |
| P1-CODING-04-F06 | `/coding/trie/` | 3 Links | P1 | Under `Cross-links`, `Pattern to System Design Map` (sourced from `../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`), landing on the Coding Patterns index instead of `05-coding-problems/PATTERN-SD-MAP.md`; `Trie Flashcards` routes to GitHub (`.../blob/main/flashcards/trie.md`) despite live `/flashcards/trie/` (`HTTP 200`); and `Coach Answer: Coding Trie` routes to GitHub (`.../blob/main/solutions/coding-trie.md`) despite live `/interview/coding/trie-pack/` and `/reveal/solution/coding/trie-pack/` (`HTTP 200`). | Publish `05-coding-problems/PATTERN-SD-MAP.md` as a portal route (fixing `isSectionDoc` fallback in `resource-links.ts`), map `flashcards/<slug>.md` to `/flashcards/<slug>/`, and pass `solutionEntries` in `apps/portal/src/app/coding/[topic]/page.tsx`. |
| P1-CODING-04-F07 | `/coding/trie/` | 5 Order | P2 | Sits at position 25 of 27 on `/coding/` (`PREVIOUS: 14 Trie` at #24, `NEXT: 17 Union Find` at #26). Placement late in the intermediate track before Union-Find is sound, but `14-trie` precedes `trie`, reversing `/coding/` guidance (*"read the notes, then do the matching code track"*) and splitting Trie across duplicate sequential pages. | Order `trie` immediately before `14-trie`, or merge both into a single Trie lesson. |
| P1-CODING-04-F08 | `/coding/two-pointers/` | 1 Renders | P2 | All 7 in-article headings (`🔁 Two Pointers Pattern Pack` through `🔗 Cross-links`) carry leading emojis, inconsistent with clean-text sibling pattern packs (`/coding/trie/`, `/coding/union-find/`). | Strip decorative emojis from headings in `05-coding-problems/two-pointers/README.md`. |
| P1-CODING-04-F09 | `/coding/two-pointers/` | 2 Complete | P1 | Live `<article>` renders only `05-coding-problems/two-pointers/README.md` (`220` words) and omits `When Not to Use`, `Pattern Taxonomy` / `One-Minute Dry Run`, and `60-90 Second Answer` sections included in sibling packs (`sliding-window`, `trie`, `union-find`). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-trapping-rain-water.md`, 49–56 lines each) and 2 `Cross-links` (`Two Pointers Flashcards`, `Coach Answer: Coding Two Pointers`) route off-site to GitHub (`10` links), with no inline code, `PROBLEMS.md` summaries, or link to `/coding/01-two-pointers/`. | Add `When Not to Use`, a worked dry-run table, and `60-90 Second Answer`, and render the 8 walkthroughs plus Java/Python code from `01-two-pointers` inline (or merge `/coding/01-two-pointers/` and `/coding/two-pointers/`). |
| P1-CODING-04-F10 | `/coding/two-pointers/` | 3 Links | P1 | Under `Cross-links`, `Two Pointers Flashcards` routes to GitHub (`.../blob/main/flashcards/two-pointers.md`) despite live `/flashcards/two-pointers/` (`HTTP 200`), and `Coach Answer: Coding Two Pointers` routes to GitHub (`.../blob/main/solutions/coding-two-pointers.md`) despite live `/interview/coding/two-pointers-pack/` and `/reveal/solution/coding/two-pointers-pack/` (`HTTP 200`). | Map `flashcards/<slug>.md` to `/flashcards/<slug>/` in `resource-links.ts` and pass `solutionEntries` in `apps/portal/src/app/coding/[topic]/page.tsx`. |
| P1-CODING-04-F11 | `/coding/two-pointers/` | 5 Order | P2 | Sits at position 2 of 27 on `/coding/` (`PREVIOUS: 01 Two Pointers` at #1, `NEXT: 15 Prefix Sum` at #3). Placing Two Pointers at the start of the track is right, but `01-two-pointers` (#1) precedes `two-pointers` (#2), reversing `/coding/` guidance (*"read the notes, then do the matching code track"*) and splitting the topic across duplicate cards. | Order `two-pointers` before `01-two-pointers`, or merge both into one Two Pointers page. |
| P1-CODING-04-F12 | `/coding/two-pointers/` | 7 Tone | P2 | At `220` live words with terse bullet lists and no `When Not to Use` boundaries, no worked example/dry run, no `60-90 Second Answer`, and no explicit complexity breakdown, the page reads like a brief outline compared with sibling pattern packs (`sliding-window` 660 words, `trie` 732 words, `union-find` 593 words). | Expand with pointer-invariant worked example, time/space complexity justification, `When Not to Use` cases, and a spoken interview summary. |
| P1-CODING-04-F13 | `/coding/union-find/` | 2 Complete | P1 | Live `<article>` renders only `05-coding-problems/union-find/README.md` (`593` words). All 8 `Problem Track` walkthroughs (`01-overview.md` through `08-satisfiability-of-equality-equations.md`, 95–118 lines each) link off-site to GitHub with raw `.md` filenames, 2 `Cross-links` (`Union-Find Flashcards`, `Coach Answer: Coding Union-Find`) route to GitHub (`10` off-site GitHub links total), and the page omits inline Java/Python code (including a `find`/`union` template), `O(alpha(n))` notation, `PROBLEMS.md` summaries, and any in-article link to companion `/coding/17-union-find/`. | Render the 8 walkthroughs and Java/Python code from `17-union-find` inline on a unified Union-Find lesson (or link directly to `/coding/17-union-find/` with descriptive titles and an inline `find`/`union` template). |
| P1-CODING-04-F14 | `/coding/union-find/` | 3 Links | P1 | Under `Cross-links`, `Pattern to System Design Map` (`../PATTERN-SD-MAP.md`) resolves to `../` (`/coding/`), landing on the Coding Patterns index instead of `05-coding-problems/PATTERN-SD-MAP.md`; `Union-Find Flashcards` routes to GitHub (`.../blob/main/flashcards/union-find.md`) despite live `/flashcards/union-find/` (`HTTP 200`); and `Coach Answer: Coding Union-Find` routes to GitHub (`.../blob/main/solutions/coding-union-find.md`) despite live `/interview/coding/union-find-pack/` and `/reveal/solution/coding/union-find-pack/` (`HTTP 200`). | Route `PATTERN-SD-MAP.md` to its own portal page, rewrite `flashcards/<slug>.md` to `/flashcards/<slug>/`, and pass `solutionEntries` in `apps/portal/src/app/coding/[topic]/page.tsx`. |
| P1-CODING-04-F15 | `/coding/union-find/` | 5 Order | P2 | Sits at position 27 of 27 on `/coding/` (`PREVIOUS: 17 Union Find` at #26, no `NEXT`). Placement at the end of the intermediate track after `11-graphs`, `dynamic-programming`, and `trie` is sound, but `17-union-find` precedes `union-find`, reversing `/coding/` guidance (*"read the notes, then do the matching code track"*) and splitting Union-Find across duplicate sequential pages. | Order `union-find` immediately before `17-union-find`, or merge both into one Union-Find page. |

## Level proposals

Note: The `P1-CODING-04` prompt table (from the 2026-12-04 baseline) listed `/coding/two-pointers/` as `intermediate`, whereas the live site on 2026-12-09 already displays `beginner` (`apps/portal/src/content/unit-levels.ts`). `Level now` below reflects what is live on 2026-12-09.

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/coding/sliding-window/` | intermediate | intermediate | Assumes array/string iteration and basic hash-map/deque concepts; combines fixed-size, variable-size, frequency-map distinct-count, and monotonic-deque (`O(n)` sliding window maximum) variants with invariant proofs and prefix-sum/DP trade-offs. |
| `/coding/trie/` | intermediate | intermediate | Assumes tree structures, hash-map vs. fixed-array child nodes, and DFS (`08-dfs`); covers 7 trie variants (wildcard DFS, shortest-root replacement, prefix aggregates, Word Search II pruning, autocomplete ranking, lexicographic buildable words) and memory vs. latency trade-offs. |
| `/coding/two-pointers/` | beginner | beginner | Current `220`-word page defines opposite-end, fast/slow, and 3-way partition forms from array/string basics with no named site prerequisites and no worked interview problem inline. |
| `/coding/union-find/` | intermediate | intermediate | Assumes undirected graph/component concepts (`bfs-dfs` / `11-graphs`); combines disjoint-set representation, path compression, union by rank/size, cycle detection, equality-equation satisfiability, and attribute/coordinate ID unification. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CODING-04-F01 | PENDING | |
| P1-CODING-04-F02 | PENDING | |
| P1-CODING-04-F03 | PENDING | |
| P1-CODING-04-F04 | PENDING | |
| P1-CODING-04-F05 | PENDING | |
| P1-CODING-04-F06 | PENDING | |
| P1-CODING-04-F07 | PENDING | |
| P1-CODING-04-F08 | PENDING | |
| P1-CODING-04-F09 | PENDING | |
| P1-CODING-04-F10 | PENDING | |
| P1-CODING-04-F11 | PENDING | |
| P1-CODING-04-F12 | PENDING | |
| P1-CODING-04-F13 | PENDING | |
| P1-CODING-04-F14 | PENDING | |
| P1-CODING-04-F15 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- Interactive UI controls not exercised: `Mark Complete` checkbox persistence, theme toggle, and header search dialog.
- Content quality inside the off-site GitHub walkthrough files (`01-overview.md` through `08-*.md`), `flashcards/*.md`, and `solutions/coding-*.md` beyond HTTP `200` verification and line counts.
