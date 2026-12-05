# P1-HLDCONCEPTS-02

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-02-F01 | All eight listed pages | 1 | P1 | Evidence JSON `pages[].h1_count` is `3` for each page; e.g. `/hld-concepts/consistent-hashing/` has `h1: ["Consistent Hashing", "Consistent Hashing#", "Interview Questions: Consistent Hashing#"]`. `ContentArticlePage.tsx:65-66` adds a page H1, while `hld-concepts/[concept]/page.tsx:51-55` loads both Markdown documents; their source H1s are retained. | Keep one page-level H1; render document titles as H2 (and preserve nested heading levels) or omit redundant source titles in the portal rendering path. This improves heading hierarchy and makes the primary title unambiguous to assistive technology. |
| P1-HLDCONCEPTS-02-F02 | `/hld-concepts/data-partitioning/` | 2 | P1 | `03-hld-concepts/data-partitioning/README.md:3,11-19` says the unit pairs theory with Java/Python partitioner versions and describes v1-v3; `registry.ts:244-257` only registers `THEORY.md` and `INTERVIEW-QA.md`, and the route `hld-concepts/[concept]/page.tsx:51-55` renders only those documents. Evidence JSON lists only two GitHub links, both diagram source files. | Make the companion implementations discoverable from the article (e.g. a rendered implementation/walkthrough section or a clearly labeled link to the README/code), so learners can find the code progression promised by the unit. |
| P1-HLDCONCEPTS-02-F03 | HLD concepts sequence: all eight listed pages | 5 | P1 | Evidence JSON `prev_next_links` records the sequence Consistent Hashing → Contention Control → Data Partitioning → Database Isolation Levels → Database Live Resharding → Database Replication → Database Sharding → Distributed Consensus Raft. `registry.ts:242` iterates `listDirs("03-hld-concepts")`; `loader.ts:82-86` sorts directory names alphabetically, so `PrevNext` inherits alphabetical order rather than prerequisites. | Define an explicit learner order. For this set, put Data Partitioning before Consistent Hashing and Database Sharding; place Isolation Levels before Contention Control; put Replication and Sharding before Live Resharding; keep Raft after foundational distributed-data concepts. Preserve links to adjacent concepts and review the full section order against prerequisites. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/consistent-hashing/` | intermediate | intermediate | Assumes partitioning/distributed-systems basics and covers vnode trade-offs, routing, replication, and interview scenarios. |
| `/hld-concepts/contention-control/` | intermediate | advanced | Compares single- and multi-node concurrency controls and addresses stale lock holders, fencing, idempotency, and failure handling. |
| `/hld-concepts/data-partitioning/` | intermediate | intermediate | Applies several partitioning strategies and trade-offs, including hot-key skew and operational rebalancing. |
| `/hld-concepts/database-isolation-levels/` | intermediate | intermediate | Builds on transaction fundamentals to explain anomalies, isolation choices, and MVCC implementation concepts. |
| `/hld-concepts/database-live-resharding/` | intermediate | advanced | Requires sharding/replication knowledge and reasons through dual writes, backfill races, CDC reconciliation, cutover, and rollback. |
| `/hld-concepts/database-replication/` | intermediate | advanced | Goes beyond basic replication to production failover/split-brain concerns, lag, and RPO/RTO budgeting. |
| `/hld-concepts/database-sharding/` | intermediate | intermediate | Covers shard-key/routing trade-offs, cross-shard queries, and online re-sharding at standard system-design interview depth. |
| `/hld-concepts/distributed-consensus-raft/` | intermediate | advanced | Requires distributed-systems fundamentals and covers Raft safety invariants, partitions, linearizable reads, and membership changes. |

## Not checked

- Round B's independent repeat of checks 1–7 is pending; this report uses the supplied rendered Playwright crawl as the live-page observation and reads the corresponding source. No second browser crawl was performed in Round A.
- The supplied evidence reports zero broken/blocked links for these pages and no external links (`link_counts.external: 0`); therefore no external-host responses were available to classify as dead or bot-blocked.
