# P2-REVEAL-11 Findings

- Task ID: P2-REVEAL-11
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-11.md`
- Live site reachable: yes. Fetched `/reveal/solution/lld/rate-limiter/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-11-F01 | CONFIRMED | All ten wrappers defer the canonical answer to GitHub (verified verbatim samples): `solutions/lld-multi-policy-cache.md:9-11` is a "coach wrapper" pointing at the canonical answer; `solutions/lld-online-shopping-cart.md:9-14` says the complete, definitive answer is maintained in the project; `solutions/lld-price-tracking-service.md:3-5` is a pointer to the Strong Answer; `solutions/lld-rate-limiter.md:9-11` defers to the definitive STRONG-ANSWER.md; `solutions/lld-restaurant-management.md:12-15` delegates to the canonical answer; `solutions/lld-payment-system.md:10-17` links only the Strong Answer and Code Walkthrough. Word counts: 862, 864, 67, 108, 132, 113, 24, 30, 58, 31 (P1 crawl: 786, 787, 76, 109, 133, 113, 35, 36, 33, 38 — small deltas, all in the stub range). |
| P1-REVEAL-11-F02 | CONFIRMED | `solutions/lld-online-code-judge.md:11-13` places `### 1. Requirements Gathering` immediately after the `## 🗣️ Interview Script` heading (verified) — a heading with no body. |
| P1-REVEAL-11-F03 | CONFIRMED | No level badge on the route (page.tsx:31-36, verified). Label conflicts verified: `apps/portal/src/components/interview/interview-data.ts:973-984` assigns Notification Service and Online Auction `difficulty: "advanced"`; `solutions/lld-online-auction.md:3-5` says `**Difficulty:** Intermediate`; `solutions/lld-parking-lot.md:3-5` says `**Difficulty:** Beginner`; `solutions/lld-price-tracking-service.md:1-5` has no level label (verified). |
| P1-REVEAL-11-F04 | CONFIRMED | `content/interviews.ts:74-91` sorts by `title.localeCompare` (verified); the sampled curated values include advanced entries (interview-data.ts:973-984, verified); `LEVEL-RUBRIC.md:18` says alphabetical order is never a reason (verified). |
| P1-REVEAL-11-F05 | CONFIRMED | `app/reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article (verified); no PrevNext component in the route (verified in prior P2-REVEAL tasks). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Ten wrapper pages (multi-policy-cache, online-auction, online-shopping-cart, parking-lot, payment-gateway-router, payment-system, price-tracking-service, rate-limiter, restaurant-management, ride-sharing-system) | P1-REVEAL-11-F01 | P1 | Wrappers defer the canonical answer to GitHub. | The ten `solutions/lld-*.md` files |
| notification-service, online-auction, parking-lot, price-tracking-service | P1-REVEAL-11-F03 | P1 | Source level labels conflict with the rubric proposal (or are missing); no badge shown. | `interview-data.ts` + the four `solutions/lld-*.md` files |
| All 12 pages | P1-REVEAL-11-F04 | P1 | LLD reveal order is alphabetical, against the rubric. | `content/interviews.ts` |
| All 12 pages | P1-REVEAL-11-F05 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes: Advanced for online-auction (up from its Intermediate source label), online-code-judge, payment-system, ride-sharing-system (down/up against "Hard"/Advanced source labels as stated); Intermediate for multi-policy-cache, notification-service (down from the curated advanced value), online-shopping-cart, parking-lot (up from Beginner), payment-gateway-router, price-tracking-service (unlabeled), rate-limiter, restaurant-management (from "Medium"). The cited wrapper and frontmatter evidence exists in source (verified above). The per-page canonical-answer depth citations (e.g. `02-lld-projects/online-auction/STRONG-ANSWER.md:20-33,124-127`) were not re-opened line by line; the proposals are rubric judgments I did not independently re-derive. I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Line-level re-read of each linked canonical STRONG-ANSWER for the level proposals.
- Mobile viewport overflow: not measured (cannot render mobile).
- Check 3 external link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
