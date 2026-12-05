# P2-HLD-05 Findings

- Task ID: P2-HLD-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-05.md`
- Live site reachable: yes. Fetched `/hld/pastebin/` on 2026-12-06; the page loads with the title "Pastebin". All other evidence is from `main` source (commit 59438acd). Crawl counters such as `h1_count`, `prev_next_links` and the 390px overflow measurements were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 7 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 8 findings in all. The CANNOT TELL row is the 390px overflow count (F08), which needs a rendered mobile-width DOM; see that row.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-05-F01 | CONFIRMED | Each of the eight projects has exactly 8 Markdown files, each with one fence-aware `# ` heading; the 8 mapped docs render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `app/hld/[project]/page.tsx:51-69`, `registry.ts:263-279`) = 9 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLD-05-F02 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:263-279` uses that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 32-39 are exactly news-feed, notification-service, online-auction, pastebin, payment-system, price-tracking-service, proximity-service-yelp, quick-commerce-delivery. Live neighbor text not re-measured. |
| P1-HLD-05-F03 | CONFIRMED | `pastebin/PROBLEM.md:14` requires high read volume and configurable expiration; lines 24-26 add IP-based token-bucket rate limiting and active/passive TTL cleanup. `DESIGN.md` covers estimation, API, data model and architecture. Beyond the rubric's beginner signal, as stated. |
| P1-HLD-05-F04 | CONFIRMED | `news-feed/PROBLEM.md:23-27` states feed read latency < 200 ms P99, 100K+ read QPS class, 99.9% availability and eventual consistency; lines 44-45 describe read/write scaling triggers at ~100K QPS and 400M posts/day. `DESIGN.md` includes fan-out and storage/traffic estimates. Advanced-scale material, as stated. |
| P1-HLD-05-F05 | CONFIRMED | `notification-service/PROBLEM.md:13` (bulk fan-out to millions), line 18 (automatic retries), line 27 (latency < 1 s critical / < 30 s normal), line 30 (eventual consistency for delivery status); line 104 covers queuing for bulk sends. As stated. |
| P1-HLD-05-F06 | CONFIRMED | `proximity-service-yelp/PROBLEM.md:5` states 200M businesses, 20,000 search QPS, 200 writes/s and P99 < 100 ms (repeated at lines 18 and 21-23); line 25 states 99.99% uptime; line 38 describes the Geohash adjacent-cell boundary case. `APPROACH.md` compares Geohash, QuadTree and S2. As stated. |
| P1-HLD-05-F07 | CONFIRMED | `quick-commerce-delivery/PROBLEM.md:5` requires location-based availability with strong inventory correctness; lines 22-25 state availability query latency < 100 ms P99, order placement < 800 ms P99, and strong consistency for inventory decrement. As stated. |
| P1-HLD-05-F08 | CANNOT TELL | The 390px overflow counts (`wide: 1` on `/hld/notification-service/` and `/hld/payment-system/`) are crawl measurements at a mobile viewport. Which single element overflows at 390px cannot be established from source, and I did not check the article markup of these two pages for a likely cause. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-HLD-05-F01 | P1 | Nine `<h1>`s per page: wrapper title plus 8 bundled-document titles. | Demote document titles in `04-hld-projects/<project>/*.md`, or demote rendered titles in `apps/portal/src/components/ContentArticlePage.tsx` / the HLD route. |
| HLD project sequence | P1-HLD-05-F02 | P1 | Alphabetical sequencing instead of a prerequisite-led path across all eight audited pages. | `apps/portal/src/content/registry.ts` / `apps/portal/src/content/loader.ts` (curated HLD order). |
| `/hld/pastebin/` | P1-HLD-05-F03 | P1 | Level badge mismatch: shows beginner; P1 target is intermediate. | Badge source in `apps/portal/src/content/registry.ts` (or the page's level entry). |
| `/hld/news-feed/` | P1-HLD-05-F04 | P1 | Level badge mismatch: shows intermediate; P1 target is advanced. | Same. |
| `/hld/notification-service/` | P1-HLD-05-F05 | P1 | Level badge mismatch: shows intermediate; P1 target is advanced. | Same. |
| `/hld/proximity-service-yelp/` | P1-HLD-05-F06 | P1 | Level badge mismatch: shows intermediate; P1 target is advanced. | Same. |
| `/hld/quick-commerce-delivery/` | P1-HLD-05-F07 | P1 | Level badge mismatch: shows intermediate; P1 target is advanced. | Same. |

## Level comparison

P1 proposes retaining `advanced` for three pages, moving pastebin from beginner to intermediate, and moving four pages from intermediate to advanced. The cited content evidence exists in each project's source (verified above; pastebin `PROBLEM.md:14,24-26` supports intermediate). The per-page calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

| Page | Level now | Phase 1 proposal |
|---|---|---|
| `/hld/news-feed/` | intermediate | advanced |
| `/hld/notification-service/` | intermediate | advanced |
| `/hld/online-auction/` | advanced | advanced (keep) |
| `/hld/pastebin/` | beginner | intermediate |
| `/hld/payment-system/` | advanced | advanced (keep) |
| `/hld/price-tracking-service/` | advanced | advanced (keep) |
| `/hld/proximity-service-yelp/` | intermediate | advanced |
| `/hld/quick-commerce-delivery/` | intermediate | advanced |

## Not checked

- The 390px overflow counts (F08) were not re-measured (mobile-width DOM).
- Live-site badge rendering and crawl counters beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
