# P2-THEORY-05 Findings

- Task ID: P2-THEORY-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-05.md`
- Live site reachable: yes. Fetched `/theory/distributed-systems/` on 2026-12-06; the page loads with the browser title "System Design Prep" (matching P1's F04 title_tag finding). All other evidence is from `main` source (commit 2466b017). Crawl counters such as `h1_count` and `level_badge_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-05-F01 | CONFIRMED | All seven sources start with their own H1 (verified): data-modeling.md:1 `# Data Modeling Basics`, database-normalization-theory.md:1 `# Relational Database Normalization Theory & Decomposition`, indexing.md:1 `# Database Indexing`, replication.md:1 `# Database Replication`, rum-conjecture.md:1 `# The RUM Conjecture & Storage Engine Trade-off Space`, sharding.md:1 `# Database Sharding`, sql-vs-nosql.md:1 `# Modern Database Paradigms: SQL, NoSQL, NewSQL & Columnar OLAP`. `ContentArticlePage.tsx:66` renders the registry-title H1 and the route passes the rendered Markdown (`app/theory/[topicArea]/[article]/page.tsx:57-62`, verified). |
| P1-THEORY-05-F02 | CONFIRMED | Reading order is sorted filenames (`PrevNext.tsx:22-26` comment, `loader.ts:89-99` `.sort()`, both verified), so the database-concepts sequence is alphabetical (directory listing verified: acid, aries, b-plus-tree, cdc, columnar, data-modeling, normalization, indexing, replication, rum, sharding, sql-vs-nosql). Catalog pages render the registry list (`[topicArea]/page.tsx:17-27`, verified). |
| P1-THEORY-05-F03 | CONFIRMED | `registry.ts:179` hard-codes every theory article `difficulty: "beginner"` (P1 cited 168-185; assignment at line 179, verified). Depth evidence verified: `replication.md:206-208` "Replication Lag Anomalies & Mitigations", `sharding.md:132-134` "Cross-Shard Transactions", `data-modeling.md:91-93` "Sharding Considerations". The distributed-systems directory holds 14 markdown files (plus a `code/` subdir), matching P1's 14-badge crawl count. |
| P1-THEORY-05-F04 | CONFIRMED | `app/theory/[topicArea]/page.tsx:17-27` has no metadata export (verified); `app/layout.tsx:15-24` supplies the site default title (verified). The live `/theory/distributed-systems/` page loads on 2026-12-06 with title "System Design Prep" (fetched). |
| P1-THEORY-05-F05 | CONFIRMED | The section route renders only PageHeader + ContentList (`[topicArea]/page.tsx:22-27`, verified); PrevNext is rendered by article pages at `ContentArticlePage.tsx:94` (verified). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven database-concepts articles | P1-THEORY-05-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| Database-concepts sequence; distributed-systems catalog | P1-THEORY-05-F02 | P1 | Reading order is filename-alphabetical, not a prerequisite progression. | `registry.ts` / `loader.ts` |
| Seven database-concepts articles + 14 distributed-systems articles | P1-THEORY-05-F03 | P1 | All badges beginner despite mixed depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |

## Level comparison

P1 proposes: Intermediate for data-modeling, indexing, rum-conjecture; Advanced for database-normalization-theory, replication, sharding, sql-vs-nosql; the distributed-systems catalog is N/A with per-article levels to be set. P1 also proposes a database-concepts progression (Data Modeling → Normalization → SQL vs NoSQL → Indexing → RUM → Replication → Sharding) and a distributed-systems progression (foundations before quorum/gossip/consensus, then commit protocols). The cited content evidence exists in source (verified above). The per-page level calls and sequences are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `level_badge_count`, `prev_next_links`: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Per-article levels of the 14 distributed-systems pages: P1 deferred them and I did not classify them either (out of this task's page scope).
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no external links on these pages.
- Reviewer-follow-up from prior rounds: none.
