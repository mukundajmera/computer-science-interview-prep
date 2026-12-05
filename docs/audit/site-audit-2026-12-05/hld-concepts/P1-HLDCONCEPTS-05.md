# P1-HLDCONCEPTS-05

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-05.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-05-F01 | All eight pages in this task | 1 | P1 | The evidence records `h1_count: 3` on all eight pages, with each page's first H1 being the portal title and additional H1s for the theory and interview documents (for example, `/hld-concepts/message-queues/`: `h1`: `Message Queues`, `Message Queues#`, `Interview Questions: Message Queues#`). `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` supplies the page H1; source document H1s include `03-hld-concepts/message-queues/THEORY.md:1` and `INTERVIEW-QA.md:1`. | Keep one page-level H1; normalize the embedded document title headings to a lower heading level (or omit redundant leading titles) while preserving a logical heading hierarchy. |
| P1-HLDCONCEPTS-05-F02 | All eight pages in this task | 5 | P1 | Evidence `prev_next_links` shows the run `Message Queues → Microservice Security → Microservices Communication → Mlops → Mongodb → Monitoring Observability → Multi Region Active Active → Mysql`. `apps/portal/src/content/registry.ts:242` builds concept order from `listDirs`, and `apps/portal/src/content/loader.ts:75-86` sorts directory names alphabetically; `apps/portal/src/components/content/PrevNext.tsx:22-26` and `:98-103` say navigation follows that registry order. This orders by name rather than prerequisites, as required by `docs/backlog/site-audit/LEVEL-RUBRIC.md` (“Ordering inside a section”). | Use an explicit pedagogical order for HLD concepts, putting prerequisite topics before dependent ones (e.g. microservices communication before security; database fundamentals/replication before MySQL, MongoDB, and multi-region replication; observability before MLOps). Keep adjacent-page navigation consistent with that order. |
| P1-HLDCONCEPTS-05-F03 | `/hld-concepts/mlops/` | 2 | P1 | Evidence `github_link_samples` includes repeated links to `feature-store-architecture.md` and `model-inference-serving.md` (9 GitHub links total). `03-hld-concepts/mlops/THEORY.md:7` says the two guides “go deep” on feature consistency and serving cost/latency; `:82-84` links them. The portal route only loads `THEORY.md` and `INTERVIEW-QA.md` (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-55`), so these two substantial companion lessons are not readable on the portal page and the reader is sent to GitHub. | Make both companion guides available as portal content (or fold their essential lesson material into the portal page) and clearly distinguish optional deeper reading from required lesson content. |
| P1-HLDCONCEPTS-05-F04 | `/hld-concepts/microservice-security/`, `/hld-concepts/mongodb/` | 1 | P2 | Evidence `overflow_390px` reports `wide: 1` for Microservice Security and `wide: 10` for MongoDB (both have `docScroll: false`); at 1280px both report `wide: 0`. | Inspect the wide elements at 390px and ensure tables, code, or other wide content fit, wrap, or scroll within their own container without clipping. |
| P1-HLDCONCEPTS-05-F05 | `/hld-concepts/mysql/` | 3 | P2 | Evidence `broken_or_blocked_links` reports status `403` for five MySQL 8.4 documentation targets (repeated in Theory and Q&A): `https://dev.mysql.com/doc/refman/8.4/en/innodb-introduction.html`, `https://dev.mysql.com/doc/refman/8.4/en/innodb-index-types.html`, `https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html`, `https://dev.mysql.com/doc/refman/8.4/en/replication.html`, and `https://dev.mysql.com/doc/refman/8.4/en/explain.html`. The evidence method notes that external 403/429 may be bot blocking. | Verify these documentation links in a normal browser; do not classify them as dead based on this crawl alone. If a target is truly unavailable, replace it with the current official documentation URL. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/message-queues/` | intermediate | intermediate | Combines queue models, delivery guarantees, partitioning, Kafka trade-offs, and standard interview scenarios; assumes async-processing basics. |
| `/hld-concepts/microservice-security/` | intermediate | advanced | Covers multiple security mechanisms and threat modeling—OAuth/OIDC, JWT/JWKS, mTLS, SPIFFE/SPIRE, gateway/sidecar boundaries—and assumes microservices and API-gateway context. |
| `/hld-concepts/microservices-communication/` | intermediate | intermediate | Compares sync/async patterns and resilience trade-offs at standard system-design interview depth. |
| `/hld-concepts/mlops/` | intermediate | advanced | Connects ML lifecycle, feature consistency, drift, rollout, and model-serving cost/latency, with substantial cross-topic prerequisites and linked deep dives. |
| `/hld-concepts/mongodb/` | intermediate | intermediate | Applies document modeling, indexing, transactions, replication, and sharding with trade-offs and interview questions; standard database-design interview scope. |
| `/hld-concepts/monitoring-observability/` | intermediate | advanced | Goes beyond introductory signals into SLOs, tail fan-out, coordinated omission, load-test validity, and production/GenAI observability. |
| `/hld-concepts/multi-region-active-active/` | intermediate | advanced | Assumes CAP, replication, partitioning, DNS/load balancing, and compares conflict resolution, lag, split-brain, and residency failure modes. |
| `/hld-concepts/mysql/` | intermediate | intermediate | Covers InnoDB data/index design, isolation, replication, scaling, and failure trade-offs at standard database interview depth. |

## Not checked

- I did not independently open or click through the live pages in a separate browser session. Per task instruction, I treated the supplied rendered Playwright crawl as the live-page observation for all eight pages, including rendering, navigation presence, layout, and link-check results.
- The external MySQL 403 responses were not independently verified in a normal browser; they are reported as P2 “verify in browser,” not as dead links.
- I did not run a fresh live-site crawl or individually test every URL outside the supplied evidence. I inspected the route, registry/navigation, rendering components, and relevant source content to explain the observed issues and judge levels/order/completeness.
