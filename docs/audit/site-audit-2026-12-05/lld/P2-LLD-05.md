# P2-LLD-05 Findings

- Task ID: P2-LLD-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-05.md`
- Live site reachable: yes. Fetched `/lld/lru-cache/` on 2026-12-06; the page loads with the title "Lru Cache". All other evidence is from `main` source (commit 9efc18a1). Crawl counters such as `h1_count`, `prev_next_links` and `overflow_390px` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 18 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 19 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-05-F01 | CONFIRMED | `02-lld-projects/lru-cache/PROBLEM.md:10` starts with `# LRU Cache` (verified); each of the 7 rendered docs has exactly 1 `# ` heading (fence-aware count), and `ContentArticlePage.tsx:66` adds the title h1, giving 8. `MarkdownRenderer.tsx:7-11` does not demote headings. |
| P1-LLD-05-F02 | CONFIRMED | `02-lld-projects/market-alert-engine/PROBLEM.md:1` starts with `# Market Alert Engine - Problem Statement` (verified); 7 doc h1 + title h1, same renderer mechanism. |
| P1-LLD-05-F03 | CONFIRMED | `02-lld-projects/meeting-room-scheduler/PROBLEM.md:1` starts with `# Meeting Room Scheduler - Problem Statement` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F04 | CONFIRMED | `02-lld-projects/message-queue/PROBLEM.md:1` starts with `# In-Memory Message Queue - Problem Statement` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F05 | CONFIRMED | `02-lld-projects/movie-ticket-booking/PROBLEM.md:1` starts with `# Movie Ticket Booking System` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F06 | CONFIRMED | `02-lld-projects/multi-policy-cache/PROBLEM.md:1` starts with `# In-Memory Multi-Policy Cache - Problem Statement` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F07 | CONFIRMED | `02-lld-projects/notification-service/PROBLEM.md:1` starts with `# Problem Statement` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F08 | CONFIRMED | `02-lld-projects/online-auction/PROBLEM.md:2` starts with `# Online Auction LLD` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-05-F09 | CONFIRMED | Badge fact: `"lru-cache": "beginner"` (`registry.ts:36`). Content fact: `FOLLOW-UPS.md:65-110` carries senior-level material (Question 5 at lines 65-75 marked "**Level**: Senior", on concurrency over a single global lock, verified). Whether that lifts the page to advanced is P1's rubric judgment. |
| P1-LLD-05-F10 | CONFIRMED | Badge fact: `"notification-service": "intermediate"` (`registry.ts:53`). Content fact: `PROBLEM.md` requires idempotency keys (line 16: "Same event/recipient/channel idempotency key produces at most one recorded delivery intent"), channel rate limits (line 11) and reliability handling (line 5), verified. The advanced-level assessment is P1's judgment. |
| P1-LLD-05-F11 | CONFIRMED | Flat registry order (`registry.ts:216` sorted dirs + `PrevNext.tsx:22-27`) places lru-cache between logging-framework and market-alert-engine alphabetically. Crawl `prev_next_links` not re-measured. |
| P1-LLD-05-F12 | CONFIRMED | Same mechanism: market-alert-engine sits between lru-cache and meeting-room-scheduler. |
| P1-LLD-05-F13 | CONFIRMED | Same mechanism: meeting-room-scheduler (intermediate, `registry.ts` map) sits between advanced market-alert-engine and advanced message-queue. |
| P1-LLD-05-F14 | CONFIRMED | Same mechanism: message-queue (advanced) sits between intermediate meeting-room-scheduler and intermediate movie-ticket-booking. |
| P1-LLD-05-F15 | CONFIRMED | Same mechanism: movie-ticket-booking (intermediate) sits between advanced message-queue and advanced multi-policy-cache. |
| P1-LLD-05-F16 | CONFIRMED | Same mechanism: multi-policy-cache (advanced) sits between intermediate movie-ticket-booking and intermediate notification-service. |
| P1-LLD-05-F17 | CONFIRMED | Same mechanism: notification-service (intermediate) sits between advanced multi-policy-cache and advanced online-auction. |
| P1-LLD-05-F18 | CONFIRMED | Same mechanism: online-auction sits between notification-service and online-code-judge (directory `02-lld-projects/online-code-judge` exists, so it is the alphabetical next). |
| P1-LLD-05-F19 | CANNOT TELL | `overflow_390px.wide: 4` is a mobile-viewport rendering measurement I cannot reproduce with my tools (no live mobile rendering; the crawl's own evidence JSON is the only source). The docScroll detail cannot be verified either way. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-05-N01 | All eight pages | P1 | STRONG-ANSWER.md is not rendered for any of the eight projects. The route renders 7 docs and omits `strongAnswer` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), while every project has the file: lru-cache (626 words), market-alert-engine (554), meeting-room-scheduler (962), message-queue (867), movie-ticket-booking (516), multi-policy-cache (916), notification-service (596), online-auction (783). P1 reported this omission per page for the P2-LLD-01 set and as its own F01 for the P2-LLD-04 set, but not for this set. | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-LLD-05-F01..F08 | P1 | 8 h1 per page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| All eight pages | P2-LLD-05-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/lru-cache/` | P1-LLD-05-F09 | P1 | Badged beginner; follow-ups reach senior/staff concurrency and distributed-cache material (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| `/lld/notification-service/` | P1-LLD-05-F10 | P1 | Badged intermediate; requirements cover idempotency, provider failure and retry state at advanced depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| LLD sequence | P1-LLD-05-F11..F18 | P1 | PrevNext follows alphabetical registry order, crossing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes two changes: `/lld/lru-cache/` from beginner to advanced (F09) and `/lld/notification-service/` from intermediate to advanced (F10); the other six keep their current badges (market-alert-engine, message-queue, multi-policy-cache and online-auction advanced; meeting-room-scheduler and movie-ticket-booking intermediate). The cited content evidence exists in source (registry entries and the cited FOLLOW-UPS/PROBLEM lines verified above). Both promotions rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `h1_count`, `prev_next_links` and per-page badge evidence: not re-measured (mechanisms confirmed in source; one live page fetched).
- `overflow_390px.wide: 4` on `/lld/notification-service/` (F19): CANNOT TELL, needs a mobile viewport render.
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
