# P1-LLD-04 — LLD projects pages 4 of 8

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-04-F01 | All eight pages in scope | 2 | P1 | The route renders `problem`, `design`, `approach`, `walkthrough`, `rubric`, `pitfalls`, and `followUps` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), but does not render the registry's `strongAnswer` document (`apps/portal/src/content/registry.ts:227-235`). Each source `STRONG-ANSWER.md` is an additional 486–1,591 words: Instagram Core 879, Inventory Management 1,591, Job Scheduler 486, Key Value Store LSM 767, Library Management 527, LinkedIn Connection 1,065, Live Comments 1,378, Logging Framework 534. Live evidence shows Strong-answer GitHub links on Inventory Management, Key Value Store Lsm, Library Management, Linkedin Connection, and Logging Framework; the other three have no GitHub link sample. | Make the strong-answer material available as a page section (or clearly label and summarize it as optional supplemental material). Avoid requiring GitHub to read a substantial interview answer. |
| P1-LLD-04-F02 | All eight pages in scope | 1 | P2 | The evidence records `h1_count: 8` and eight entries in `h1` on each page (for example `/lld/instagram-core/`: `h1` starts with `Instagram Core` and includes seven document headings; same count on all eight page records). The component supplies a page `<h1>` (`ContentArticlePage.tsx:65-67`), while each rendered source document begins its own top-level Markdown heading. | Keep the page title as the sole H1 and render document-level top headings as H2, preserving a clear heading hierarchy. |
| P1-LLD-04-F03 | LLD sequence containing all eight pages in scope | 5 | P1 | Rubric says order by prerequisites, then level, then interview frequency (`docs/backlog/site-audit/LEVEL-RUBRIC.md`, “Ordering inside a section”). Live `prev_next_links` show an alphabetical flat sequence crossing levels—for example Instagram Core → Inventory Management → Job Scheduler → Key Value Store Lsm → Library Management → Linkedin Connection → Live Comments → Logging Framework. The source confirms the cause: `listDirs` sorts directory names (`apps/portal/src/content/loader.ts:76-86`), registry appends them in that order (`apps/portal/src/content/registry.ts:214-225`), and PrevNext uses registry order (`apps/portal/src/components/content/PrevNext.tsx:98-105`). | Replace alphabetical navigation with a deliberate learning sequence: beginner foundations first, then intermediate projects, then advanced projects; within levels order by prerequisites and interview frequency. Keep prior/next navigation aligned with the section list. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/instagram-core/` | advanced | advanced | Feed fan-out/read-path alternatives, privacy transitions, pagination, idempotency, and concurrent state make this a senior-level design exercise. |
| `/lld/inventory-management/` | intermediate | intermediate | Combines entity/API design, stock invariants, atomic transfer, alerting, and lock ordering—more than a single beginner concept, but scoped to one process. |
| `/lld/job-scheduler/` | advanced | advanced | Scheduling, retries, worker concurrency, dependency handling, and failure-state tradeoffs form a deep systems exercise. |
| `/lld/key-value-store-lsm/` | advanced | advanced | WAL recovery, memtables/SSTables, tombstones, compaction, and Bloom-filter behavior require storage-system knowledge and failure analysis. |
| `/lld/library-management/` | intermediate | intermediate | A standard interview domain model with multiple entities, policies, and concurrency considerations, without production-scale distributed design as its core. |
| `/lld/linkedin-connection/` | advanced | advanced | The stated millions-of-users scale, graph queries, recommendations, consistency, and concurrent connection operations support the advanced label. |
| `/lld/live-comments/` | advanced | advanced | The lesson compares broadcast, replay, delivery, and persistence tradeoffs and discusses high-throughput/failure behavior; these are advanced follow-ups beyond the in-memory code baseline. |
| `/lld/logging-framework/` | intermediate | intermediate | Hierarchical loggers, appenders, async queue behavior, and batching combine standard LLD patterns and concurrency tradeoffs at interview depth. |

## Not checked

- Round B independent re-check and Round C sample review are pending; no confirmation or reproducibility claims are made.
- The supplied JSON was treated as the live-page observation as instructed. I did not independently open pages or click every link in a browser. The evidence's `broken_or_blocked_links: []` is recorded for all eight pages; link verification here relies on that crawl, not a separate request.
- External 403/429 bot-blocking cases, if any, were not treated as dead links; the evidence lists no blocked/dead links for these pages.
