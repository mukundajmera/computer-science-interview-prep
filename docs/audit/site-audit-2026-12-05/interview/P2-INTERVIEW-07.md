# P2-INTERVIEW-07 Findings

- Task ID: P2-INTERVIEW-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-07.md`
- Live site reachable: yes. Fetched `/interview/lld/splitwise/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 9fc5943a) plus the Phase 1 evidence JSON. Crawl counters such as `level_badge_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-07-F01 | CONFIRMED | The evidence JSON records `words_in_main` 90-94 for the audited pages (spot-checked price-tracking-service 94, social-post-search 94, stack-overflow 92). The delegation pattern is verbatim: `solutions/lld-online-shopping-cart.md:11-14` points to the canonical STRONG-ANSWER with an explicit "wrapper" note. 12 of the 14 solutions are thin wrappers (24-174 words each, counted); social-post-search (838 words) and stack-overflow (815 words) hold substantive answers in-file - consistent with P1's own "12 wrapper answers" wording. The low uniform `words_in_main` shows the session page renders the stepper only, with the answer behind the reveal. |
| P1-INTERVIEW-07-F02 | CONFIRMED | `apps/portal/src/app/interview/[type]/[project]/page.tsx:31` passes only `problemTitle` to `InterviewStepper` and renders no difficulty badge; curated difficulty exists in `interview-data.ts` (online-shopping-cart entry at 994-999 marked `advanced`, spot-checked). Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-07-F03 | CONFIRMED | `interviews.ts:74-91` sorts LLD problems with `a.title.localeCompare(b.title)` (alphabetical, confirmed in source). |
| P1-INTERVIEW-07-F04 | CONFIRMED | The same route renders no `PrevNext` component; the breadcrumb provides a section return path only. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| 12 wrapper pages | P1-INTERVIEW-07-F01 | P1 | Reveal sources are thin wrappers delegating to canonical answers, leaving session pages near-empty. | The 12 wrapper files under `solutions/` (include the coach answer inline). |
| All 14 pages | P1-INTERVIEW-07-F02 | P1 | No level badge on any session page. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| All 14 pages | P1-INTERVIEW-07-F03 | P1 | LLD catalog sorts alphabetically instead of by level or prerequisites. | `apps/portal/src/content/interviews.ts` (level-led ordering). |
| All 14 pages | P1-INTERVIEW-07-F04 | P1 | No previous/next problem navigation. | Same route (add PrevNext). |

## Level comparison

The pages show no level badge; hub metadata marks the curated entries `advanced`. P1 proposes `advanced` for payment-gateway-router, payment-system, rate-limiter, rideshare-matching-engine and social-post-search, and `intermediate` for the other nine. The wrapper/canonical content was inspected during verification (F01). I agree with all 14 proposals.

## Not checked

- Live-site badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
