# P2-INTERVIEW-03 Findings

- Task ID: P2-INTERVIEW-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-03.md`
- Live site reachable: yes. Fetched `/interview/hld/distributed-cache/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 88a69635). Crawl counters such as `level_badge_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-03-F01 | CONFIRMED | `solutions/hld-ad-click-aggregator.md`, `hld-job-scheduler.md`, `hld-metrics-monitoring.md` and `hld-payment-system.md` are each exactly 26 lines and generic: lines 7-26 advise clarifying FR/NFR, "one envelope" capacity, etc., with no system-specific content (spot-checked ad-click-aggregator verbatim). |
| P1-INTERVIEW-03-F02 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35` renders only `InterviewStepper` and `SolutionReveal`; no difficulty badge component exists on the page, while `interview-data.ts` marks these HLD problems `advanced` in hub metadata. Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-03-F03 | CONFIRMED | `apps/portal/src/app/interview/page.tsx:28-36` maps `listInterviewProblems()` in registration order; `interviews.ts:49-68` builds coding problems from a sort key and the HLD items come from the curated array order in `interview-data.ts`, which is not a documented prerequisite/level order. |
| P1-INTERVIEW-03-F04 | CONFIRMED | The same route renders no `PrevNext` component; all 14 pages have no previous/next problem navigation. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/interview/hld/ad-click-aggregator/`, `/interview/hld/job-scheduler/`, `/interview/hld/metrics-monitoring/`, `/interview/hld/payment-system/` | P1-INTERVIEW-03-F01 | P1 | Coach answers are generic 26-line templates with no system-specific content. | The four files under `solutions/` (write system-specific coach answers). |
| All 14 pages | P1-INTERVIEW-03-F02 | P1 | No level badge on any HLD session page despite advanced hub metadata. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| All 14 pages | P1-INTERVIEW-03-F03 | P1 | Catalog order is registration order, not a prerequisite/level path. | `apps/portal/src/components/interview/interview-data.ts` (curated order). |
| All 14 pages | P1-INTERVIEW-03-F04 | P1 | No previous/next problem navigation on session pages. | Same route (add PrevNext). |

## Level comparison

The pages show no level badge; hub metadata marks all 14 `advanced`. P1 proposes `advanced` for all 14. The problems are production-scale HLD designs (payments, auctions, collaborative editing, schedulers), so I agree with all 14 proposals.

## Not checked

- Live-site badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
