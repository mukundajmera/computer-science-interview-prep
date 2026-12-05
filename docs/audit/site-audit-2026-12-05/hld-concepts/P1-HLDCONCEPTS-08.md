# P1-HLDCONCEPTS-08

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-08.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-08-F01 | `/hld-concepts/sql-fundamentals/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/sql-fundamentals/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1, while `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` adds another page H1. | Render the document titles below the page title as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F02 | `/hld-concepts/sql-vs-nosql/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/sql-vs-nosql/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F03 | `/hld-concepts/storage-engine-internals/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/storage-engine-internals/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F04 | `/hld-concepts/stream-processing/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/stream-processing/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F05 | `/hld-concepts/time-series-databases/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/time-series-databases/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F06 | `/hld-concepts/websockets/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/websockets/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F07 | `/hld-concepts/workflow-orchestration/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/workflow-orchestration/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F08 | `/hld-concepts/write-scaling/` | 1 | P1 | Evidence JSON `h1_count: 3`; source `03-hld-concepts/write-scaling/THEORY.md:1` and `INTERVIEW-QA.md:1` each start with an H1; page title is also an H1 at `apps/portal/src/components/content/ContentArticlePage.tsx:65-67`. | Render document titles as H2s, or otherwise ensure each article page has exactly one H1.
| P1-HLDCONCEPTS-08-F09 | `/hld-concepts/storage-engine-internals/` | 5 | P1 | `03-hld-concepts/README.md:41-48` places Storage Engine Internals before Relational Databases (`:43`), SQL Fundamentals (`:44`), and SQL vs NoSQL (`:48`) in the Data Layer catalog. Storage-engine tradeoffs assume database and data-model basics. | Put relational/database fundamentals (including SQL Fundamentals and NoSQL basics) before Storage Engine Internals; place SQL vs NoSQL after readers have met both storage families. Keep the listed prerequisites explicit in the section's learning path.

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/sql-fundamentals/` | intermediate | intermediate | Combines querying, indexing, query planning, transactions, isolation anomalies, and normalization with interview scenarios; it assumes relational and transaction basics. |
| `/hld-concepts/sql-vs-nosql/` | intermediate | intermediate | Compares multiple storage models using access patterns, consistency, capacity, operations, and migration tradeoffs; suitable for standard HLD interview application. |
| `/hld-concepts/storage-engine-internals/` | intermediate | intermediate | Compares B+ trees and LSM trees through write/read paths, compaction, recovery, and workload tradeoffs; assumes database fundamentals. |
| `/hld-concepts/stream-processing/` | intermediate | intermediate | Covers event/processing time, watermarks, state, checkpointing, late events, and use-case tradeoffs; suitable for applied system-design interviews. |
| `/hld-concepts/time-series-databases/` | intermediate | intermediate | Goes beyond definitions into cardinality, compression, ingestion, retention, sizing, and failure modes; appropriate intermediate HLD depth. |
| `/hld-concepts/websockets/` | intermediate | intermediate | Combines protocol lifecycle/framing with scaling, security, alternatives, and interview questions; assumes basic networking knowledge. |
| `/hld-concepts/workflow-orchestration/` | intermediate | intermediate | Concisely covers saga/durable workflows, retries, idempotency, compensation, and tradeoffs; assumes distributed-workflow fundamentals. |
| `/hld-concepts/write-scaling/` | intermediate | intermediate | Applies batching, queues, partitioning, write-behind, back-pressure, and failure modes to scaling decisions; assumes basic storage and distributed-system concepts. |

## Not checked

- I did not independently re-open the live pages or manually click every link in a browser during this round; I treated the supplied rendered Playwright crawl and link-check JSON as the live-page observation, as instructed. Findings about rendering, navigation, overflow, and links are limited to its recorded fields.
- Round B independent verification and Round C spot check remain pending.
