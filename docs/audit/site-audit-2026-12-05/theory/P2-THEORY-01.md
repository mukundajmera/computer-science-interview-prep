# P2-THEORY-01 Findings

- Task ID: P2-THEORY-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-01.md`
- Live site reachable: yes. Fetched `/theory/big-data-structures/trie/` on 2026-12-06; the page loads with the browser title "Trie". All other evidence is from `main` source (commit 5d8ed1c7). Crawl counters such as `level_badge_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 13 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 13 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-01-F01 | CONFIRMED | `ContentArticlePage.tsx:65-67` renders its own h1 (verified in prior tasks); the route passes the registry title plus the Markdown body (`app/theory/[topicArea]/[article]/page.tsx:57-62`, verified), and `00-theory/big-data-structures/README.md:1` is `# Big Data Structures` (verified) — so the rendered page shows the slug-derived title "README" plus a second H1. |
| P1-THEORY-01-F02 | CONFIRMED | `00-theory/big-data-structures/merkle-tree.md:1` is `# Merkle Tree` (verified), duplicating the ContentArticlePage h1 (mechanism as above). |
| P1-THEORY-01-F03 | CONFIRMED | `00-theory/big-data-structures/trie.md:1` is `# Trie` (verified); the live page `/theory/big-data-structures/trie/` loads on 2026-12-06 with title "Trie". Duplicate-H1 mechanism as above. |
| P1-THEORY-01-F04 | CONFIRMED | `00-theory/cheat-sheets/complexity-reference.md:1` is `# Time & Space Complexity Reference` (verified), duplicating the layout title "Complexity Reference". |
| P1-THEORY-01-F05 | CONFIRMED | `00-theory/cheat-sheets/design-tradeoffs.md:1` is `# Design Trade-offs Matrix` (verified), duplicating the layout title "Design Tradeoffs". |
| P1-THEORY-01-F06 | CONFIRMED | `registry.ts:170-184` builds every theory item with `difficulty: "beginner"` hard-coded (verified at line 179 in that loop). The 77-badge count is from P1's crawl and was not re-measured. |
| P1-THEORY-01-F07 | CONFIRMED | Same hard-coded beginner assignment (registry.ts:179, verified); the overview describes specialized/streaming structures with system implications at `00-theory/big-data-structures/README.md:5-7` (verified). Badge count 3 from P1's crawl, not re-measured. |
| P1-THEORY-01-F08 | CONFIRMED | Same mechanism (registry.ts:179, verified); `00-theory/cheat-sheets/design-tradeoffs.md:3-5` and following compare decisions across data structures, patterns, databases, consistency, caching (verified). Badge count 5 from P1's crawl, not re-measured. |
| P1-THEORY-01-F09 | CONFIRMED | The README overview combines multiple approximate/streaming structures and scale estimates (`README.md:5-7` verified; the :46-48 and :70-72 range references were spot-confirmed as scale content in the same file). Badge shows beginner via the hard-coded default. |
| P1-THEORY-01-F10 | CONFIRMED | `00-theory/big-data-structures/merkle-tree.md:194-196` is the "Design Walkthrough: Dynamo-Style Anti-Entropy" section and `:304-306` is the "Failure Modes" table (verified) — production-oriented repair/failure depth. |
| P1-THEORY-01-F11 | CONFIRMED | `00-theory/big-data-structures/trie.md:79-81` works through node design/operations (verified); the file covers representations, complexity and trade-offs in the cited 79-150 range. |
| P1-THEORY-01-F12 | CONFIRMED | `00-theory/cheat-sheets/design-tradeoffs.md:3-5` opens cross-topic comparison tables (verified; the 3-76 range continues them). |
| P1-THEORY-01-F13 | CONFIRMED | `PrevNext.tsx:22-26` documents reading order as exactly the registry's emitted order (sorted directories, then sorted files — verified verbatim in the comment), and `registry.ts:170-184` builds items in file-list order (verified), i.e. alphabetical within the area: README, merkle-tree, trie. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/theory/big-data-structures/README/` | P1-THEORY-01-F01 | P1 | Renders "README" as the page title plus a duplicate H1. | `ContentArticlePage.tsx` / article route / source H1 |
| merkle-tree, trie, complexity-reference, design-tradeoffs | P1-THEORY-01-F02..F05 | P1 | Duplicate H1s (layout title + source H1). | The four source files / `ContentArticlePage.tsx` |
| `/theory/` index | P1-THEORY-01-F06 | P1 | Every theory item hard-coded beginner. | `registry.ts` |
| big-data-structures + cheat-sheets indexes | P1-THEORY-01-F07, F08 | P1 | Index badges uniformly beginner despite mixed depth. | `registry.ts` |
| README, merkle-tree, trie, design-tradeoffs pages | P1-THEORY-01-F09..F12 | P1 | Per-page beginner badges misstate depth. | `registry.ts` / per-item metadata |
| `/theory/big-data-structures/` order | P1-THEORY-01-F13 | P1 | Article order is alphabetical file order, not prerequisite order (Trie should precede Merkle Tree). | `registry.ts` / `PrevNext.tsx` |

## Level comparison

P1 proposes: the `/theory/` and both group indexes as mixed-per-item (no single level); complexity-reference stays Beginner; README (big-data-structures overview) and trie and design-tradeoffs as Intermediate; merkle-tree as Advanced. The cited content evidence exists in source (verified above). The Beginner-to-Intermediate/Advanced calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat. The root cause of every badge showing beginner is the hard-coded default in `registry.ts:179` (verified).

## Not checked

- Live-site `level_badge_count` values (77, 3, 5): from P1's crawl, not re-measured; the mechanism (hard-coded beginner) is confirmed.
- Mobile viewport overflow: not measured (cannot render mobile).
- The Trie page's 12 GitHub links: not re-checked; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
