# P1-HLDCONCEPTS-07

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-07.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-07-F01 | All eight listed pages | 1 | P2 | Evidence `read-scaling`: `h1_count: 3`, `h1: ["Read Scaling", "Read Scaling#", "Read Scaling Interview Q&A#"]`; the route supplies a page `<h1>` and renders both Markdown files (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-63`, `apps/portal/src/components/content/ContentArticlePage.tsx:63-67`, `apps/portal/src/components/content/MarkdownRenderer.tsx:7-11`). Each evidence record has three H1s. | Keep one H1 for the page title and render the theory/Q&A document titles at a subordinate heading level. |
| P1-HLDCONCEPTS-07-F02 | `/hld-concepts/read-scaling/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Rate Limiting`, `Next article: Real Time Updates`; `03-hld-concepts/README.md:144,174` says Read Scaling follows caching, replication, and CDN preparation. `apps/portal/src/content/loader.ts:76-86` sorts directories alphabetically; `registry.ts:240-251` uses that order. | Put Read Scaling after its caching/replication/CDN prerequisites and before related scaling topics; use a curated learner order for previous/next. |
| P1-HLDCONCEPTS-07-F03 | `/hld-concepts/real-time-updates/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Read Scaling`, `Next article: Redis`; `03-hld-concepts/README.md:72-74` groups this with communication concepts and lists WebSockets as its related follow-up. | Place it after message queues/API or communication foundations and before WebSockets; do not place unrelated scaling/storage topics adjacent. |
| P1-HLDCONCEPTS-07-F04 | `/hld-concepts/redis/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Real Time Updates`, `Next article: Relational Databases`; `03-hld-concepts/README.md:26` relates Redis to caching, while the data-layer ordering is described at lines 33-56. | Place Redis after caching/fundamentals and before concepts that build on its data structures; replace alphabetical neighbors with prerequisite-aware navigation. |
| P1-HLDCONCEPTS-07-F05 | `/hld-concepts/relational-databases/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Redis`, `Next article: Resilience`; `03-hld-concepts/README.md:43-45,156-158` makes relational databases a prerequisite for SQL Fundamentals and PostgreSQL. | Put relational databases before SQL Fundamentals/PostgreSQL and after basic data-modeling prerequisites. |
| P1-HLDCONCEPTS-07-F06 | `/hld-concepts/search-systems/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Resilience Patterns`, `Next article: Service Discovery`; `03-hld-concepts/README.md:54-55,162` says Search Systems follows indexing/query-pattern basics and pairs it with Elasticsearch. | Place it after indexing and query fundamentals and before Elasticsearch; keep unrelated reliability/service-discovery pages out of this learning sequence. |
| P1-HLDCONCEPTS-07-F07 | `/hld-concepts/service-discovery/` | 5 | P1 | Evidence `prev_next_links`: `Previous article: Search Systems`, `Next article: Sql Fundamentals`; `03-hld-concepts/README.md:104-105,172` relates it to Load Balancing and puts Distributed Coordination/ZooKeeper later. | Place it after Load Balancing and before Distributed Coordination/ZooKeeper, following the documented dependency path. |
| P1-HLDCONCEPTS-07-F08 | `/hld-concepts/read-scaling/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/README.md:174` names three prerequisites (Caching, Database Replication, CDN), and `read-scaling/THEORY.md:44-64` covers sizing and multiple failure modes. | Raise to advanced: the page assumes three HLD topics and applies scale/failure trade-offs. |
| P1-HLDCONCEPTS-07-F09 | `/hld-concepts/redis/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `redis/THEORY.md:133-158,215-236` includes a 50M-key sizing example, production failure modes, cluster failure detection, and split-brain handling; its title identifies a staff-level deep dive (`redis/THEORY.md:1`). | Raise to advanced to match the production-scale and senior-level depth. |
| P1-HLDCONCEPTS-07-F10 | `/hld-concepts/relational-databases/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `relational-databases/THEORY.md:227-305,425-509` covers PostgreSQL internals, WAL, partitioning, and replication in addition to relational fundamentals. | Raise to advanced: the combined lesson reaches production internals and scaling/failure concerns beyond standard interview application. |
| P1-HLDCONCEPTS-07-F11 | `/hld-concepts/resilience-patterns/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `resilience-patterns/THEORY.md:29-41` includes load-shedding/DLQ and a Cell-Based Architecture explicitly marked “Staff/Principal Extension,” with senior follow-ups at lines 60-65. | Raise to advanced, or separate the staff/principal extension so the displayed level accurately describes the full page. |
| P1-HLDCONCEPTS-07-F12 | `/hld-concepts/search-systems/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `search-systems/THEORY.md:96-159,393-425` covers distributed shard/replica architecture, read/write paths, complexity, and production failure cases; `INTERVIEW-QA.md:230-309` has advanced design and migration questions. | Raise to advanced to reflect its prerequisites, distributed-system trade-offs, scale, and failure depth. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/read-scaling/` | intermediate | advanced | Assumes caching, database replication, and CDN and covers sizing plus failure modes. |
| `/hld-concepts/real-time-updates/` | intermediate | intermediate | Combines delivery channels, fan-out, sizing, and failure trade-offs for standard interview scenarios. |
| `/hld-concepts/redis/` | intermediate | advanced | Staff-level coverage of internals, sizing, cluster failure, and production operations. |
| `/hld-concepts/relational-databases/` | intermediate | advanced | Extends core relational concepts into PostgreSQL internals, replication, and operational tuning. |
| `/hld-concepts/resilience-patterns/` | intermediate | advanced | Includes production fault-containment patterns and a staff/principal cell-architecture extension. |
| `/hld-concepts/resilience/` | intermediate | intermediate | Applies Little's Law, retries, concurrency limits, and load shedding to a standard design problem. |
| `/hld-concepts/search-systems/` | intermediate | advanced | Combines search fundamentals with distributed shards, production failures, and advanced design/migration questions. |
| `/hld-concepts/service-discovery/` | intermediate | intermediate | Covers standard discovery choices and trade-offs, with a modest registry-failure and health-check interview extension. |

## Not checked

- Round B is pending; no independent second-round review or comparison has been performed.
- I used the supplied rendered Playwright crawl as the live-page observation and did not independently open these pages in a browser or rerun the external link checker. The evidence reports HTTP 200 for all eight pages, no broken/blocked links, no console errors, no raw Markdown, no unrendered Mermaid, and no overflow at either viewport. No external 403/429 is recorded.
- Source-based judgments were limited to the listed page material and portal rendering/navigation path; I did not run a site build or perform separate interactive accessibility testing.
