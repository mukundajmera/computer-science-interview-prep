# P1-HLD-05 — HLD projects pages 5 of 7

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLD-05.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLD-05-F01 | All eight listed pages | 1 | P1 | Evidence `h1_count: 9` for each page (e.g. `/hld/news-feed/` lists nine entries in `h1`); `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` adds the page `<h1>`, while `MarkdownSectionList` renders source HTML at lines 30-41. Each source's leading `#` heading is therefore also an H1. | Keep the page title as the only H1; render Markdown document titles as H2 (or otherwise normalize heading levels) while preserving their section hierarchy. |
| P1-HLD-05-F02 | HLD project sequence (including all eight listed pages) | 5 | P1 | Evidence `prev_next_links` shows `News Feed → Notification Service → Online Auction → Pastebin → Payment System → Price Tracking Service → Proximity Service Yelp → Quick Commerce Delivery`. `apps/portal/src/components/content/PrevNext.tsx:22-26` says order follows registry-sorted directories; `apps/portal/src/content/registry.ts:263-264` iterates `listDirs("04-hld-projects")`. The resulting alphabetical sequence places beginner Pastebin after advanced Online Auction. | Replace alphabetical ordering with a curated prerequisite/level order; put Pastebin before more involved projects, then arrange intermediate and advanced systems by prerequisites. Apply the same order to the list and Previous/Next navigation. |
| P1-HLD-05-F03 | `/hld/pastebin/` | 4 | P1 | `04-hld-projects/pastebin/PROBLEM.md:14,24-26` combines high-read design, configurable expiration and active/passive TTL cleanup; `DESIGN.md` covers estimation, API, data model, architecture and deep dives. This exceeds the rubric's beginner signal of one idea, small examples, and no distributed-systems prerequisites. | Change the badge to **intermediate**; the lesson combines storage, identifiers, expiry/cleanup and design trade-offs. |
| P1-HLD-05-F04 | `/hld/news-feed/` | 4 | P1 | `04-hld-projects/news-feed/PROBLEM.md:23-27,44-45` assumes latency/consistency targets, 100K+ read-QPS scale, 400M posts/day and scaling triggers; `DESIGN.md` includes fan-out and storage/traffic estimates. These are advanced scale and architecture trade-offs per the rubric. | Change the badge to **advanced**, or reduce the scale/failure/alternative-design depth if intermediate is intended. |
| P1-HLD-05-F05 | `/hld/notification-service/` | 4 | P1 | `04-hld-projects/notification-service/PROBLEM.md:13,18,27,30,104` covers fan-out to millions, retries, latency/consistency targets and queuing; the page also renders API, data-model and detailed-architecture docs. | Change the badge to **advanced**; the page assumes production-scale asynchronous delivery and failure/retry trade-offs. |
| P1-HLD-05-F06 | `/hld/proximity-service-yelp/` | 4 | P1 | `04-hld-projects/proximity-service-yelp/PROBLEM.md:5,18,22-27,38` specifies 200M businesses, 20K search QPS, latency/consistency constraints and geospatial boundary handling; `APPROACH.md` compares SQL, Geohash, QuadTree and S2. | Change the badge to **advanced**; the quantified scale and comparison of multiple geospatial designs fit the advanced rubric. |
| P1-HLD-05-F07 | `/hld/quick-commerce-delivery/` | 4 | P1 | `04-hld-projects/quick-commerce-delivery/PROBLEM.md:5,22-25` requires location-based availability, strong inventory correctness, and separate latency/consistency targets; `DESIGN.md` is a multi-path design with capacity sizing. | Change the badge to **advanced**; inventory correctness and independent availability/order paths add production-scale consistency and failure complexity beyond an intermediate standard problem. |
| P1-HLD-05-F08 | `/hld/notification-service/`, `/hld/payment-system/` | 1 | P2 | Evidence `overflow_390px`: both records show `docScroll: false, wide: 1` (desktop reports no wide element). | Inspect the single mobile-width element on each page and constrain or wrap it so it does not extend beyond its content container; verify at narrow widths. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/news-feed/` | intermediate | advanced | Explicit 100K+ QPS/400M posts-per-day assumptions and fan-out/scaling trade-offs require distributed-systems depth. |
| `/hld/notification-service/` | intermediate | advanced | Million-recipient fan-out, retry/delivery guarantees and asynchronous queue failure handling are production-scale concerns. |
| `/hld/online-auction/` | advanced | advanced | Strongly consistent per-item bid ordering, hot-auction concurrency and failure handling fit senior-level follow-ups. |
| `/hld/pastebin/` | beginner | intermediate | The lesson combines storage, identifiers, expiry/cleanup and trade-offs rather than teaching one idea with a small example. |
| `/hld/payment-system/` | advanced | advanced | Zero-double-charge correctness, idempotency, reconciliation, retries and high throughput are advanced distributed-systems concerns. |
| `/hld/price-tracking-service/` | advanced | advanced | Multi-stage collection, price history/alerts, scale and failure/degraded-mode concerns merit advanced treatment. |
| `/hld/proximity-service-yelp/` | intermediate | advanced | 200M entities, 20K search QPS and comparison of multiple geospatial index designs meet the advanced scale/alternatives signals. |
| `/hld/quick-commerce-delivery/` | intermediate | advanced | Strong inventory correctness across location availability and order flows introduces advanced consistency and production design concerns. |

## Not checked

- I did not independently rerun the live browser crawl or link checker; I treated the supplied 2026-12-05 Playwright/link-check evidence as the live-page observation, as instructed.
- I did not verify assistive-technology behavior or browser/device combinations beyond the supplied 1280 px and 390 px observations.
- No page was unreachable in the supplied evidence. It reports HTTP 200 for all eight pages and an empty `broken_or_blocked_links` list for each; no 403/429 link was reported.
