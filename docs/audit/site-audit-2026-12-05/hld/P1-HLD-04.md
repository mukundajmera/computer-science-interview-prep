# P1-HLD-04 — HLD projects pages 4 of 7

- **Round A:** Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- **Round B:** Phase 2 Instinct AI (pending)
- **Date:** 2026-12-05
- **Live evidence:** `docs/audit/site-audit-2026-12-05/evidence/P1-HLD-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLD-04-F01 | `/hld/job-scheduler/` | 1 | P1 | Evidence `pages[0].h1_count` is `9`; `pages[0].h1` includes the page title plus eight document headings. The route renders all source sections (see `apps/portal/src/app/hld/[project]/page.tsx:51-69`); `04-hld-projects/job-scheduler/PROBLEM.md:1` starts with `# Job Scheduler`. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F02 | `/hld/kafka-distributed-broker/` | 1 | P1 | Evidence `pages[1].h1_count` is `9`; `pages[1].h1` lists eight additional headings after the page title. `04-hld-projects/kafka-distributed-broker/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F03 | `/hld/key-value-store/` | 1 | P1 | Evidence `pages[2].h1_count` is `9`; `pages[2].h1` lists eight additional headings after the page title. `04-hld-projects/key-value-store/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F04 | `/hld/live-comments/` | 1 | P1 | Evidence `pages[3].h1_count` is `9`; `pages[3].h1` lists eight additional headings after the page title. `04-hld-projects/live-comments/PROBLEM.md:2` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F05 | `/hld/live-video-streaming-pipeline/` | 1 | P1 | Evidence `pages[4].h1_count` is `9`; `pages[4].h1` lists eight additional headings after the page title. `04-hld-projects/live-video-streaming-pipeline/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F06 | `/hld/metrics-monitoring/` | 1 | P1 | Evidence `pages[5].h1_count` is `9`; `pages[5].h1` lists eight additional headings after the page title. `04-hld-projects/metrics-monitoring/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F07 | `/hld/multi-region-active-active/` | 1 | P1 | Evidence `pages[6].h1_count` is `9`; `pages[6].h1` lists eight additional headings after the page title. `04-hld-projects/multi-region-active-active/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F08 | `/hld/nearby-friends/` | 1 | P1 | Evidence `pages[7].h1_count` is `9`; `pages[7].h1` lists eight additional headings after the page title. `04-hld-projects/nearby-friends/PROBLEM.md:1` begins with an H1. | Demote imported document title headings one level (while preserving nested heading hierarchy) so the page has one H1. |
| P1-HLD-04-F09 | HLD project sequence (includes all eight audited pages) | 5 | P1 | `apps/portal/src/content/loader.ts:75-86` sorts directory names alphabetically; `apps/portal/src/content/registry.ts:261-264` uses that order for HLD projects. The live neighbors confirm Job Scheduler → Kafka → Key Value → Live Comments → Live Video → Metrics → Multi Region → Nearby Friends (`evidence pages[0..7].prev_next_links`). This is lexical, not prerequisite/level order. | Define an explicit pedagogical order in the HLD project registry: put foundational storage/messaging/observability designs first, then scheduler and realtime applications, with live-video and multi-region active-active later; align the section list and previous/next navigation to it. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/job-scheduler/` | advanced | advanced | Retain: the design tackles 100M jobs/day, trigger SLAs, shard failover, and delivery semantics (`04-hld-projects/job-scheduler/DESIGN.md:20-45`). |
| `/hld/kafka-distributed-broker/` | intermediate | advanced | Hundreds of brokers for PB-scale retention, throughput/bandwidth constraints, replication, and consensus exceed a standard interview baseline (`04-hld-projects/kafka-distributed-broker/DESIGN.md:43-51`). |
| `/hld/key-value-store/` | intermediate | advanced | Explicit Core/Staff target plus quorum consistency, vector clocks, LSM behavior, and multi-DC failure handling (`04-hld-projects/key-value-store/DESIGN.md:1-3`; `04-hld-projects/key-value-store/APPROACH.md:93-140`). |
| `/hld/live-comments/` | advanced | advanced | Retain: millions of concurrent viewers, sub-250 ms fanout, replay, moderation, and hot-stream failure cases (`04-hld-projects/live-comments/PROBLEM.md:18-40`). |
| `/hld/live-video-streaming-pipeline/` | intermediate | advanced | Ten million viewers, 30 Tbps egress, and a 10M-request/s manifest challenge require production-scale alternatives and failure analysis (`04-hld-projects/live-video-streaming-pipeline/PROBLEM.md:34-43`). |
| `/hld/metrics-monitoring/` | intermediate | advanced | Multi-million samples/s ingestion, cardinality control, retention tiers, and alerting trade-offs are advanced scale/failure material (`04-hld-projects/metrics-monitoring/DESIGN.md:44-50`). |
| `/hld/multi-region-active-active/` | intermediate | advanced | Cross-continent replication, conflict resolution, read-after-write, regional failover, and five-nines targets are senior-level concerns (`04-hld-projects/multi-region-active-active/PROBLEM.md:5-25`). |
| `/hld/nearby-friends/` | intermediate | advanced | At 10M DAU the design sizes for 33K location updates/s and 1.33M fanout pushes/s, combining geospatial indexing, presence, and realtime fanout (`04-hld-projects/nearby-friends/PROBLEM.md:19-30`). |

## Not checked

- No listed page was unreachable in the supplied live crawl: all eight records report HTTP 200 and no load error. I used the provided rendered crawl as the live-page observation rather than independently repeating Playwright/browser interaction.
- Link check results are limited to the supplied one-attempt polite check (`evidence.method`); no link was reported broken or blocked for these pages. This does not establish that a link failing only intermittently is always available.
- The crawl flags some headings as having no body. I did not report these as empty sections because source inspection shows content nested under the flagged headings (for example, the job-scheduler requirements and design sections, `04-hld-projects/job-scheduler/DESIGN.md:3-35`).
- Round B has not been run; its independent verification and comparison remain pending.
