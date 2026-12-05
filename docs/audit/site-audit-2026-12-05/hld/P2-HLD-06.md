# P2-HLD-06 Findings

- Task ID: P2-HLD-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-06.md`
- Live site reachable: yes. Fetched `/hld/ride-sharing/` on 2026-12-06; the page loads with the title "Ride Sharing". All other evidence is from `main` source (commit 33493654). Crawl counters such as `h1_count`, `prev_next_links`, `level_badges_shown` and the 390px overflow measurement were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 15 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 16 findings in all. The CANNOT TELL row is the 390px overflow count (F09), which needs a rendered mobile-width DOM; see that row.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-06-F01 | CONFIRMED | `realtime-gaming-leaderboard` has exactly 8 Markdown files, each with one fence-aware `# ` heading; the 8 mapped docs render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `app/hld/[project]/page.tsx:51-69`, `registry.ts:263-279`) = 9 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLD-06-F02 | CONFIRMED | `realtime-metrics-platform`: same mechanism (8 files, 8 mapped headings + wrapper) = 9 `<h1>`s. |
| P1-HLD-06-F03 | CONFIRMED | `ride-sharing`: same mechanism = 9 `<h1>`s. The fetched live page loads with the title "Ride Sharing". |
| P1-HLD-06-F04 | CONFIRMED | `search-autocomplete`: same mechanism = 9 `<h1>`s. |
| P1-HLD-06-F05 | CONFIRMED | `social-graph-engine-tao`: same mechanism = 9 `<h1>`s. |
| P1-HLD-06-F06 | CONFIRMED | `social-post-search`: same mechanism = 9 `<h1>`s. |
| P1-HLD-06-F07 | CONFIRMED | `stock-exchange-matching-engine`: same mechanism = 9 `<h1>`s. |
| P1-HLD-06-F08 | CONFIRMED | `ticketing-platform`: same mechanism = 9 `<h1>`s. |
| P1-HLD-06-F09 | CANNOT TELL | The 390px overflow count (`wide: 1` for realtime-metrics-platform) is a crawl measurement at a mobile viewport. The rendering and article markup are as described, but which element overflows at 390px cannot be established from source. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared. |
| P1-HLD-06-F10 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically and `registry.ts:263-279` uses that order; `PrevNext.tsx:22-27` inherits it. Sorted positions 44-46 are exactly social-graph-engine-tao, social-post-search, stock-exchange-matching-engine, so Social Post Search sits between the two regardless of level. Badge text not re-measured. |
| P1-HLD-06-F11 | CONFIRMED | `realtime-gaming-leaderboard/APPROACH.md:35` heads the "Extreme Scale (500M Users)" section; line 59 states the score-range sharding decision against hash sharding. Advanced-scale material under an intermediate badge. |
| P1-HLD-06-F12 | CONFIRMED | `realtime-metrics-platform/APPROACH.md:17` sizes 1M/3M points per second with fan-out across 64 shards; line 48 is the "Beginner vs Staff" comparison. As stated. |
| P1-HLD-06-F13 | CONFIRMED | `ride-sharing/APPROACH.md:33` re-states strong consistency for assignment and eventual consistency for location freshness; line 68 carries the 250K QPS ingest constraint. As stated. |
| P1-HLD-06-F14 | CONFIRMED | `social-graph-engine-tao/APPROACH.md:47` describes the TAO two-tier caching layer over MySQL; line 77 covers graph-operation cache optimization. As stated. |
| P1-HLD-06-F15 | CONFIRMED | `stock-exchange-matching-engine/APPROACH.md:5` opens with extreme latency optimization and deterministic state machines; line 12 covers deterministic active-passive replication; lines 47-48 cover the HA determinism argument and idempotency. As stated. |
| P1-HLD-06-F16 | CONFIRMED | `ticketing-platform/DESIGN.md:216` covers the booking orchestrator's conditional write; line 245 covers the Redis lock with durable conditional database state; line 278 covers Redis-cluster failure losing transient holds. (Line 296 is an unchecked box inside an intentional "Common Pitfalls (Self-Check)" learner checklist, not a defect.) As stated. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld/realtime-gaming-leaderboard/` | P1-HLD-06-F11 | P1 | Level badge mismatch: advanced-scale material under an intermediate badge. | Badge source in `apps/portal/src/content/registry.ts` (or the page's level entry). |
| `/hld/realtime-metrics-platform/` | P1-HLD-06-F12 | P1 | Level badge mismatch. | Same. |
| `/hld/ride-sharing/` | P1-HLD-06-F13 | P1 | Level badge mismatch. | Same. |
| `/hld/social-graph-engine-tao/` | P1-HLD-06-F14 | P1 | Level badge mismatch. | Same. |
| `/hld/stock-exchange-matching-engine/` | P1-HLD-06-F15 | P1 | Level badge mismatch. | Same. |
| `/hld/ticketing-platform/` | P1-HLD-06-F16 | P1 | Level badge mismatch. | Same. |

## Level comparison

Seven pages are listed `intermediate`, one (social-post-search) `advanced`. P1 proposes retaining `advanced` for social-post-search, retaining `intermediate` for search-autocomplete, and promoting realtime-gaming-leaderboard, realtime-metrics-platform, ride-sharing, social-graph-engine-tao, stock-exchange-matching-engine and ticketing-platform to `advanced`. The cited content evidence exists in each project's source (verified above). I agree with all eight proposals.

## Not checked

- The 390px overflow count (F09) was not re-measured (mobile-width DOM).
- Live-site badge rendering and crawl counters beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
