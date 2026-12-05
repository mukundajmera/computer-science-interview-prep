# P1-INTERVIEW-03 — Interview mode HLD pages

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-03-F01 | `/interview/hld/ad-click-aggregator/`, `/interview/hld/job-scheduler/`, `/interview/hld/metrics-monitoring/`, `/interview/hld/payment-system/` | 2 | P1 | Their coach answers are generic 26-line templates: e.g. `solutions/hld-ad-click-aggregator.md:7-26` says to clarify requirements, start with an unspecified capacity envelope, and use a metadata store/log/worker pipeline, without a problem-specific design. The same generic text appears in `solutions/hld-job-scheduler.md:7-26`, `solutions/hld-metrics-monitoring.md:7-26`, and `solutions/hld-payment-system.md:7-26`. The page embeds these answers through `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-34` and `SolutionReveal`. | Replace each generic answer with a worked solution specific to the named problem (requirements, concrete capacity assumptions, APIs/data model, architecture, and trade-offs). The corresponding `04-hld-projects/<slug>/` materials can supply the missing detail. |
| P1-INTERVIEW-03-F02 | All 14 pages listed below | 4 | P1 | Evidence JSON `pages[*].level_badges_shown` is `[]` and `level_badge_count` is `0` for every page. By contrast, `apps/portal/src/components/interview/interview-data.ts:567-592,602-613,714-753` marks these HLD problems `difficulty: "advanced"`; `InterviewStepper.tsx:56-60` renders the title and HLD/time badge but no difficulty badge. | Show an Advanced label on each page, consistent with its multi-stage HLD exercise (capacity, APIs/data, architecture, deep dives and trade-offs). Complete the four generic coach answers identified in F01 so the advanced rating is also supported by the material. |
| P1-INTERVIEW-03-F03 | All 14 pages listed below | 5 | P1 | The rendered list receives items in the registration order from the curated source array (`apps/portal/src/app/interview/page.tsx:28-36`, `apps/portal/src/content/interviews.ts:49-68`); the source sequence is not documented as prerequisite/level order (`apps/portal/src/components/interview/interview-data.ts:473-488,567-613,714-753`). These exercises all carry the same advanced metadata and have no prerequisite cues, so a learner cannot infer progression from the list. The task roster shows the 14 audited titles, while live evidence reports no displayed level labels (`level_badges_shown: []`). | Use an explicit sequence or prerequisite tags: place infrastructure foundations (for example, distributed cache) before dependent feed/real-time and policy systems, then put concurrency- and correctness-sensitive collaboration, auction, payment, and brokerage problems after their prerequisites. Explain ties by interview frequency rather than registration history. |
| P1-INTERVIEW-03-F04 | All 14 pages listed below | 6 | P1 | For every page, evidence JSON has `prev_next_links: []`, `has_previous: false`, and `has_next: false`; the breadcrumb field is `true`. The route renders `InterviewStepper` and `SolutionReveal` only (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`), with no previous/next component. | Add previous/next HLD-problem navigation while retaining the breadcrumb back to Interview Mode; make boundary states explicit. |

Pages covered by grouped findings: `/interview/hld/ad-click-aggregator/`, `/interview/hld/bot-detection-platform/`, `/interview/hld/bot-detection/`, `/interview/hld/brokerage-platform/`, `/interview/hld/collaborative-doc-editor/`, `/interview/hld/content-moderation-platform/`, `/interview/hld/content-moderation/`, `/interview/hld/distributed-cache/`, `/interview/hld/job-scheduler/`, `/interview/hld/live-comments/`, `/interview/hld/metrics-monitoring/`, `/interview/hld/news-feed/`, `/interview/hld/online-auction/`, `/interview/hld/payment-system/`.

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/hld/ad-click-aggregator/` | - (no badge) | Advanced | HLD requires capacity, durable ingestion, aggregation correctness, cardinality and retention trade-offs; replace the generic coach answer to substantiate this depth. |
| `/interview/hld/bot-detection-platform/` | - (no badge) | Advanced | The coach answer addresses high-scale risk evaluation, staged enforcement and investigator workflows; this combines scale and failure/policy trade-offs. |
| `/interview/hld/bot-detection/` | - (no badge) | Advanced | The answer spans behavioral signals, false-positive controls, graduated actions and API/data design, requiring multiple distributed-system concerns. |
| `/interview/hld/brokerage-platform/` | - (no badge) | Advanced | The answer has strict order correctness and low-latency quote/command goals; the financial consistency and failure constraints fit senior-level HLD. |
| `/interview/hld/collaborative-doc-editor/` | - (no badge) | Advanced | Concurrent editing, convergence, presence and durability require concurrency/consistency reasoning and alternative design trade-offs. |
| `/interview/hld/content-moderation-platform/` | - (no badge) | Advanced | The answer combines scale, precision targets, human review and staged enforcement with audit requirements. |
| `/interview/hld/content-moderation/` | - (no badge) | Advanced | The answer asks for multi-modal moderation, low-prevalence risk estimation and review-queue/latency trade-offs. |
| `/interview/hld/distributed-cache/` | - (no badge) | Advanced | The answer includes a 1 TB working set, high throughput, node churn, TTL/eviction and availability considerations. |
| `/interview/hld/job-scheduler/` | - (no badge) | Advanced | A scheduler entails retries/replay, hotspots and worker pipeline correctness; its current coach answer is generic and needs a worked solution. |
| `/interview/hld/live-comments/` | - (no badge) | Advanced | The answer covers read/write pressure, real-time paths, retries, replay, degraded modes and correctness boundaries. |
| `/interview/hld/metrics-monitoring/` | - (no badge) | Advanced | Metrics design entails cardinality, ingestion/retention and query serving trade-offs; its current coach answer is generic and needs a worked solution. |
| `/interview/hld/news-feed/` | - (no badge) | Advanced | The answer combines personalized/aggregated feeds, freshness, pagination, scale and eventual-consistency trade-offs. |
| `/interview/hld/online-auction/` | - (no badge) | Advanced | Auction design needs correctness under competing bids, ordering and high-contention failure handling; a senior-level system-design exercise. |
| `/interview/hld/payment-system/` | - (no badge) | Advanced | Payment design requires idempotency, durable processing and correctness under retries/replay; its current coach answer is generic and needs a worked solution. |

## Not checked

- The supplied Playwright evidence was treated as the live-page observation, as instructed; I did not perform a separate browser session.
- The supplied JSON does not document clicking **Reveal Solution** or the resulting fetch/render. The page source shows this uses a client-side fetch of the static reveal route (`apps/portal/src/components/content/RevealPanel.tsx`), but runtime behavior of that interaction was not independently verified. Thus the external/internal links reported by the polite link checker are not evidence that this interactive fetch works.
- No live link failures were observed in the supplied evidence: each record has `broken_or_blocked_links: []` and `console_errors: []`. No tone issue was identified from the supplied rendered-page metrics and the inspected source.
