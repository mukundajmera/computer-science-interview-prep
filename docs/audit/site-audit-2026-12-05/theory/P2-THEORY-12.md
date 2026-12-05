# P2-THEORY-12 Findings

- Task ID: P2-THEORY-12
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-12.md`
- Live site reachable: yes. Fetched `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` on 2026-12-06; it loads with the title "System Design Interview Delivery Framework". All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count`, `level_badges_shown` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-12-F01 | CONFIRMED | `system-design-interview-delivery-framework.md:1` is its own H1 (verified). `ContentArticlePage.tsx:66` renders the template H1 (verified; P1 cited 65-67). |
| P1-THEORY-12-F02 | CONFIRMED | `registry.ts:179` hard-codes "beginner" (verified; P1 cited 168-185). Content: the time-box table at `:43-53` lists capacity estimates (`:48`), APIs (`:49`), data model (`:50`) and deep dives with trade-offs (`:52`); `:57` is the scoring rubric, `:79` follow-ups and `:90` variants (headings verified). P1's cited ranges match this content. |
| P1-THEORY-12-F03 | CONFIRMED | Order is sorted filenames (`loader.ts:89-99`, `PrevNext.tsx:22-26`, verified), so this article is last in the directory, after `sync-vs-async`. `00-theory/README.md:43-53` lists it between the Chandy-Lamport/BFT/concurrency items and Lambda vs. Kappa (verified), which is not a prerequisite order either. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | P1-THEORY-12-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The source file / `ContentArticlePage.tsx` |
| Same page | P1-THEORY-12-F02 | P1 | Beginner badge is a hard-coded default and misstates depth. | `registry.ts` / per-item metadata |
| Same page | P1-THEORY-12-F03 | P1 | Reading order is filename-alphabetical; the framework sits last, not after foundations. | `registry.ts` / `loader.ts` |

## Level comparison

P1 proposes Intermediate for this page: it combines several system-design concepts and asks the reader to structure an interview answer. The time-box table and rubric in source support that it spans estimation, APIs, data modeling and trade-offs. Whether that is Intermediate or Beginner is a rubric judgment I did not independently re-derive; I have no evidence contradicting P1, so I agree with the proposal with that caveat. P1's ordering proposal (after requirements, scaling and estimation foundations) was not re-derived either.

## Not checked

- Live-site `h1_count`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no issues.
