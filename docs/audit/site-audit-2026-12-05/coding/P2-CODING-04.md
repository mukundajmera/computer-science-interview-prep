# P2-CODING-04 Findings

- Task ID: P2-CODING-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-04.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 6c3256a3). No external links were flagged in this task, so none were fetched. No interactive browser or viewport measurement was used.

## Finding check

Verdict tally: 17 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 17 findings in all. Counts such as `h1_count` and `words_in_main` come from the Phase 1 crawl and are corroborated by source, not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CODING-04-F01 | CONFIRMED | `ContentArticlePage.tsx` line 66 renders the wrapper `<h1>`; `05-coding-problems/sliding-window/README.md` line 1 is `# 🪟 Sliding Window Pattern Pack`, rendered unchanged by `[topic]/page.tsx`. |
| P1-CODING-04-F02 | CONFIRMED | `trie/README.md` line 1 is `# Trie Pattern Pack`. |
| P1-CODING-04-F03 | CONFIRMED | `two-pointers/README.md` line 1 is `# 🔁 Two Pointers Pattern Pack`. |
| P1-CODING-04-F04 | CONFIRMED | `union-find/README.md` line 1 is `# Union-Find Pattern Pack`. `registry.ts` line 361 uses `slugToTitle(topic)`, which turns `union-find` into `Union Find`. `interviews.ts` already has a `"union-find": "Union-Find"` override for the interview packs. |
| P1-CODING-04-F05 | CONFIRMED | `sliding-window/` holds 8 Problem Track files (3,880 words by `wc -w`) beside the 766-word README. The README's links to them are `3-segment` non-README paths, which `resource-links.ts` lines 269-279 turn into GitHub links. |
| P1-CODING-04-F06 | CONFIRMED | `trie/` holds 8 track files (4,295 words by `wc -w`, not the 4,095 Phase 1 gives for the lessons alone; the difference does not change the verdict), README 844 words. |
| P1-CODING-04-F07 | CONFIRMED | `two-pointers/` holds 8 track files (1,929 words) and a 269-word README. The README headings are Overview, When to Use, Common Failure Modes, Interview Scoring Focus, Problem Track and Cross-links. It has no When Not to Use, dry run, or 60-90 Second Answer section; `sliding-window/README.md` has all three (lines 42, 54, 94). |
| P1-CODING-04-F08 | CONFIRMED | `union-find/` holds 8 track files (3,662 words by `wc -w`), README 703 words. |
| P1-CODING-04-F09 | CONFIRMED | `sliding-window/README.md` lines 123-124 link `../../flashcards/sliding-window.md` and `../../solutions/coding-sliding-window.md`. `resource-links.ts` returns `null` for the `flashcards` root and `[topic]/page.tsx` passes no `solutionEntries`. |
| P1-CODING-04-F10 | CONFIRMED | `trie/README.md` lines 111-112 are the same two links. Line 106 is `[Pattern to System Design Map](../PATTERN-SD-MAP.md)`, which `isSectionDoc` (pattern `^[A-Z0-9][A-Z0-9-]*$`) matches and sends to `/coding`. |
| P1-CODING-04-F11 | CONFIRMED | `two-pointers/README.md` lines 69-70 are the two links. The README has no `PATTERN-SD-MAP` link. |
| P1-CODING-04-F12 | CONFIRMED | `union-find/README.md` lines 107-108 are the two links; line 101 is the `PATTERN-SD-MAP` link. |
| P1-CODING-04-F13 | CONFIRMED | `registry.ts` line 363 hardcodes `intermediate`. `01-two-pointers/README.md` frontmatter has `difficulty: 1`, and `05-coding-problems/README.md` line 83 lists Two Pointers first under Week 1 (Foundation). |
| P1-CODING-04-F14 | CONFIRMED | `registry.ts` line 354 lists directories by name, so `sliding-window` is the 24th of 27 entries and `02-sliding-window` also exists. The prerequisite evidence is the frontmatter of `02-sliding-window/README.md` (`prerequisites:` lists `01-two-pointers`, line 5), not the page the portal renders. `CODING_PACK_ORDER` in `interviews.ts` lines 8-19 puts it second. |
| P1-CODING-04-F15 | CONFIRMED | `trie` is 25th, directly before `two-pointers`, and `14-trie` exists. `README.md` line 84 lists Trie under Week 2, and `CODING_PACK_ORDER` puts it after `heap-priority-queue`. |
| P1-CODING-04-F16 | CONFIRMED | `two-pointers` is 26th; `01-two-pointers` exists; `CODING_PACK_ORDER` puts it first. The Phase 1 clause about placing it after `00-theory` is a suggestion this pass did not test. |
| P1-CODING-04-F17 | CONFIRMED | `union-find` is last (27th), preceded by `two-pointers`, and `17-union-find` exists. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-CODING-04-N01 | `/coding/sliding-window/`, `/coding/two-pointers/` | 7 (TONE) | P2 | In `sliding-window/README.md` all 10 headings contain an emoji and in `two-pointers/README.md` all 7 do. `trie/README.md` and `union-find/README.md` have 0 emoji headings (10 each). This is the same split Phase 1 reported for `binary-search` in P1-CODING-03-F23, so the whole group of unnumbered packs is inconsistent. | Decide one heading style for the unnumbered packs and apply it. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CODING-04-F01 to F04 | 4 pages | P2 | `ContentArticlePage.tsx` / Markdown h1 handling; `registry.ts` (display titles) |
| P1-CODING-04-F05 to F08 | 4 pages | P1 | `apps/portal/src/app/coding/[topic]/page.tsx`, `resource-links.ts`; `two-pointers/README.md` for F07 |
| P1-CODING-04-F09 to F12 | 4 pages | P1 | `resource-links.ts`, `[topic]/page.tsx`, `apps/portal/src/app/coding/page.tsx` |
| P1-CODING-04-F13 | `/coding/two-pointers/` | P1 | `registry.ts` (per-topic level) |
| P1-CODING-04-F14 to F17 | 4 pages | P1 | `registry.ts` (explicit ordering) |
| P2-CODING-04-N01 | 2 pages | P2 | `sliding-window/README.md`, `two-pointers/README.md` headings |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/coding/sliding-window/` | intermediate | intermediate | intermediate (lists two-pointers as a prerequisite in the sibling's frontmatter) | Yes |
| `/coding/trie/` | intermediate | intermediate | intermediate | Yes |
| `/coding/two-pointers/` | intermediate | beginner | beginner (one linear-scan technique; Week 1 first item) | Yes |
| `/coding/union-find/` | intermediate | intermediate | intermediate | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts, `words_in_main` and link counts are confirmed from source, not re-measured on the rendered site.
- Correctness of the track files (presence, size and links verified; content not audited).
- The 40 `github.com` link targets were not fetched.
- Mermaid SVG legibility, dark mode, and interactive UI.
