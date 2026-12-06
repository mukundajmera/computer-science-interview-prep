# P2-REVEAL-08 Findings

- Task ID: P2-REVEAL-08
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-08.md`
- Live site reachable: yes. Fetched `/reveal/solution/hld/url-shortener/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 1e9e7e5c). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 17 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 17 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-08-F01 | CONFIRMED | `solutions/hld-social-post-search.md` is 151 words (P1's crawl: 148) of clarify/capacity/API/architecture instructions with no actual answer content, consistent with the cited 8-36 range. |
| P1-REVEAL-08-F02 | CONFIRMED | `solutions/hld-web-crawler.md` is 101 words (P1's crawl: 93) of generic bullets with no crawler-specific frontier/politeness/dedup design, consistent with the cited 7-26 range. |
| P1-REVEAL-08-F03 | CONFIRMED | `solutions/lld-ad-click-aggregator.md` is 24 words (P1's crawl: 35) and line 5 points to the STRONG-ANSWER.md on GitHub (verified: the text "To view the complete coach answer, see the Strong Answer" links to `../02-lld-projects/ad-click-aggregator/STRONG-ANSWER.md`). |
| P1-REVEAL-08-F04 | CONFIRMED | `solutions/lld-amazon-locker.md` is 850 words (P1's crawl: 773) and line 11 links the canonical STRONG-ANSWER.md on GitHub (verified). |
| P1-REVEAL-08-F05 | CONFIRMED | `solutions/lld-atm-system.md` is 153 words (P1's crawl: 154) and line 14 links the ATM System STRONG-ANSWER.md on GitHub (verified). |
| P1-REVEAL-08-F06 | CONFIRMED | `reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article + MarkdownRenderer (verified; P1 cited 33-37, same return block), no PrevNext. Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-08-F07 | CONFIRMED | Same route evidence as F06 (ride-sharing). |
| P1-REVEAL-08-F08 | CONFIRMED | Same route evidence (scaling-patterns). |
| P1-REVEAL-08-F09 | CONFIRMED | Same route evidence (social-post-search). |
| P1-REVEAL-08-F10 | CONFIRMED | Same route evidence (ticketing-platform). |
| P1-REVEAL-08-F11 | CONFIRMED | Same route evidence (url-shortener). |
| P1-REVEAL-08-F12 | CONFIRMED | Same route evidence (video-recommendations). |
| P1-REVEAL-08-F13 | CONFIRMED | Same route evidence (video-streaming). |
| P1-REVEAL-08-F14 | CONFIRMED | Same route evidence (web-crawler). |
| P1-REVEAL-08-F15 | CONFIRMED | Same route evidence (lld/ad-click-aggregator). |
| P1-REVEAL-08-F16 | CONFIRMED | Same route evidence (lld/amazon-locker). |
| P1-REVEAL-08-F17 | CONFIRMED | Same route evidence (lld/atm-system). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/reveal/solution/hld/social-post-search/` | P1-REVEAL-08-F01 | P1 | 151-word instruction stub; no answer content. | `solutions/hld-social-post-search.md` |
| `/reveal/solution/hld/web-crawler/` | P1-REVEAL-08-F02 | P1 | 101-word generic stub; no crawler-specific design. | `solutions/hld-web-crawler.md` |
| `/reveal/solution/lld/ad-click-aggregator/` | P1-REVEAL-08-F03 | P1 | 24-word pointer page; answer only on GitHub. | `solutions/lld-ad-click-aggregator.md` |
| `/reveal/solution/lld/amazon-locker/` | P1-REVEAL-08-F04 | P1 | Canonical answer linked out to GitHub. | `solutions/lld-amazon-locker.md` |
| `/reveal/solution/lld/atm-system/` | P1-REVEAL-08-F05 | P1 | 153-word stub; strong answer only on GitHub. | `solutions/lld-atm-system.md` |
| Twelve pages | P1-REVEAL-08-F06..F17 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/reveal/solution/hld/realtime-metrics-platform/`, `/reveal/solution/hld/ride-sharing/`, `/reveal/solution/hld/scaling-patterns/`, `/reveal/solution/hld/ticketing-platform/`, `/reveal/solution/hld/url-shortener/`, `/reveal/solution/hld/video-recommendations/` and `/reveal/solution/hld/video-streaming/` as Advanced, and the other five (social-post-search, web-crawler and the three lld pages) as Intermediate. The cited content evidence exists in source (verified above). The proposals rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
