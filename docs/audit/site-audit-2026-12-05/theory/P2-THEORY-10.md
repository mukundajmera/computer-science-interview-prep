# P2-THEORY-10 Findings

- Task ID: P2-THEORY-10
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-10.md`
- Live site reachable: yes. Fetched `/theory/system-design-fundamentals/back-of-envelope/` on 2026-12-06; it loads and renders both copies of the article described under New findings. All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count`, `headings_with_no_body` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 8 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 8 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-10-F01 | CONFIRMED | All seven sources start with their own H1 at line 1 (verified), and `back-of-envelope.md` has a second H1 at line 101 (verified), which explains P1's count of 3 for that page versus 2 elsewhere. `ContentArticlePage.tsx:66` renders the template H1 (verified). |
| P1-THEORY-10-F02 | CONFIRMED | `back-of-envelope.md:162` is the heading "Capacity Planning Cheats" and line 164 is the next heading "Storage" with no body text between them (verified). The crawl's trailing `#` is the heading anchor link, not source text. |
| P1-THEORY-10-F03 | CONFIRMED | `cap-theorem.md:215`, `:258` and `:307` are "Mini Scenarios", "Real-world Case Studies" and "Interview Q&A", each followed directly by a `###` heading (verified). |
| P1-THEORY-10-F04 | CONFIRMED | `client-server-architecture.md:7`, `:68`, `:101` and `:209` are the four listed headings, each followed directly by a subheading (verified). |
| P1-THEORY-10-F05 | CONFIRMED | `concurrency-in-lld.md:18` and `:52` are the two listed headings, each followed directly by a `###` heading (verified). |
| P1-THEORY-10-F06 | CONFIRMED | `registry.ts:179` assigns `difficulty: "beginner"` to every theory item (verified; P1 cited 179). |
| P1-THEORY-10-F07 | CONFIRMED | Same registry default (verified). `byzantine-fault-tolerance.md:28-30` starts the CFT vs BFT bounds proof; `cap-theorem.md:201` starts "How to Present CAP in a System Design Interview" and `:325` is the "Staff Level Questions" heading; `distributed-snapshots-chandy-lamport.md:12` is "Cuts and Formal Invariants" and `:115` is the Flink barrier snapshot section (all verified). |
| P1-THEORY-10-F08 | CONFIRMED | Order is sorted filenames (`loader.ts:89-99`, `PrevNext.tsx:22-26`, verified). The seven P1 pages sort as P1 lists them. Note the directory holds 16 articles in total; the other nine are covered by other P1 tasks, so the sequence P1 describes is only its subset. P1 cited `registry.ts:170-185` and `loader.ts:96-99` (both ranges contain the logic). |

## New findings

| ID | Page | Level | Finding | Evidence |
|---|---|---|---|---|
| P2-THEORY-10-N01 | `/theory/system-design-fundamentals/back-of-envelope/` | P1 | The article contains two full articles stacked in one file: lines 1-100 ("Back-of-Envelope Estimation for System Design") and lines 101-204 ("Back-of-Envelope Estimation"), each with its own number list, estimation workflow, URL shortener example, Common Mistakes and Interview Tips sections. Readers see the same material twice, with different wording and numbers. | Source `back-of-envelope.md:1`, `:101`, `:177`, `:187` and `:66`, `:75` (headings verified). Live page fetched: shows both title headings and both "Common Mistakes" and "Interview Tips" sections. The two copies' numbers were not compared in detail. This also accounts for the third H1 in F01. |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven article pages | P1-THEORY-10-F01 | P1 | Duplicate H1s (back-of-envelope has three). | The seven source files / `ContentArticlePage.tsx` |
| `/theory/system-design-fundamentals/back-of-envelope/` | P1-THEORY-10-F02 | P1 | Heading with no body. | `back-of-envelope.md` |
| `/theory/system-design-fundamentals/cap-theorem/` | P1-THEORY-10-F03 | P1 | Three headings with no body. | `cap-theorem.md` |
| `/theory/system-design-fundamentals/client-server-architecture/` | P1-THEORY-10-F04 | P1 | Four headings with no body. | `client-server-architecture.md` |
| `/theory/system-design-fundamentals/concurrency-in-lld/` | P1-THEORY-10-F05 | P1 | Two headings with no body. | `concurrency-in-lld.md` |
| Section page and six articles | P1-THEORY-10-F06, F07 | P1 | Beginner badges are a hard-coded default and misstate depth. | `registry.ts` / per-item metadata |
| `/theory/system-design-fundamentals/back-of-envelope/` | P2-THEORY-10-N01 | P1 | Article duplicated in one file. | `back-of-envelope.md` |

F08 is P2 in P1 and is not listed here. Whether a heading directly followed by a subheading is a defect is a style call: P1 rates it P1, and I confirmed the structure, not the severity.

## Level comparison

P1 proposes: Beginner for the section index and back-of-envelope; Intermediate for client-server-architecture, concurrency-in-lld and concurrency-paradigms; Advanced for byzantine-fault-tolerance, cap-theorem and distributed-snapshots-chandy-lamport. P1 also proposes ordering by prerequisites, with estimation and client/server foundations before concurrency and snapshots. The cited content evidence exists in source (verified above). The per-page level calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `headings_with_no_body`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no external or GitHub links on these pages.
- The nine other articles in this directory: belong to other tasks.
