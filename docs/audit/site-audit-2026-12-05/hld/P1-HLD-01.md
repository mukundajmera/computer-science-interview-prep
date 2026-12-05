# P1-HLD-01 — HLD projects pages

- Task: P1-HLD-01
- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLD-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLD-01-F01 | `/hld/ad-click-aggregator/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` renders the page title as an H1, while `04-hld-projects/ad-click-aggregator/PROBLEM.md:1` and `DESIGN.md:1` also start with `#`. | Keep the page title as the sole H1; render/demote source-document top-level headings to a subordinate heading level. |
| P1-HLD-01-F02 | `/hld/api-gateway/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` plus `04-hld-projects/api-gateway/PROBLEM.md:1` and `DESIGN.md:1` create multiple top-level headings. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F03 | `/hld/bot-detection-platform/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` and `04-hld-projects/bot-detection-platform/PROBLEM.md:1`, `DESIGN.md:1`. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F04 | `/hld/bot-detection/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` and `04-hld-projects/bot-detection/PROBLEM.md:1`, `DESIGN.md:1`. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F05 | `/hld/brokerage-platform/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` and `04-hld-projects/brokerage-platform/PROBLEM.md:1`, `DESIGN.md:1`. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F06 | `/hld/chat-service/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` and `04-hld-projects/chat-service/PROBLEM.md:1`, `DESIGN.md:1`. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F07 | `/hld/collaborative-doc-editor/` | 1 | P1 | Evidence `h1_count: 9`; source `apps/portal/src/components/content/ContentArticlePage.tsx:66` and `04-hld-projects/collaborative-doc-editor/PROBLEM.md:1`, `DESIGN.md:1`. | Keep the page title as the sole H1 and demote Markdown document titles. |
| P1-HLD-01-F08 | `/hld/api-gateway/` | 1 | P2 | Evidence `title_tag: "Api Gateway"` and first H1 `Api Gateway`; `apps/portal/src/content/registry.ts:275` derives titles with `slugToTitle(proj)`, which does not preserve the API acronym. | Add an acronym/title override so the page title reads “API Gateway.” |
| P1-HLD-01-F09 | `/hld/` | 5 | P1 | Evidence `prev_next_links` sequence across the listed projects is Ad Click Aggregator → Api Gateway → Bot Detection → Bot Detection Platform → Brokerage Platform → Chat Service → Collaborative Doc Editor, interleaving advanced and intermediate items. `apps/portal/src/content/registry.ts:263-279` builds projects from `listDirs` without pedagogical ordering; `PrevNext.tsx:25-26` says navigation follows registry order. | Curate the HLD list and its previous/next sequence by prerequisites, then level, then interview frequency (beginner to intermediate to advanced). |
| P1-HLD-01-F10 | `/hld/api-gateway/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `04-hld-projects/api-gateway/PROBLEM.md:4,24-25` specifies distributed rate limiting, auth/resilience and 10M DAU/500M daily requests; `DESIGN.md:156-183` details circuit-breaker failures and production trade-offs. | Propose advanced: the lesson combines several distributed-system concerns, scale assumptions, failure handling, and alternatives. |
| P1-HLD-01-F11 | `/hld/bot-detection/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `04-hld-projects/bot-detection/PROBLEM.md:25,50,68` specifies 500M+ DAU and adversarial detection with sparse labels; its design includes inline scoring, fallback and drift handling. | Propose advanced: it assumes distributed-system and adversarial-ML context and covers production-scale failure and false-positive trade-offs. |
| P1-HLD-01-F12 | `/hld/chat-service/` | 4 | P1 | Evidence `level_badges_shown: ["intermediate"]`; `04-hld-projects/chat-service/PROBLEM.md:31,39,46,96` specifies 10M+ concurrent sessions, 500M DAU scale, ordering/replay and multi-device distributed behavior. | Propose advanced: the content goes beyond a standard warm-up design into high-scale concurrency, durable replay, and consistency. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/` | Mixed (badges for beginner, intermediate, advanced) | No single level (section index) | It lists lessons of different levels; a section-level badge is not meaningful. |
| `/hld/ad-click-aggregator/` | advanced | advanced | The design covers event-time watermarks, late-event corrections, replay/idempotency, and failure histories (`04-hld-projects/ad-click-aggregator/DESIGN.md:307,335,419-420`). |
| `/hld/api-gateway/` | intermediate | advanced | Combines distributed rate limiting, auth, circuit breaking, production scale, and failure trade-offs (`04-hld-projects/api-gateway/PROBLEM.md:4,24-25`; `DESIGN.md:156-183`). |
| `/hld/bot-detection-platform/` | advanced | advanced | Includes two scoring lanes, confidence-aware remediation, investigator feedback, and canary rollback at 500M-DAU scale (`04-hld-projects/bot-detection-platform/DESIGN.md:12,81`). |
| `/hld/bot-detection/` | intermediate | advanced | Assumes very high scale and adversarial drift and examines inline-path/fallback constraints (`04-hld-projects/bot-detection/PROBLEM.md:25,50,68`). |
| `/hld/brokerage-platform/` | advanced | advanced | Covers strong financial consistency, double-entry ledger integrity, exchange failure reconciliation, and high-throughput market data (`04-hld-projects/brokerage-platform/PROBLEM.md:74`; `DESIGN.md:140,259,287,424`). |
| `/hld/chat-service/` | intermediate | advanced | Covers 10M+ concurrent sessions, high throughput, message ordering/replay, and multi-device synchronization (`04-hld-projects/chat-service/PROBLEM.md:31,39,46,96`). |
| `/hld/collaborative-doc-editor/` | advanced | advanced | Covers 10M concurrent sockets, stateful gateway scaling, and concurrent edit convergence (`04-hld-projects/collaborative-doc-editor/DESIGN.md:54,65,77,142`). |

## Changes since 2026-12-04

- The earlier report's multiple-H1 findings and concern about alphabetic/interleaved HLD order remain supported by today's rendered crawl and source review.
- The old section-index claim that a single `advanced` badge represented the whole index is no longer supported: today's evidence records 53 badges across all three levels. The index should have no single lesson level.
- The old completeness findings based on very small static-HTML word counts are not reproduced by today's client-rendered evidence (`words_in_main` is 4,887–9,097 for project pages, versus task source-word figures of 5,068–9,439). The route assembles Problem/Design/Approach and depth documents in `apps/portal/src/app/hld/[project]/page.tsx:51-69`; no evidence indicates the lesson is cut off or that substantial lesson content requires GitHub.
- Prior concerns that source-diagram or case-study GitHub links make pages incomplete or are dead are dropped: today's evidence reports no broken/blocked links, and diagrams render (`mermaid_rendered_svgs` is 1 on diagram pages, 5 on Chat Service). They are supplementary source/case-study links, not evidence of missing lesson material.
- The previous `Api Gateway` casing issue remains visible in today's `title_tag` and H1 evidence.

## Not checked

- I relied on the supplied rendered Playwright crawl as the live-page observation; I did not independently open the live pages or click every link. Its record reports all eight task URLs returned HTTP 200, and `broken_or_blocked_links: []` for each.
- I did not verify link targets independently beyond the supplied polite link-check results; no blocked external links were reported in this evidence set.
- I did not independently test keyboard/screen-reader heading navigation or interactive controls. The duplicate H1 count is directly recorded in the rendered evidence; other accessibility behavior remains unverified.
