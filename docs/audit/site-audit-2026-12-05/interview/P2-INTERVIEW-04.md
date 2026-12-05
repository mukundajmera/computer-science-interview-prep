# P2-INTERVIEW-04 Findings

- Task ID: P2-INTERVIEW-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-04.md`
- Live site reachable: yes. Fetched `/interview/lld/atm-system/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 7dd58263). Crawl counters such as `level_badge_count`, `prev_next_links` and `words_in_main` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 6 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 6 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-04-F01 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx:26-34` passes only `problemTitle` and a type-based template to `InterviewStepper` and renders no difficulty badge, although difficulty exists in `interviews.ts` / `interview-data.ts`. Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-04-F02 | CONFIRMED | The same route renders no `PrevNext` component; the stepper's Previous/Next controls navigate steps, not problems. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-04-F03 | CONFIRMED | `solutions/lld-ad-click-aggregator.md` is 24 words total (P1 said 25; counted 24 with `wc -w`): lines 1-5 say to see the STRONG-ANSWER doc for the complete coach answer, with nothing else. Crawl `words_in_main: 94` not re-measured. |
| P1-INTERVIEW-04-F04 | CONFIRMED | `solutions/lld-atm-system.md:9-14` directs readers to the full canonical STRONG-ANSWER; lines 18-22 then give only brief key takeaways. As stated. |
| P1-INTERVIEW-04-F05 | CONFIRMED | `solutions/lld-atm-system.md:18-22` (the takeaways block) includes "Concurrent opposite-direction transfers preserve total account money and never overdraw; locks use a collision-free stable total account-ID order", verbatim - bank-transfer concerns rather than ATM behavior. |
| P1-INTERVIEW-04-F06 | CONFIRMED | `interviews.ts:74-91` sorts LLD items with `a.title.localeCompare(b.title)` (alphabetical), so Ad Click Aggregator, Amazon Locker and ATM System lead the list regardless of level. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All 14 pages | P1-INTERVIEW-04-F01 | P1 | No level badge on any session page. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| All 14 pages | P1-INTERVIEW-04-F02 | P1 | No previous/next problem navigation. | Same route (add PrevNext). |
| `/interview/lld/ad-click-aggregator/` | P1-INTERVIEW-04-F03 | P1 | Reveal source is a 24-word pointer to another document. | `solutions/lld-ad-click-aggregator.md` (include the coach answer). |
| `/interview/lld/atm-system/` | P1-INTERVIEW-04-F04 | P1 | Reveal shows only takeaways plus a link to the canonical answer. | `solutions/lld-atm-system.md` (include the canonical answer). |
| `/interview/lld/atm-system/` | P1-INTERVIEW-04-F05 | P1 | Takeaways describe bank-transfer behavior, not ATM behavior. | `solutions/lld-atm-system.md` (replace the unrelated takeaways). |
| `/interview/lld/ad-click-aggregator/`, `/interview/lld/amazon-locker/`, `/interview/lld/atm-system/` | P1-INTERVIEW-04-F06 | P1 | LLD catalog sorts alphabetically instead of by level. | `apps/portal/src/content/interviews.ts` (level-led ordering). |

## Level comparison

The pages show no level badge. P1 proposes `advanced` for realtime-metrics-platform, ride-sharing, scaling-patterns, ticketing-platform, video-recommendations, video-streaming and lld/ad-click-aggregator, and `intermediate` for price-tracking-service, quick-commerce-delivery, social-post-search, url-shortener, web-crawler, lld/amazon-locker and lld/atm-system. The cited content evidence exists in source (verified above). I agree with all 14 proposals.

## Not checked

- Live-site badge counts, `prev_next_links` and `words_in_main` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
