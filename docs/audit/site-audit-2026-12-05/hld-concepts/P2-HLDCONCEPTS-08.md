# P2-HLDCONCEPTS-08 Findings

- Task ID: P2-HLDCONCEPTS-08
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-08.md`
- Live site reachable: yes. Fetched `/hld-concepts/websockets/` on 2026-12-06; the page loads with the title "Websockets". All other evidence is from `main` source (commit b518825c). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 9 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 9 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-08-F01 | CONFIRMED | `sql-fundamentals`: one fence-aware `# ` heading in `THEORY.md` (line 1) and one in `INTERVIEW-QA.md` (line 1), both rendering under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, concepts route) = 3 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-08-F02 | CONFIRMED | `sql-vs-nosql`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F03 | CONFIRMED | `storage-engine-internals`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F04 | CONFIRMED | `stream-processing`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F05 | CONFIRMED | `time-series-databases`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F06 | CONFIRMED | `websockets`: same mechanism = 3 `<h1>`s. The fetched live page loads with the title "Websockets". |
| P1-HLDCONCEPTS-08-F07 | CONFIRMED | `workflow-orchestration`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F08 | CONFIRMED | `write-scaling`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-08-F09 | CONFIRMED | `03-hld-concepts/README.md:41-48` is the Data Layer catalog: Storage Engine Internals at line 41 precedes Relational Databases (43), SQL Fundamentals (44) and SQL vs NoSQL (48). The portal instead orders concepts alphabetically (`loader.ts:86`, `registry.ts:242-251`, `PrevNext.tsx:22-27`), placing storage-engine-internals 58th, after sql-fundamentals (56th) and sql-vs-nosql (57th). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/sql-fundamentals/` | P1-HLDCONCEPTS-08-F01 | P1 | Three `<h1>`s: wrapper title plus both source-doc titles. | Demote document titles in `03-hld-concepts/sql-fundamentals/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| `/hld-concepts/sql-vs-nosql/` | P1-HLDCONCEPTS-08-F02 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/storage-engine-internals/` | P1-HLDCONCEPTS-08-F03 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/stream-processing/` | P1-HLDCONCEPTS-08-F04 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/time-series-databases/` | P1-HLDCONCEPTS-08-F05 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/websockets/` | P1-HLDCONCEPTS-08-F06 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/workflow-orchestration/` | P1-HLDCONCEPTS-08-F07 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/write-scaling/` | P1-HLDCONCEPTS-08-F08 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/storage-engine-internals/` | P1-HLDCONCEPTS-08-F09 | P1 | Alphabetical ordering contradicts the repo's Data Layer catalog order. | Curated concept order in `apps/portal/src/content/registry.ts`. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes retaining `intermediate` for all eight. The cited content evidence exists in source. I agree with all eight proposals.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `prev_next_links`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
