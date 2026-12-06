# P2-REVEAL-10 Findings

- Task ID: P2-REVEAL-10
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-10.md`
- Live site reachable: yes. Fetched `/reveal/solution/lld/instagram-core/` on 2026-12-06; the page loads with the browser title "System Design Prep" (matching P1's title_tag finding). All other evidence is from `main` source (commit a776a8d9). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 7 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 7 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-10-F01 | CONFIRMED | `solutions/lld-instagram-core.md:9-10` has `## Phase 1 — Requirements Clarification` at line 9 followed by a blank line and `### Functional` at line 11 (verified) — a heading with no body. |
| P1-REVEAL-10-F02 | CONFIRMED | The live page `/reveal/solution/lld/instagram-core/` loads on 2026-12-06 with title "System Design Prep". Route renders only the article: `app/reveal/solution/[type]/[slug]/page.tsx:31-36` (verified in prior P2-REVEAL tasks). |
| P1-REVEAL-10-F03 | CONFIRMED | Word counts of the eight stubs: inventory-management 150, job-scheduler 32, library-management 85, linkedin-connection 69, live-comments 43, lru-cache 149, message-queue 87, movie-ticket-booking 24 (P1's crawl: 33-154, consistent). Samples verified verbatim: `solutions/lld-job-scheduler.md:5-8` is a prompt plus one link; `solutions/lld-live-comments.md:3-7` defers explanation and failures to GitHub; `solutions/lld-movie-ticket-booking.md:7` is only a link. |
| P1-REVEAL-10-F04 | CONFIRMED | `solutions/lld-instagram-core.md` is 321 words (P1 crawl 281) and lines 63-70 close with "*For the complete canonical explanation and code trace, see the [Instagram Core Strong Answer]...*" (verified). `solutions/lld-logging-framework.md:9-19` and `solutions/lld-meeting-room-scheduler.md:9-19` are "coach wrapper" blurbs pointing to the canonical STRONG-ANSWER (verified); both link Java/Python implementations at lines 103-106 (verified). |
| P1-REVEAL-10-F05 | CONFIRMED | `solutions/lld-library-management.md:3-5` says `> **Difficulty:** Medium` (verified verbatim), not a rubric label; the reveal route renders no difficulty badge (page.tsx:31-36, verified). |
| P1-REVEAL-10-F06 | CONFIRMED | `content/interviews.ts:74-91` sorts LLD entries alphabetically via `title.localeCompare` (verified); `LEVEL-RUBRIC.md:18` states "Alphabetical order is never a reason." (verified). |
| P1-REVEAL-10-F07 | CONFIRMED | `app/reveal/solution/[type]/[slug]/page.tsx:31-36` returns only the article (verified); `components/layout/Breadcrumb.tsx:35-44` links only route crumbs (verified in prior tasks); `content/route-manifest.ts` registers individual reveal pages, no `/reveal/solution/lld/` index (verified in P2-REVEAL-01). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/reveal/solution/lld/instagram-core/` | P1-REVEAL-10-F01 | P1 | Heading with no body ("Phase 1 — Requirements Clarification"). | `solutions/lld-instagram-core.md` |
| Eight stub pages (inventory-management, job-scheduler, library-management, linkedin-connection, live-comments, lru-cache, message-queue, movie-ticket-booking) | P1-REVEAL-10-F03 | P1 | Pointer/stub pages; canonical answers only on GitHub. | The eight `solutions/lld-*.md` files |
| instagram-core, logging-framework, meeting-room-scheduler | P1-REVEAL-10-F04 | P1 | Core answer material deferred to GitHub. | The three `solutions/lld-*.md` files |
| job-scheduler, key-value-store-lsm, live-comments, library-management | P1-REVEAL-10-F05 | P1 | No rubric level label (library-management says "Medium"). | The four `solutions/lld-*.md` files + route |
| All 12 pages | P1-REVEAL-10-F06 | P1 | LLD reveal order is alphabetical, against the rubric. | `content/interviews.ts` |
| All 12 pages | P1-REVEAL-10-F07 | P1 | No previous/next navigation and no LLD answer index link. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes: Advanced for key-value-store-lsm, logging-framework, meeting-room-scheduler, message-queue; Intermediate for instagram-core, inventory-management, job-scheduler, library-management (relabeling its "Medium"), linkedin-connection, live-comments, lru-cache, movie-ticket-booking. The cited content evidence exists in source (verified above). The Advanced calls are rubric judgments I did not independently re-derive; per P1's own "Not checked" note, the message-queue proposal should be confirmed against its linked canonical answer. I have no evidence contradicting the proposals, so I agree with them with that caveat.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Linked canonical STRONG-ANSWER depth for the message-queue Advanced proposal: not independently reviewed (flagged by P1 itself).
- Mobile viewport overflow: not measured (cannot render mobile).
- Reviewer-follow-up from prior rounds: none.
