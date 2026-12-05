# P1-LLD-06 — LLD projects pages 6 of 8

- **Round A:** Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- **Round B:** Phase 2 Instinct AI (pending)
- **Date:** 2026-12-05
- **Live evidence:** `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-06-F01 | All eight listed pages | 1 | P2 | Evidence JSON `pages[].h1_count` is `8` for every listed page; each `h1` list contains the page title plus section titles. `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` emits the page `<h1>`, while `apps/portal/src/app/lld/[project]/page.tsx:51-57` renders Markdown sections whose headings are preserved. | Keep the project title as the sole H1; render each source document title as H2 (and maintain nested heading levels) to clarify page structure for assistive technology and document outline. |
| P1-LLD-06-F02 | `/lld/payment-gateway-router/`; `/lld/payment-system/` | 1 | P2 | Evidence JSON `pages[path="/lld/payment-gateway-router/"].overflow_390px.wide: 1` and `pages[path="/lld/payment-system/"].overflow_390px.wide: 8`; both have `docScroll: false`. | Inspect the individual wide child elements and wrap or give only the affected content a local horizontal-scroll treatment at mobile widths. |
| P1-LLD-06-F03 | `/lld/parking-lot/` | 4 | P1 | Evidence JSON `pages[path="/lld/parking-lot/"].level_badges_shown: ["beginner"]`. The lesson combines allocation, pricing strategy, multi-floor design, concurrency, and version progression (`02-lld-projects/parking-lot/DESIGN.md:3-20`; `02-lld-projects/parking-lot/APPROACH.md:47-71,75-99`). This exceeds the rubric's beginner signal of one idea with no concurrency knowledge. | Label **intermediate**: it is a standard interview design that combines several design concerns and assumes trade-off/concurrency reasoning. |
| P1-LLD-06-F04 | All eight listed pages (section ordering) | 5 | P1 | Evidence JSON `prev_next_links` shows `/lld/online-shopping-cart/` → Parking Lot, Parking Lot → Payment Gateway Router, and Restaurant Management follows Rate Limiter. The registry consumes `listDirs("02-lld-projects")` (`apps/portal/src/content/registry.ts:214-225`); `apps/portal/src/content/loader.ts:75-86` sorts those directory names alphabetically, not by learning prerequisites or level. | Replace alphabetical reading order with a documented prerequisite/level sequence; at minimum move beginner Parking Lot ahead of intermediate projects and keep intermediate Restaurant Management before advanced projects. Recheck the resulting previous/next links. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/online-code-judge/` | intermediate | intermediate | Applies async processing, concurrency, and adapter design to a standard LLD exercise; the page distinguishes its fake execution boundary from production isolation (`02-lld-projects/online-code-judge/PROBLEM.md:10-27`; `DESIGN.md:71-95`). Senior/staff extensions are optional. |
| `/lld/online-shopping-cart/` | intermediate | intermediate | Combines cart, pricing, coupons, inventory reservations, and concurrency trade-offs (`02-lld-projects/online-shopping-cart/DESIGN.md:304-420`). |
| `/lld/parking-lot/` | beginner | intermediate | Multiple collaborating entities, allocation/pricing strategies, and concurrent operations make it more than the rubric's one-idea beginner unit (`02-lld-projects/parking-lot/DESIGN.md:3-20,24-44`). |
| `/lld/payment-gateway-router/` | advanced | advanced | Assumes idempotency, circuit breakers, retries/fallback, and concurrent processing across failure cases (`02-lld-projects/payment-gateway-router/PROBLEM.md:3-14,24-39`). |
| `/lld/payment-system/` | advanced | advanced | Explicitly assumes bookkeeping, state-machine, and concurrency knowledge and covers ledger reconciliation/outbox guarantees (`02-lld-projects/payment-system/DESIGN.md:3-14,20-28`). |
| `/lld/price-tracking-service/` | advanced | advanced | Combines asynchronous collection, rate-limited notifications, exactly-once alerting, and failure handling (`02-lld-projects/price-tracking-service/DESIGN.md:49-72`; `CODE-WALKTHROUGH.md:45-67`). |
| `/lld/rate-limiter/` | advanced | advanced | Compares multiple algorithms and addresses concurrency, distributed state, policy hierarchy, and hot-key failure/performance concerns (`02-lld-projects/rate-limiter/DESIGN.md:253-296,386-433,464-475,521-566`). |
| `/lld/restaurant-management/` | intermediate | intermediate | A standard domain LLD exercise covering reservations, orders, billing, patterns, and concurrency trade-offs rather than senior-scale infrastructure (`02-lld-projects/restaurant-management/APPROACH.md:3-65`; `DESIGN.md:331-378`). |

## Not checked

- I did not independently open a browser in this run; per the task, the supplied rendered Playwright crawl is treated as the live-page observation. The crawl reports HTTP 200 for all eight URLs and no load or console errors.
- No page-level link failure was reported in the supplied evidence (`broken_or_blocked_links: []` for all eight records). External checks were one polite HEAD/GET attempt per link; any 403/429 would need browser verification rather than a dead-link claim. No such response is listed for these pages.
- Round B recheck and Round C spot check remain pending; this is Round A only.
