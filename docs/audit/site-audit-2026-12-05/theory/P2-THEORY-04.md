# P2-THEORY-04 Findings

- Task ID: P2-THEORY-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-04.md`
- Live site reachable: yes. Fetched `/theory/database-concepts/` on 2026-12-06; the page loads with the browser title "System Design Prep" (matching P1's F08 title_tag finding). All other evidence is from `main` source (commit 5a906548). Crawl counters such as `h1_count` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 15 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 15 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-04-F01 | CONFIRMED | `00-theory/data-structures/ring-buffers-and-gorilla-compression.md:1` is `# High-Throughput Ring Buffers, LMAX Disruptor, and Gorilla Compression` (verified); `ContentArticlePage.tsx:66` renders a second H1 (verified). |
| P1-THEORY-04-F02 | CONFIRMED | `00-theory/data-structures/spatial-and-multidimensional-indexing.md:1` is `# Spatial and Multidimensional Indexing` (verified); mechanism as above. |
| P1-THEORY-04-F03 | CONFIRMED | `00-theory/database-concepts/acid-properties.md:1` is `# ACID Properties` (verified); mechanism as above. |
| P1-THEORY-04-F04 | CONFIRMED | `00-theory/database-concepts/aries-recovery-algorithm.md:1` is `# ARIES Recovery Algorithm` (verified); mechanism as above. |
| P1-THEORY-04-F05 | CONFIRMED | `00-theory/database-concepts/b-plus-tree-indexing-and-latch-crabbing.md:1` is `# B+ Tree Indexing and Latch Crabbing` (verified); mechanism as above. |
| P1-THEORY-04-F06 | CONFIRMED | `00-theory/database-concepts/change-data-capture.md:1` is `# Change Data Capture (CDC)` (verified); mechanism as above. |
| P1-THEORY-04-F07 | CONFIRMED | `00-theory/database-concepts/columnar-storage.md:1` is `# Columnar Storage` (verified); mechanism as above. |
| P1-THEORY-04-F08 | CONFIRMED | `app/theory/[topicArea]/page.tsx:22-27` renders PageHeader with no metadata export (verified in P2-THEORY-02); the live `/theory/database-concepts/` page loads on 2026-12-06 with title "System Design Prep" (fetched). |
| P1-THEORY-04-F09 | CONFIRMED | `registry.ts:179` hard-codes theory difficulty "beginner" (P1 cited 168-185; assignment at line 179, verified). `ring-buffers-and-gorilla-compression.md:54-61` false-sharing/cache-line padding and `:87-116` LMAX Disruptor content verified. |
| P1-THEORY-04-F10 | CONFIRMED | Same registry default (verified); `spatial-and-multidimensional-indexing.md:23-43` Geohash/Quadtree comparisons verified (`:23-25` shows "## Geohash"). |
| P1-THEORY-04-F11 | CONFIRMED | Same registry default (verified); `aries-recovery-algorithm.md:19-63` WAL/LSN data-structure content verified (`:19-21` shows "## Data Structures & Log Records"). |
| P1-THEORY-04-F12 | CONFIRMED | Same registry default (verified); `b-plus-tree-indexing-and-latch-crabbing.md:40-45` fanout/latch content verified (`:40-42` shows "## Fanout and Depth Calculations"). |
| P1-THEORY-04-F13 | CONFIRMED | Same registry default (verified); `change-data-capture.md:45-58` schema-evolution/backfill content verified (`:45-47` shows "### Schema Evolution"). |
| P1-THEORY-04-F14 | CONFIRMED | Same registry default (verified); `columnar-storage.md:9-61` row-vs-column layout and execution content verified (`:9-11` shows "### Row-Oriented vs. Column-Oriented Layout"). |
| P1-THEORY-04-F15 | CONFIRMED | `PrevNext.tsx:50-64` picks prev/next from the registry's sibling order (verified), which is sorted filenames (loader.ts:89-99, verified); `ring-buffers-and-gorilla-compression.md` sorts before `spatial-and-multidimensional-indexing.md` (directory listing verified), so the advanced lesson precedes the intermediate one. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven lesson pages (ring-buffers/gorilla, spatial-indexing, acid, aries, b-plus-tree/latch, cdc, columnar) | P1-THEORY-04-F01..F07 | P1 | Duplicate H1s (layout title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| `/theory/database-concepts/` | P1-THEORY-04-F08 | P1 | Section page has the generic browser title "System Design Prep". | `app/theory/[topicArea]/page.tsx` |
| Six lesson pages (F09-F14 set) | P1-THEORY-04-F09..F14 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |
| ring-buffers/gorilla + spatial-indexing | P1-THEORY-04-F15 | P1 | Reading order is filename-alphabetical: advanced ring/Gorilla lesson precedes intermediate spatial indexing. | `registry.ts` / `loader.ts` |

## Level comparison

P1 proposes: Advanced for ring-buffers-and-gorilla-compression, aries-recovery-algorithm, b-plus-tree-indexing-and-latch-crabbing, change-data-capture; Intermediate for spatial-and-multidimensional-indexing and columnar-storage; acid-properties stays Beginner; the database-concepts index stays Beginner as a navigation page. The cited content evidence exists in source (verified above). The per-page level calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no external links on these pages.
- Reviewer-follow-up from prior rounds: none.
