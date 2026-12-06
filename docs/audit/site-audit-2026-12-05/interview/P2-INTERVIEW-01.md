# P2-INTERVIEW-01 Findings

- Task ID: P2-INTERVIEW-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-01.md`
- Live site reachable: yes. Fetched `/interview/coding/dynamic-programming-pack/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 179ff3a7). Crawl counters such as `level_badge_count`, `prev_next_links` and `github_link_samples` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 6 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 6 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-01-F01 | CONFIRMED | `apps/portal/src/app/interview/page.tsx:42` describes practice as "system design and behavioral interviews", while `interview-setup.tsx:32-40` exposes four tabs: High-Level Design (including `genai-hld`), Low-Level Design, Coding Patterns and Behavioral. The description omits three of the four tracks. |
| P1-INTERVIEW-01-F02 | CONFIRMED | `interview-data.ts:475-478` starts the displayed catalog with advanced HLD entries (online-auction et al.); the beginner Parking Lot entry sits at lines 531-537. `interviews.ts:74-91` sorts LLD items alphabetically and defaults uncurated LLD problems to `advanced`. |
| P1-INTERVIEW-01-F03 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx` renders only `InterviewStepper` and `SolutionReveal`; no difficulty badge component exists on the page, so all 13 detail pages show no level badge. Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-01-F04 | CONFIRMED | The same route renders no `PrevNext` component, so all 13 detail pages have no previous/next links. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-01-F05 | CONFIRMED | `interviews.ts:27-32` maps `dynamic-programming` to `advanced` in `CODING_PACK_DIFFICULTY`; `solutions/coding-dynamic-programming.md:1-5` heads the coach answer with `Difficulty: Intermediate`. The two disagree, and the detail page shows no badge (F03), so the conflict surfaces only in the hub metadata vs the answer text. |
| P1-INTERVIEW-01-F06 | CONFIRMED | `solutions/behavioral-leadership-deep-dive.md:77-80` lists three `resources/interview-tips/*.md` paths as inline code (backticks), not links, under "Related Resources". |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/interview/` | P1-INTERVIEW-01-F02 | P1 | Hub catalog leads with advanced HLD entries; LLD items sort alphabetically with an advanced default. | `apps/portal/src/components/interview/interview-data.ts` and `apps/portal/src/content/interviews.ts` (level-led ordering). |
| 13 detail pages | P1-INTERVIEW-01-F03 | P1 | No level badge on any interview detail page. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| 13 detail pages | P1-INTERVIEW-01-F04 | P1 | No previous/next navigation on interview detail pages. | Same route (add PrevNext). |
| `/interview/coding/dynamic-programming-pack/` | P1-INTERVIEW-01-F05 | P1 | Hub metadata says advanced; the coach answer says intermediate. | `apps/portal/src/content/interviews.ts` or `solutions/coding-dynamic-programming.md` (reconcile one label). |

## Level comparison

P1 proposes no single hub level and `intermediate` for all 13 detail pages, including downgrading behavioral-leadership-deep-dive and behavioral-special-rounds from their advanced hub metadata. The coding packs teach standard patterns at drill depth (spot-checked the dynamic-programming coach answer, which labels itself intermediate), so I agree with all 14 proposals.

## Not checked

- Live-site badge counts, `prev_next_links` and `github_link_samples` were not re-measured beyond the single fetched page.
- Whether the Reveal Solution fetch works interactively: not exercised (P1 also dropped this as not established).
- Reviewer-follow-up from prior rounds: none.
