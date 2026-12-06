# P2-INTERVIEW-06 Findings

- Task ID: P2-INTERVIEW-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-06.md`
- Live site reachable: yes. Fetched `/interview/lld/lru-cache/` on 2026-12-06; the page loads with the title tag "System Design Prep", corroborating F04. All other evidence is from `main` source (commit 56d977d0). Crawl counters such as `level_badge_count`, `prev_next_links` and `h1` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-06-F01 | CONFIRMED | `interviews.ts:74-91` sorts LLD entries with `a.title.localeCompare(b.title)` (alphabetical, confirmed in source); uncurated entries default to `advanced`. |
| P1-INTERVIEW-06-F02 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35` renders only `InterviewStepper` and `SolutionReveal`; no `PrevNext` component. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-06-F03 | CONFIRMED | The same route renders no difficulty badge component; the curated entries mark all 14 LLD items `advanced` (`interview-data.ts:896-991`, spot-checked job-scheduler and online-code-judge entries). Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-06-F04 | CONFIRMED | `apps/portal/src/app/layout.tsx:20-24` sets `title: SITE_TITLE` site-wide, and the session route has no `generateMetadata` (checked the route file), so every session page carries the title tag "System Design Prep". The fetched `/interview/lld/lru-cache/` page's title tag is "System Design Prep", corroborating live. |
| P1-INTERVIEW-06-F05 | CONFIRMED | Curated titles in `interview-data.ts:903-942` are literally "Key Value Store Lsm", "Linkedin Connection" and "Lru Cache" (miscased LSM / LinkedIn / LRU). Live H1 text not re-measured, but the titles come straight from these entries. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All 14 pages | P1-INTERVIEW-06-F01 | P1 | LLD catalog sorts alphabetically instead of by level or prerequisites. | `apps/portal/src/content/interviews.ts` (level-led ordering). |
| All 14 pages | P1-INTERVIEW-06-F02 | P1 | No previous/next problem navigation on session pages. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (add PrevNext). |
| All 14 pages | P1-INTERVIEW-06-F03 | P1 | No level badge on any LLD session page despite advanced hub metadata. | Same route (render the difficulty). |

## Level comparison

The pages show no level badge; hub metadata marks all 14 `advanced`. P1 proposes `advanced` for 9 pages: job-scheduler, key-value-store-lsm, live-comments, logging-framework, message-queue, multi-policy-cache, notification-service, online-auction and online-code-judge; and `intermediate` for 5 pages: library-management, linkedin-connection, lru-cache, meeting-room-scheduler and movie-ticket-booking. The cited coach-answer evidence exists in source. I agree with all 14 proposals.

## Not checked

- Live-site H1 text, badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
