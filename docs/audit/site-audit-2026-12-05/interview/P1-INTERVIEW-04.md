# P1-INTERVIEW-04

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-04-F01 | All 14 task pages | 4 | P1 | Evidence records `"level_badges_shown": []` and `"level_badge_count": 0` for every listed page. The interview route passes only `problemTitle` and a type-based template (`apps/portal/src/app/interview/[type]/[project]/page.tsx:26-34`), although difficulty exists in `apps/portal/src/components/interview/interview-data.ts` (for example lines 497-501). | Pass and display each problem's level on the session page; align the assigned value with the proposals below. |
| P1-INTERVIEW-04-F02 | All 14 task pages | 6 | P1 | Evidence records `"prev_next_links": []`, `"has_previous": false`, and `"has_next": false` on every page. The route renders the stepper and reveal panel only (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`); the stepper's Previous/Next controls navigate steps, not problem pages (`apps/portal/src/components/interview/InterviewStepper.tsx:168-188`). | Add previous/next problem links alongside the section breadcrumb, or provide equivalent section-list navigation. |
| P1-INTERVIEW-04-F03 | `/interview/lld/ad-click-aggregator/` | 2 | P1 | Its reveal source is only 25 words; it says “To view the complete coach answer, see the [Strong Answer]” (`solutions/lld-ad-click-aggregator.md:1-5`). The task evidence reports only 94 words in the page's main content (`words_in_main: 94`). | Include the coach answer in the reveal content, or provide a first-party rendered answer that remains within the interview flow rather than sending the learner to a source document. |
| P1-INTERVIEW-04-F04 | `/interview/lld/atm-system/` | 2 | P1 | The reveal source directs readers to the full canonical answer (`solutions/lld-atm-system.md:9-14`); the visible answer gives only brief takeaways after that link (`solutions/lld-atm-system.md:18-22`). | Keep the complete canonical answer available in the page's reveal, not merely a link to it. |
| P1-INTERVIEW-04-F05 | `/interview/lld/atm-system/` | 7 | P1 | The ATM coach answer's takeaways include “Concurrent opposite-direction transfers preserve total account money” and locks ordered by account ID (`solutions/lld-atm-system.md:18-22`), which are bank-transfer concerns rather than ATM behavior. | Replace the unrelated transfer-system material with ATM-specific interview guidance and examples. |
| P1-INTERVIEW-04-F06 | `/interview/lld/ad-click-aggregator/`, `/interview/lld/amazon-locker/`, `/interview/lld/atm-system/` | 5 | P1 | The LLD list is sorted alphabetically, not by level (`apps/portal/src/content/interviews.ts:74-91`), so Ad Click Aggregator appears before Amazon Locker and ATM despite their respective advanced/intermediate content (`apps/portal/src/components/interview/interview-data.ts:784-802`; `solutions/lld-amazon-locker.md:1-5`; `solutions/lld-atm-system.md:1-5`). | Put intermediate practice before advanced cases within each type, ordering by prerequisites and interview frequency rather than alphabetically. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/hld/price-tracking-service/` | — (no badge shown) | Intermediate | Standard HLD interview application; the answer outline frames requirements, capacity, API/data model and trade-offs without the rubric's sustained senior-scale depth. |
| `/interview/hld/quick-commerce-delivery/` | — (no badge shown) | Intermediate | Standard HLD problem with a worked architecture outline and trade-offs, but not enough production-depth detail to require advanced prerequisites. |
| `/interview/hld/realtime-metrics-platform/` | — (no badge shown) | Advanced | Real-time aggregation, cardinality and streaming failure trade-offs assume several distributed-systems concepts. |
| `/interview/hld/ride-sharing/` | — (no badge shown) | Advanced | Geospatial matching and real-time trip state require cross-cutting scale and consistency reasoning. |
| `/interview/hld/scaling-patterns/` | — (no badge shown) | Advanced | Compares read/write/blob/async scaling patterns and presumes HLD fundamentals across multiple topics. |
| `/interview/hld/social-post-search/` | — (no badge shown) | Intermediate | A standard search-system design prompt applying capacity, API/data-model and architecture choices; the coach outline is not deeply production-specific. |
| `/interview/hld/ticketing-platform/` | — (no badge shown) | Advanced | High-contention inventory/seat allocation demands concurrency, correctness and failure analysis. |
| `/interview/hld/url-shortener/` | — (no badge shown) | Intermediate | A common HLD interview problem centered on a small set of core design trade-offs, suitable after basic HLD concepts. |
| `/interview/hld/video-recommendations/` | — (no badge shown) | Advanced | Recommendation pipelines combine ranking, data processing and serving trade-offs across multiple systems. |
| `/interview/hld/video-streaming/` | — (no badge shown) | Advanced | Large media delivery requires distributed storage, encoding, CDN and playback reliability trade-offs. |
| `/interview/hld/web-crawler/` | — (no badge shown) | Intermediate | Standard HLD exercise applying queues, deduplication and scale concepts; the source outline is a short interview scaffold. |
| `/interview/lld/ad-click-aggregator/` | — (no badge shown) | Advanced | Event aggregation requires concurrency/idempotency reasoning and a complete answer currently lives outside the short coach wrapper. |
| `/interview/lld/amazon-locker/` | — (no badge shown) | Intermediate | The canonical answer is explicitly labeled Intermediate and focuses on familiar entity/state modeling plus bounded concurrency concerns. |
| `/interview/lld/atm-system/` | — (no badge shown) | Intermediate | The answer centers on a standard state-pattern LLD problem; its concurrency and failure cases are useful interview application, not evidence alone of senior-level scope. |

## Not checked

- Round A used the supplied rendered-crawl record as the live-page observation; I did not independently open or recrawl the live pages.
- I did not operate the timer, advance through every step, or activate “Reveal Solution.” Therefore the reveal fetch/content rendering and step-control behavior were not independently verified.
- Link check status is taken from the supplied evidence only: each record has `broken_or_blocked_links: []`; I did not make separate link requests. The evidence reports no external links on these pages.
