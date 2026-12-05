# P1-HLDCONCEPTS-06

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-06-F01 | All eight listed pages | 1 | P2 | Evidence JSON `pages[].h1_count` is `3` on every page; each `h1` list contains the page title plus headings from both THEORY and INTERVIEW-QA. Source: `apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-63` loads both files; `apps/portal/src/content/markdown-sections.ts:20-27` renders each as Markdown; `03-hld-concepts/network-protocol-evolution/THEORY.md:1` and `INTERVIEW-QA.md:1` begin with H1 headings. | Preserve one page-level H1 and demote embedded document titles to H2 (or normalize Markdown heading levels before render) so heading hierarchy reflects the page outline. |
| P1-HLDCONCEPTS-06-F02 | `/hld-concepts/network-protocol-evolution/` | 2 | P1 | Evidence JSON reports only 2 GitHub links, both diagram `.mmd` sources. The route loads only `theory` and `interviewQA` (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-55`); `03-hld-concepts/network-protocol-evolution/` also contains `COMPARISON.md`, `PITFALLS.md`, and `FOLLOW-UPS.md` (e.g. `COMPARISON.md:7-9`, `PITFALLS.md:3-6`, `FOLLOW-UPS.md:7-8`), none included by the route. | Add the comparison, pitfalls, and seniority-grouped follow-ups to the rendered lesson or link them to first-party portal pages; avoid leaving substantial interview material undiscoverable. |
| P1-HLDCONCEPTS-06-F03 | `/hld-concepts/observability/` | 2 | P1 | Evidence JSON `github_link_samples` sends readers to `distributed-tracing-opentelemetry.md` on GitHub. The page route renders only THEORY and INTERVIEW-QA (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-55`); `03-hld-concepts/observability/README.md:5-7` lists the separate tracing/OpenTelemetry guide and demos, while `THEORY.md:7` identifies it as the deep dive. | Render the tracing guide (and clearly identify any demos not included) in the portal or provide an in-portal route so core lesson material is not GitHub-only. |
| P1-HLDCONCEPTS-06-F04 | `/hld-concepts/object-storage/` | 1 | P2 | Evidence JSON `pages[].overflow_390px` for this route has `wide: 1` (`docScroll: false`); desktop `overflow_1280px.wide` is `0`. | Identify the overflowing child and make it wrap or scroll within its own container on narrow screens; verify at 390 px. |
| P1-HLDCONCEPTS-06-F05 | HLD concepts sequence (all eight listed pages) | 5 | P1 | Evidence JSON `prev_next_links` shows a slug-alphabetical chain (for example `Observability` → `Pacelc Theorem` → `Pattern Selection` → `Postgresql` → `Rate Limiting`). Source `apps/portal/src/content/registry.ts:242-252` iterates `listDirs("03-hld-concepts")`; `apps/portal/src/components/content/PrevNext.tsx:22-26` says navigation follows sorted directory order. This conflicts with `docs/backlog/site-audit/LEVEL-RUBRIC.md` (“Ordering inside a section”: prerequisites first; alphabetical order is never a reason). | Replace alphabetical sequence with prerequisite- and level-based grouping: put fundamentals before dependent database/distributed-system topics, place the distributed rate-limiting scale deep dive after rate limiting, and put Pattern Selection near the end as a synthesis. Ensure previous/next links follow that learner sequence. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/network-protocol-evolution/` | intermediate | advanced | Assumes TCP/HTTP fundamentals and compares transport, handshake, HoL, security, fallback, and middlebox failure trade-offs, including senior/staff follow-ups (`03-hld-concepts/network-protocol-evolution/THEORY.md:10-66`; `FOLLOW-UPS.md:21-47`). |
| `/hld-concepts/nosql-databases/` | intermediate | advanced | Combines data models with partitioning, consistency, conflict resolution, operations, and multi-region deployment; this is production-oriented breadth beyond a standard two-topic interview application (`03-hld-concepts/nosql-databases/THEORY.md:47-133`). |
| `/hld-concepts/object-storage/` | intermediate | advanced | Includes PB-scale capacity arithmetic, erasure coding, scrubbing, replication, failure modes, and cross-region consistency decisions (`03-hld-concepts/object-storage/THEORY.md:75-103`, `158-200`, `252-257`). |
| `/hld-concepts/observability/` | intermediate | intermediate | Applies metrics, logs, traces, SLO burn-rate alerting, and telemetry-volume estimation to interview problems; it combines concepts and trade-offs but remains a standard HLD application (`03-hld-concepts/observability/THEORY.md:17-50`). |
| `/hld-concepts/pacelc-theorem/` | intermediate | advanced | Assumes CAP and distributed-database consistency knowledge and analyzes partition and normal-operation trade-offs, region latency, and operation-scoped consistency (`03-hld-concepts/pacelc-theorem/THEORY.md:10-65`). |
| `/hld-concepts/pattern-selection/` | intermediate | intermediate | Synthesizes familiar HLD patterns through decision matrices, constraints, and trade-offs; appropriate for applying basics in a standard design interview (`03-hld-concepts/pattern-selection/THEORY.md:17-83`). |
| `/hld-concepts/postgresql/` | intermediate | advanced | Requires database/concurrency fundamentals and covers MVCC, vacuum, index selection, replication, partitioning, and production pool/WAL risks (`03-hld-concepts/postgresql/THEORY.md:8-72`). |
| `/hld-concepts/rate-limiting/` | intermediate | advanced | Goes beyond algorithm selection into Redis-backed distributed enforcement, hot-key behavior, failure policy, and production-scale follow-up concerns (`03-hld-concepts/rate-limiting/THEORY.md:183-208`, `297-383`, `427-463`). |

## Not checked

- Round A used the supplied rendered Playwright crawl and polite external-link check as the live-page evidence; no additional interactive browser session was run.
- All eight pages returned HTTP 200 in the supplied evidence. No page was unreachable. The evidence records no broken/blocked links, console errors, raw Markdown, unrendered Mermaid, or desktop overflow; the one 390 px overflow is recorded above.
- External links were not independently rechecked. The supplied evidence reports no external links for these pages; it notes that external-host 403/429 responses, if any, can be bot blocking and must be treated as P2 “verify in browser,” not dead links.
- Round B and Round C have not been performed.
