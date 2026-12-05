# P1-REVEAL-07

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-07.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-07-F01 | `/reveal/solution/hld/job-scheduler/`, `/metrics-monitoring/`, `/payment-system/`, `/live-comments/`, `/online-auction/`, `/price-tracking-service/` | 2 | P1 | `solutions/hld-job-scheduler.md:15-23`, `solutions/hld-metrics-monitoring.md:15-23`, and `solutions/hld-payment-system.md:15-23` repeat the same generic metadata-store/log/worker, retries/replay, and retention outline; `solutions/hld-live-comments.md:18-36`, `solutions/hld-online-auction.md:18-36`, and `solutions/hld-price-tracking-service.md:18-36` likewise use generic read/write/async and hotspot/recovery prompts rather than a worked answer for the named system. The live evidence shows these pages contain only 93–146 words in main (`words_in_main`). | Replace each template-like outline with a problem-specific worked design: relevant entities and APIs, concrete architecture, critical correctness/failure cases, trade-offs, and an example scale envelope. |
| P1-REVEAL-07-F02 | `/reveal/solution/hld/content-moderation/` | 4 | P1 | `solutions/hld-content-moderation.md:9-51` labels the page `Difficulty: Advanced`, but has no scale targets and only brief design/trade-off bullets; contrast the rubric's Advanced signal for scale, failure modes, alternatives, and production detail (`docs/backlog/site-audit/LEVEL-RUBRIC.md`, “Signals”). | Relabel as Intermediate, or add senior-level scale estimates, failure modes, and a deeper comparison of viable designs. |
| P1-REVEAL-07-F03 | All 12 pages in the task | 6 | P1 | Evidence for each page has `prev_next_links: []`, `has_previous: false`, and `has_next: false`; each has only `link_counts.internal: 1`. `apps/portal/src/components/layout/Breadcrumb.tsx:15-24,38-45` links only known route prefixes; the reveal page renders just Markdown (`apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:33-36`) and has no section or neighbor navigation. | Add a working link back to the HLD solution list and previous/next solution links in a learner-appropriate order. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/solution/hld/collaborative-doc-editor/` | Advanced (source label; no badge) | Advanced | Scale, concurrent editing/convergence, reconnect replay, and failover are senior-level concerns. |
| `/reveal/solution/hld/content-moderation-platform/` | Advanced (source label; no badge) | Advanced | Includes 1B items/day, decision latency, precision guardrails, drift, and rollout controls. |
| `/reveal/solution/hld/content-moderation/` | Advanced (source label; no badge) | Intermediate | Standard system-design concerns and trade-offs are outlined, but the page lacks the scale and production depth expected for Advanced. |
| `/reveal/solution/hld/distributed-cache/` | Advanced (source label; no badge) | Advanced | 100K+ req/s, 1 TB working set, churn/failover, and consistency alternatives require distributed-systems knowledge. |
| `/reveal/solution/hld/job-scheduler/` | Advanced (source label; no badge) | Intermediate | It names retries, replay, and retention but gives no concrete scale, scheduler-specific failure behavior, or alternatives. |
| `/reveal/solution/hld/live-comments/` | Advanced (source label; no badge) | Intermediate | The outline combines event delivery, retries/replay, and hotspots, but lacks scale estimates and worked production trade-offs. |
| `/reveal/solution/hld/metrics-monitoring/` | Advanced (source label; no badge) | Intermediate | The generic outline mentions retention and cardinality but supplies no monitoring-specific scale, failure analysis, or design comparison. |
| `/reveal/solution/hld/news-feed/` | Advanced (source label; no badge) | Advanced | Handles read amplification, skew, hybrid fan-out, cursor consistency, and degraded ranking behavior. |
| `/reveal/solution/hld/online-auction/` | Advanced (source label; no badge) | Intermediate | The outline mentions correctness and hotspots but does not work through auction-specific ordering, concurrency, scale, or failure cases. |
| `/reveal/solution/hld/payment-system/` | Advanced (source label; no badge) | Intermediate | Idempotency and retries are only generic prompts; payment-specific correctness, failure handling, and production trade-offs are absent. |
| `/reveal/solution/hld/price-tracking-service/` | Advanced (source label; no badge) | Intermediate | The page gives generic worker/read-path prompts without price-tracking scale, freshness, ingestion, or failure trade-offs. |
| `/reveal/solution/hld/quick-commerce-delivery/` | Advanced (source label; no badge) | Advanced | Includes regional scale pressure, inventory correctness/OCC, bounded-staleness reads, and regional failover. |

## Round B

Pending (Phase 2 Instinct AI). No round A finding has yet been independently confirmed or marked not reproducible, and no round B-only findings have been added.

## Not checked

- Check 5 (ordering): the pages are standalone reveal routes, and the captured page evidence exposes no solution-list order. No live list view was inspected, so I cannot recommend a before/after placement.
- Round B and Round C were not performed in this run; Round B remains pending.
