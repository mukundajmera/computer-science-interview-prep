# P1-HLDCONCEPTS-03

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-03-F01 | All eight listed pages | 1 | P2 | Evidence records `h1_count: 3` for every page; e.g. `/hld-concepts/dns/` lists `h1: ["Dns", "DNS#", "Interview Questions: DNS#"]`. `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` renders the page title as an H1; markdown is inserted as HTML at `apps/portal/src/components/content/MarkdownRenderer.tsx:7-10`, and source lessons start with H1s (e.g. `03-hld-concepts/dns/THEORY.md:1`, `INTERVIEW-QA.md:1`). | Keep the page title as the sole H1 and demote source-document top headings when rendered in article pages; preserve heading hierarchy and remove literal trailing `#` from accessible heading text if present. |
| P1-HLDCONCEPTS-03-F02 | `/hld-concepts/distributed-coordination/` | 3 | P1 | Evidence `broken_or_blocked_links`: `"text": "Apache ZooKeeper documentation", "href": "https://zookeeper.apache.org/doc/current/zookeeperProgrammers.html", "status": 404`. | Replace with a verified current official ZooKeeper documentation URL and recheck it. |
| P1-HLDCONCEPTS-03-F03 | `/hld-concepts/distributed-coordination/` | 1, 2 | P2 | `03-hld-concepts/distributed-coordination/THEORY.md:1-5` begins the ZooKeeper lesson; after its first full coverage and related concepts, a second `## ZooKeeper Overview` begins at line 431 and continues through line 528, repeating concepts such as use cases, consistency, trade-offs and takeaways. | Consolidate the repeated overview into the earlier lesson or explicitly distinguish it as a concise recap; avoid presenting a second overlapping lesson body. |
| P1-HLDCONCEPTS-03-F04 | All eight listed pages | 5 | P1 | `apps/portal/src/content/registry.ts:242-252` enumerates HLD concepts from `listDirs` and emits them in that order; `apps/portal/src/components/content/PrevNext.tsx:23-26` states that reading order uses the registry's sorted-directory order. Evidence prev/next chain is Coordination → Rate Limiting → Transactions → Transactions Saga/Outbox → Unique ID → DNS → DynamoDB → Elasticsearch. | Define a learner-oriented sequence rather than inheriting alphabetical folder order. Place the DNS/networking and storage foundations where their prerequisites fit; keep distributed transactions before the Saga/outbox extension, and coordination before the Snowflake worker-assignment discussion. |
| P1-HLDCONCEPTS-03-F05 | `/hld-concepts/dns/` | 1 | P2 | Evidence `title_tag: "Dns"`; `apps/portal/src/content/registry.ts:248` derives the title from the slug, and `apps/portal/src/lib/utils.ts:1-6` title-cases words without acronym exceptions. | Add an explicit display title override so the page title and metadata use “DNS”. |
| P1-HLDCONCEPTS-03-F06 | `/hld-concepts/dynamodb/` | 1 | P2 | Evidence `title_tag: "Dynamodb"`; `apps/portal/src/content/registry.ts:248` derives the title from the slug, and `apps/portal/src/lib/utils.ts:1-6` title-cases words without acronym exceptions. | Add an explicit display title override so the page title and metadata use “DynamoDB”. |
| P1-HLDCONCEPTS-03-F07 | `/hld-concepts/distributed-coordination/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/distributed-coordination/THEORY.md:96-123, 378-414, 467-480` covers ZAB/quorum, watch/session failure handling and consistency/stale-read behavior. | Propose advanced; mark the badge accordingly because the lesson assumes distributed-systems knowledge and covers production failure/consistency details. |
| P1-HLDCONCEPTS-03-F08 | `/hld-concepts/distributed-rate-limiting-scale/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/distributed-rate-limiting-scale/THEORY.md:35-82` covers atomic concurrency, Redis partitions and 1M+ QPS token batching. | Propose advanced; the scale target, concurrency hazards and failure alternatives exceed standard intermediate interview treatment. |
| P1-HLDCONCEPTS-03-F09 | `/hld-concepts/distributed-transactions-saga-outbox/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/distributed-transactions-saga-outbox/THEORY.md:3-60` compares 2PC/Saga and orchestration/choreography and covers isolation anomalies, outbox/CDC and deduplication. | Propose advanced; this extension assumes transaction-pattern foundations and addresses failure and production trade-offs. |
| P1-HLDCONCEPTS-03-F10 | `/hld-concepts/distributed-transactions/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/distributed-transactions/THEORY.md:45-59, 175-244, 270-285` compares patterns and details failure semantics, capacity/retention sizing and observability. | Propose advanced; the multi-pattern design, operational failure handling and scale estimation fit senior-level depth. |
| P1-HLDCONCEPTS-03-F11 | `/hld-concepts/distributed-unique-id/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/distributed-unique-id/THEORY.md:17-68, 86-112` covers epoch rollover, clock drift, worker lifecycle and deep follow-ups. | Propose advanced; correct design requires distributed coordination and clock/concurrency failure reasoning. |
| P1-HLDCONCEPTS-03-F12 | `/hld-concepts/dynamodb/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/dynamodb/THEORY.md:22-67` treats consistency, global-table conflict behavior, capacity, sizing and failure modes. | Propose advanced; the material expects database/HLD background and includes scale and production failure trade-offs. |
| P1-HLDCONCEPTS-03-F13 | `/hld-concepts/elasticsearch/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `03-hld-concepts/elasticsearch/THEORY.md:8-54` covers shard/index internals, sizing and shard/refresh/mapping failure modes. | Propose advanced; shard-level design and operational scale/failure analysis go beyond a basic intermediate introduction. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/distributed-coordination/` | intermediate | advanced | Covers quorum/consensus, stale reads, watch storms and session failure handling. |
| `/hld-concepts/distributed-rate-limiting-scale/` | intermediate | advanced | Explicit 1M+ QPS design, concurrency control and degradation choices. |
| `/hld-concepts/distributed-transactions-saga-outbox/` | intermediate | advanced | Builds on transaction patterns and discusses anomalies, CDC and dedupe/failure trade-offs. |
| `/hld-concepts/distributed-transactions/` | intermediate | advanced | Compares several transaction designs and includes failure semantics, capacity estimates and observability. |
| `/hld-concepts/distributed-unique-id/` | intermediate | advanced | Requires distributed coordination, clock-drift and worker-lifecycle reasoning. |
| `/hld-concepts/dns/` | intermediate | intermediate | Defines the relevant DNS mechanisms and weighs TTL, failover and routing trade-offs at standard HLD interview depth. |
| `/hld-concepts/dynamodb/` | intermediate | advanced | Covers partition behavior, consistency, global-table conflicts, sizing and production failure modes. |
| `/hld-concepts/elasticsearch/` | intermediate | advanced | Covers shard-level read/write behavior, sizing and operational failure modes. |

## Not checked

- No separate live-browser recrawl was run; per task instruction, the supplied 2026-12-05 rendered Playwright crawl is treated as the live-page observation.
- Individual link destinations beyond entries recorded in the supplied `broken_or_blocked_links` field were not independently reopened in a browser. The supplied crawl reports one 404 and no other broken/blocked links for these pages; no 403/429 is treated as dead.
- Round B and Round C are pending and were not performed in this Round A report.
