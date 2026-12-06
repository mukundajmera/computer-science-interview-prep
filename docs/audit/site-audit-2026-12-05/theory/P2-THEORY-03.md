# P2-THEORY-03 Findings

- Task ID: P2-THEORY-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-03.md`
- Live site reachable: yes. Fetched `/theory/concurrency/ring-buffers/` on 2026-12-06; the page loads with the browser title "Ring Buffers". All other evidence is from `main` source (commit 70964d36). Crawl counters such as `h1_count` and `level_badge_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-03-F01 | CONFIRMED | `00-theory/concurrency/lock-free-data-structures-and-aba.md:1` is `# Non-Blocking and Lock-Free Data Structures: The ABA Problem` (verified); `ContentArticlePage.tsx:65-67` renders a second H1 (verified; P1 cited 63-67, the h1 is at line 66 in current source). |
| P1-THEORY-03-F02 | CONFIRMED | `00-theory/concurrency/ring-buffers.md:1` is `# 🔄 Lock-Free Ring Buffers` (verified); duplicate-H1 mechanism as above. Live page loads on 2026-12-06 with title "Ring Buffers". |
| P1-THEORY-03-F03 | CONFIRMED | `00-theory/concurrency/synchronization-primitives-and-barriers.md:1` is `# 🚦 Synchronization Primitives, Memory Barriers, and Language Runtimes` (verified); mechanism as above. |
| P1-THEORY-03-F04 | CONFIRMED | `00-theory/data-structures/advanced-hash-tables.md:1` is `# Advanced Hash Tables in Low-Latency Systems` (verified); mechanism as above. |
| P1-THEORY-03-F05 | CONFIRMED | `00-theory/data-structures/b-trees-and-b-plus-trees.md:1` is `# B-Trees and B+ Trees: Theoretical Foundation for Systems Design` (verified); mechanism as above. |
| P1-THEORY-03-F06 | CONFIRMED | `00-theory/data-structures/big-data-structures.md:1` is `# Big Data Structures` (verified); mechanism as above. |
| P1-THEORY-03-F07 | CONFIRMED | `00-theory/data-structures/inverted-indexes-and-roaring-bitmaps.md:1` is `# Inverted Indexes, Postings Compression & Roaring Bitmaps` (verified); mechanism as above. |
| P1-THEORY-03-F08 | CONFIRMED | `registry.ts:179` hard-codes every theory item `difficulty: "beginner"` (P1 cited 168-183; assignment at line 179, verified). Depth evidence verified: lock-free `:77-89` reclamation mitigations (tagged pointers etc.), ring-buffers `:48-63` false sharing/cache lines, advanced-hash-tables `:121-162` Swiss Tables/SIMD, inverted-indexes `:27-120` FST term dictionary (all spot-verified). |
| P1-THEORY-03-F09 | CONFIRMED | `app/theory/[topicArea]/page.tsx:17-27` renders all articles of the area via ContentList with no metadata (verified); badges come from the registry default (verified). The six-badge count and 40-word index size are from P1's crawl, not re-measured. |
| P1-THEORY-03-F10 | CONFIRMED | Reading order derives from sorted filenames: `content/loader.ts:89-99` lists markdown files with `.sort()` (verified), and `registry.ts:170-184` builds items in that order (verified). Alphabetically the concurrency trio orders deadlock < lock-free < ring-buffers < synchronization, matching P1's neighbor records. Lesson depth at `lock-free-data-structures-and-aba.md:3-27,77-89` verified. |
| P1-THEORY-03-F11 | CONFIRMED | Same ordering mechanism (loader.ts:89-99, verified). `ring-buffers.md:48-63` memory-ordering content verified. |
| P1-THEORY-03-F12 | CONFIRMED | Same mechanism (verified); `synchronization-primitives-and-barriers.md:7-75` primitive catalog verified (`:7-9` shows "1. 📚 Primitive Catalog / 1.1 Mutex / Monitor Lock"). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven lesson pages (lock-free/ABA, ring-buffers, synchronization-primitives, advanced-hash-tables, b-trees, big-data-structures, inverted-indexes) | P1-THEORY-03-F01..F07 | P1 | Duplicate H1s (layout title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| All seven lesson pages | P1-THEORY-03-F08 | P1 | Beginner badges misstate advanced depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |
| `/theory/data-structures/` index | P1-THEORY-03-F09 | P1 | Six uniform beginner badges on a mixed-depth section. | `registry.ts` |
| concurrency trio | P1-THEORY-03-F10..F12 | P1 | Reading order is filename-alphabetical, not prerequisite order. | `registry.ts` / `loader.ts` |

## Level comparison

P1 proposes: Advanced for lock-free-data-structures-and-aba, ring-buffers, synchronization-primitives-and-barriers, advanced-hash-tables, big-data-structures, inverted-indexes-and-roaring-bitmaps; Intermediate for b-trees-and-b-plus-trees; the data-structures index is N/A as a mixed listing. P1 also proposes the concurrency order synchronization-primitives → lock-free/ABA → ring-buffers. The cited content evidence exists in source (verified above). The per-page level calls and the sequence are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `level_badge_count`, `words_in_main`: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
