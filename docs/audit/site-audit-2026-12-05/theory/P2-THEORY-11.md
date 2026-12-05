# P2-THEORY-11 Findings

- Task ID: P2-THEORY-11
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-11.md`
- Live site reachable: yes. Fetched `/theory/system-design-fundamentals/sync-vs-async/` on 2026-12-06; it loads. All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count`, `headings_with_no_body` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 11 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 11 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-11-F01 | CONFIRMED | All eight sources start with their own H1 at line 1 (verified), for example `flp-impossibility.md:1` and `sync-vs-async.md:1`. `ContentArticlePage.tsx:66` renders the template H1 (verified; P1 cited 63-67). |
| P1-THEORY-11-F02 | CONFIRMED | `sync-vs-async.md:168` is the heading "Synchronous - Request-Response" and `:170` is the next heading "Hybrid - Common Pattern" with no body between (verified). Live page loads. |
| P1-THEORY-11-F03 | CONFIRMED | `registry.ts:179` hard-codes "beginner" (verified; P1 cited 168-180). `flp-impossibility.md:27` starts "Formal Proof Walkthrough" and `:79` starts "Engineering Evasions" with partial synchrony, randomized consensus and failure detectors (verified). |
| P1-THEORY-11-F04 | CONFIRMED | Same registry default (verified). `horizontal-vs-vertical-scaling.md:67-72` lists stateless services, load balancer and shared storage requirements; `:140` starts "Making Applications Horizontally Scalable" with Java and Python examples (verified). |
| P1-THEORY-11-F05 | CONFIRMED | Same registry default (verified). `lambda-vs-kappa-architecture.md:9-23` describes the batch, speed and serving layers; the file mentions "Watermarks" once (verified). |
| P1-THEORY-11-F06 | CONFIRMED | Same registry default (verified). `memory-models-and-cache-coherence.md:1` is the H1 and `:90-130` covers the ping-pong anomaly and cache-line states (verified). |
| P1-THEORY-11-F07 | CONFIRMED | Same registry default (verified). `monolith-vs-microservices.md:122` starts "When to Use Each" (verified; the migration and distributed-data content in `:163-178` was not read in full). |
| P1-THEORY-11-F08 | CONFIRMED | Same registry default (verified). `pacelc-theorem.md:55-109` is the four-quadrant matrix analysis (PC/EC, PC/EL, PA/EL) (verified). |
| P1-THEORY-11-F09 | CONFIRMED | Same registry default (verified). `stateless-vs-stateful.md:145` starts "Worked Trace" with load balancer routing (verified; the gaming section in `:184-231` was not read in full). |
| P1-THEORY-11-F10 | CONFIRMED | Same registry default (verified). `sync-vs-async.md:110` is the comparison table, `:159` the hybrid order pipeline trace, `:197` "When to Use Each" (verified). |
| P1-THEORY-11-F11 | CONFIRMED | Order is sorted filenames (`loader.ts:89-99`, `PrevNext.tsx:22-26`, verified). The eight files sort in P1's order. The directory holds 16 articles in total, so P1's sequence covers only this subset. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Eight article pages | P1-THEORY-11-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The eight source files / `ContentArticlePage.tsx` |
| `/theory/system-design-fundamentals/sync-vs-async/` | P1-THEORY-11-F02 | P1 | Heading with no body. | `sync-vs-async.md` |
| Eight article pages | P1-THEORY-11-F03..F10 | P1 | Beginner badges misstate depth (hard-coded default). | `registry.ts` / per-item metadata |
| Eight article pages | P1-THEORY-11-F11 | P1 | Reading order is filename-alphabetical, not prerequisite-led. | `registry.ts` / `loader.ts` |

## Level comparison

P1 proposes: Advanced for flp-impossibility, memory-models-and-cache-coherence and pacelc-theorem; Intermediate for horizontal-vs-vertical-scaling, lambda-vs-kappa-architecture, monolith-vs-microservices, stateless-vs-stateful and sync-vs-async. P1 also proposes a prerequisite sequence (scaling, then stateless/stateful, sync/async before monolith/microservices and streaming, Lambda/Kappa after stream basics, PACELC after CAP, FLP after consensus foundations). The cited content evidence exists in source (verified above). The per-page level calls and the sequence are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `headings_with_no_body`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no broken or blocked links.
- Full content of the line ranges P1 cites for F07 and F09 beyond the headings noted above.
