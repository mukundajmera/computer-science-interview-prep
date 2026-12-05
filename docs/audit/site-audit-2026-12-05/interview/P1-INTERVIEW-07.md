# P1-INTERVIEW-07

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-07.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-07-F01 | All 14 listed pages: `/interview/lld/online-shopping-cart/`, `/parking-lot/`, `/payment-gateway-router/`, `/payment-system/`, `/price-tracking-service/`, `/rate-limiter/`, `/restaurant-management/`, `/ride-sharing-system/`, `/rideshare-matching-engine/`, `/snake-and-ladder/`, `/social-post-search/`, `/splitwise/`, `/stack-overflow/`, `/task-planner/` | 2 | P1 | Evidence records `words_in_main` 90–94 and `link_counts.internal: 2` for each. The 12 wrapper answers delegate the canonical material: e.g. `solutions/lld-online-shopping-cart.md:11-14` says the definitive answer is in project documentation; `solutions/lld-price-tracking-service.md:3-5` links to its Strong Answer. `solutions/lld-social-post-search.md` and `solutions/lld-stack-overflow.md` contain substantial answer content instead. | Keep complete answer material in the in-page reveal for the 12 wrapper pages, or clearly label and link the canonical answer as a separate lesson; do not present the short wrapper as the whole lesson. (Social Post Search and Stack Overflow have substantial in-page answer content.) |
| P1-INTERVIEW-07-F02 | All 14 listed pages | 4 | P1 | Each live record has `level_badge_count: 0` and `level_badges_shown: []`. `apps/portal/src/app/interview/[type]/[project]/page.tsx:31` passes only `problemTitle` to `InterviewStepper`; curated difficulty exists in `apps/portal/src/components/interview/interview-data.ts:994-1082` but is not passed/rendered there. | Display an assessed beginner/intermediate/advanced level on each page and ensure it agrees with the lesson depth; see proposals below. |
| P1-INTERVIEW-07-F03 | All 14 listed pages | 5 | P1 | The live evidence has no per-page order metadata; source `apps/portal/src/content/interviews.ts:74-91` sorts LLD problems alphabetically (`a.title.localeCompare(b.title)`), rather than by prerequisite or level. | Replace alphabetical order with a learner progression. Suggested order: Snake and Ladder → Parking Lot → Online Shopping Cart → Restaurant Management → Task Planner → Stack Overflow → Splitwise → Ride Sharing System → Price Tracking Service → Rideshare Matching Engine → Social Post Search → Rate Limiter → Payment Gateway Router → Payment System. |
| P1-INTERVIEW-07-F04 | All 14 listed pages | 6 | P1 | Every record has `breadcrumb: true` but `prev_next_links: []`, `has_previous: false`, and `has_next: false`. The page route renders only the stepper and answer reveal (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`). | Add explicit previous/next problem navigation following the learner progression above, including a clear section/list return link. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/lld/online-shopping-cart/` | - (not shown) | Intermediate | The canonical answer combines entity/API design with alternatives, complexity, concurrency and failure handling (`02-lld-projects/online-shopping-cart/STRONG-ANSWER.md:5-35`). |
| `/interview/lld/parking-lot/` | - (not shown) | Intermediate | The standard problem requires trade-offs and concurrent spot allocation (`02-lld-projects/parking-lot/STRONG-ANSWER.md:5-40`); beyond a one-idea beginner lesson. |
| `/interview/lld/payment-gateway-router/` | - (not shown) | Advanced | Idempotency, concurrent requests, gateway health, fallback and failure handling are central (`02-lld-projects/payment-gateway-router/STRONG-ANSWER.md:5-23`). |
| `/interview/lld/payment-system/` | - (not shown) | Advanced | Requires safe state transitions, idempotency and asynchronous, duplicated/out-of-order webhook reconciliation (`solutions/lld-payment-system.md:7-17`). |
| `/interview/lld/price-tracking-service/` | - (not shown) | Intermediate | The canonical answer combines a standard service design with data-structure, pattern, concurrency and failure choices (`02-lld-projects/price-tracking-service/STRONG-ANSWER.md:5-24`). |
| `/interview/lld/rate-limiter/` | - (not shown) | Advanced | It compares limiting algorithms and handles concurrency/complexity with a path to distributed enforcement (`02-lld-projects/rate-limiter/STRONG-ANSWER.md:5-26`). |
| `/interview/lld/restaurant-management/` | - (not shown) | Intermediate | The answer combines domain modeling, patterns, reservations and concurrency trade-offs (`02-lld-projects/restaurant-management/STRONG-ANSWER.md:5-27`). |
| `/interview/lld/ride-sharing-system/` | - (not shown) | Intermediate | The design covers lifecycle/state, pricing alternatives and concurrent driver assignment (`02-lld-projects/ride-sharing-system/STRONG-ANSWER.md:5-23`). |
| `/interview/lld/rideshare-matching-engine/` | - (not shown) | Advanced | Spatial-index alternatives, complexity, atomic matching and concurrency make this a deeper follow-up (`02-lld-projects/rideshare-matching-engine/STRONG-ANSWER.md:5-41`). |
| `/interview/lld/snake-and-ladder/` | - (not shown) | Intermediate | The answer works through validation, design alternatives, complexity and versioned feature trade-offs (`02-lld-projects/snake-and-ladder/STRONG-ANSWER.md:5-31`). |
| `/interview/lld/social-post-search/` | - (not shown) | Advanced | The solution addresses indexing/query planning, BM25, concurrency and large-scale near-real-time search (`solutions/lld-social-post-search.md:21-60, 109-120`). |
| `/interview/lld/splitwise/` | - (not shown) | Intermediate | Expense sharing combines entity/API modeling, debt simplification and consistency concerns (`02-lld-projects/splitwise/STRONG-ANSWER.md:5-51`). |
| `/interview/lld/stack-overflow/` | - (not shown) | Intermediate | The worked design covers Q&A entities, voting/reputation, consistency and trade-offs (`solutions/lld-stack-overflow.md:21-60`). |
| `/interview/lld/task-planner/` | - (not shown) | Intermediate | The answer combines lifecycle constraints, dependency-cycle handling, APIs and concurrency (`02-lld-projects/task-planner/STRONG-ANSWER.md:5-43`). |

## Not checked

- Round B and Round C have not run; this is Round A only.
- I relied on the supplied rendered Playwright/link-check evidence as the live observation; I did not independently open or click through the live pages. The evidence reports no broken/blocked links (`broken_or_blocked_links: []`) and no GitHub links (`github_link_samples: []`), but does not enumerate the two internal link targets per page. Therefore exact internal-link targets were not independently verified.
- No finding was recorded for checks 1, 3, or 7: the supplied records show one H1 per page, no raw Markdown, no unrendered Mermaid, no overflow or console errors, and empty `broken_or_blocked_links`; the generic LLD prompts/tips are professional. The recorded `headings_with_no_body: ["Requirements Clarification"]` appears to be a heading-detection false positive: `apps/portal/src/components/interview/interview-data.ts:31-39` supplies a prompt and tips for that step.
