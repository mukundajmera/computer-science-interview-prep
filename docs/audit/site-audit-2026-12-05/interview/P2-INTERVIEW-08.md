# P2-INTERVIEW-08 Findings

- Task ID: P2-INTERVIEW-08
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-08.md`
- Live site reachable: yes. Fetched `/interview/lld/vending-machine/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 4ab0ff40). Crawl counters such as `words_in_main`, `level_badge_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-08-F01 | CONFIRMED | The route renders only `InterviewStepper` plus `SolutionReveal` (`[type]/[project]/page.tsx:29-35`), and the stepper uses generic LLD prompts, so the uniform `words_in_main` of 92-94 reflects the template alone. Each problem carries further material under `02-lld-projects/<slug>/` (spot-checked text-editor, which has the full 8-doc set; youtube-top-k has at least APPROACH.md). Solution files range from 23 words (web-crawler) to 839 (text-editor), all behind the reveal. Crawl `words_in_main` and `link_counts` not re-measured. |
| P1-INTERVIEW-08-F02 | CONFIRMED | The route passes only the template and title (`[type]/[project]/page.tsx:29-35`); no difficulty badge component exists on the page, while `interview-data.ts:1085-1132` carries per-problem difficulty (text-editor entry at 1085-1090 marked `advanced`, spot-checked). Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-08-F03 | CONFIRMED | `interviews.ts:74-91` sorts LLD problems with `a.title.localeCompare(b.title)` (alphabetical, confirmed in source); the set spans beginner through advanced topics. |
| P1-INTERVIEW-08-F04 | CONFIRMED | The same route renders no `PrevNext` component; the breadcrumb provides a section return path only. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All seven pages | P1-INTERVIEW-08-F01 | P1 | Session pages carry only generic template text; problem-specific material stays behind the reveal or on GitHub. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` / the relevant `solutions/` files. |
| All seven pages | P1-INTERVIEW-08-F02 | P1 | No level badge on any session page. | Same route (render the difficulty). |
| All seven pages | P1-INTERVIEW-08-F04 | P1 | No previous/next problem navigation. | Same route (add PrevNext). |

## Level comparison

The pages show no level badge. P1 proposes `beginner` for tic-tac-toe and vending-machine, `intermediate` for text-editor, and `advanced` for unix-vfs, web-crawler, webhook-dispatcher and youtube-top-k. The cited content evidence exists in source (verified above). I agree with all seven proposals.

## Not checked

- Live-site `words_in_main`, badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
