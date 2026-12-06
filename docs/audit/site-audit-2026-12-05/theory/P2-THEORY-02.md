# P2-THEORY-02 Findings

- Task ID: P2-THEORY-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-02.md`
- Live site reachable: yes. Fetched `/theory/concurrency/` on 2026-12-06; the page loads with the browser title "System Design Prep" (matching P1's F08 title_tag finding). All other evidence is from `main` source (commit df189b36). Crawl counters such as `h1_count` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 14 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 14 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-02-F01 | CONFIRMED | `00-theory/cheat-sheets/interview-followups.md:1` is `# Common Interview Follow-up Questions` (verified); `ContentArticlePage.tsx:65-67` renders a second H1 for the registry title (verified). |
| P1-THEORY-02-F02 | CONFIRMED | `00-theory/cheat-sheets/lld-patterns-guide.md:1` is `# LLD Patterns Quick Reference` (verified); duplicate-H1 mechanism as above. |
| P1-THEORY-02-F03 | CONFIRMED | `00-theory/cheat-sheets/performance-numbers.md:1` is `# Performance Numbers (Back-of-the-Envelope)` (verified); mechanism as above. |
| P1-THEORY-02-F04 | CONFIRMED | `00-theory/complexity-analysis/big-o-notation.md:8` is `# Big O Notation` (verified at line 8, not line 1); mechanism as above. |
| P1-THEORY-02-F05 | CONFIRMED | `00-theory/complexity-analysis/common-complexities.md:1` is `# Common Algorithm Complexities` (verified); mechanism as above. |
| P1-THEORY-02-F06 | CONFIRMED | `00-theory/concurrency/deadlock-theory-and-coffman-conditions.md:1` is `# Deadlock Theory, Coffman Conditions & Concurrency Safety` (verified); mechanism as above. |
| P1-THEORY-02-F07 | CONFIRMED | `apps/portal/src/app/theory/[topicArea]/page.tsx` (30 lines) contains no `generateMetadata`/metadata export (verified), so the layout default title stands. Live corroboration from the sibling concurrency page below. |
| P1-THEORY-02-F08 | CONFIRMED | Same route file, no metadata (verified); the live page `/theory/concurrency/` loads on 2026-12-06 with title "System Design Prep" (fetched). |
| P1-THEORY-02-F09 | CONFIRMED | `registry.ts:179` hard-codes theory difficulty "beginner" (P1 cited 171-179, which includes the assignment at line 179 in current source, verified). `00-theory/cheat-sheets/interview-followups.md:42-45` asks scaling questions ("How would you scale this to 10x users?") (verified). |
| P1-THEORY-02-F10 | CONFIRMED | Same registry default (verified); `00-theory/cheat-sheets/lld-patterns-guide.md:15-17` maps LLD problems to patterns in a table (verified). |
| P1-THEORY-02-F11 | CONFIRMED | Same registry default (verified); `00-theory/cheat-sheets/performance-numbers.md:23-25` gives throughput ranges table (verified). |
| P1-THEORY-02-F12 | CONFIRMED | Same registry default (verified); `00-theory/complexity-analysis/big-o-notation.md:45-49` covers the constant-factor trap and amortized complexity (verified). |
| P1-THEORY-02-F13 | CONFIRMED | Same registry default (verified); `00-theory/complexity-analysis/common-complexities.md:1-7` is a cross-family complexity reference (verified). |
| P1-THEORY-02-F14 | CONFIRMED | Same registry default (verified); `00-theory/concurrency/deadlock-theory-and-coffman-conditions.md:22-24` covers Resource Allocation Graphs and cycle detection (verified). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| interview-followups, lld-patterns-guide, performance-numbers, big-o-notation, common-complexities, deadlock pages | P1-THEORY-02-F09..F14 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |

## Level comparison

P1 proposes: interview-followups, lld-patterns-guide, performance-numbers, big-o-notation, common-complexities as Intermediate; deadlock-theory-and-coffman-conditions as Advanced; the two topic-area indexes stay Beginner as navigational pages. The cited content evidence exists in source (verified above). The per-page level calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat. The root cause of every badge showing beginner is the hard-coded default in `registry.ts:179` (verified; P1 cited lines 171-179, which include the assignment at line 179).

## Not checked

- Live-site `h1_count` values: from P1's crawl, not re-measured; the duplicate-H1 mechanism is confirmed in source for all six pages.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
