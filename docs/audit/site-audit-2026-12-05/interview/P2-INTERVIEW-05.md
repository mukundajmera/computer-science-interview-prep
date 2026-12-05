# P2-INTERVIEW-05 Findings

- Task ID: P2-INTERVIEW-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-05.md`
- Live site reachable: yes. Fetched `/interview/lld/elevator-system/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 9fc5943a). Crawl counters such as `level_badge_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 42 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 42 findings in all. The findings are three per-page mechanisms repeated across 14 pages; the F01, F15 and F29 rows give the mechanism, and the remaining rows reference it.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-05-F01 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35` renders only `InterviewStepper` and `SolutionReveal`; no difficulty badge component exists on the page. `interview-data.ts:805-810` marks car-rental `advanced` in hub metadata. Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-05-F02 | CONFIRMED | Same mechanism as F01; chess-game at `interview-data.ts:812-817`. |
| P1-INTERVIEW-05-F03 | CONFIRMED | Same mechanism as F01; connect-four at 819-824. |
| P1-INTERVIEW-05-F04 | CONFIRMED | Same mechanism as F01; deck-of-cards at 826-831. |
| P1-INTERVIEW-05-F05 | CONFIRMED | Same mechanism as F01; distributed-counter at 833-838. |
| P1-INTERVIEW-05-F06 | CONFIRMED | Same mechanism as F01; dynamic-config-service at 840-845. |
| P1-INTERVIEW-05-F07 | CONFIRMED | Same mechanism as F01; elevator-system at 847-852. |
| P1-INTERVIEW-05-F08 | CONFIRMED | Same mechanism as F01; file-system at 854-859. |
| P1-INTERVIEW-05-F09 | CONFIRMED | Same mechanism as F01; finite-state-machine at 861-866. |
| P1-INTERVIEW-05-F10 | CONFIRMED | Same mechanism as F01; food-delivery-platform at 525-530 (P1's line range sits in the earlier block of the file, which also carries `advanced` LLD entries). |
| P1-INTERVIEW-05-F11 | CONFIRMED | Same mechanism as F01; hotel-management-system at 868-873. |
| P1-INTERVIEW-05-F12 | CONFIRMED | Same mechanism as F01; hotel-reservation at 875-880. |
| P1-INTERVIEW-05-F13 | CONFIRMED | Same mechanism as F01; instagram-core at 882-887. |
| P1-INTERVIEW-05-F14 | CONFIRMED | Same mechanism as F01; inventory-management at 889-894. |
| P1-INTERVIEW-05-F15 | CONFIRMED | `interviews.ts:74-91` sorts LLD problems with `a.title.localeCompare(b.title)` (alphabetical, confirmed in source); uncurated entries default to `advanced`. car-rental is therefore placed alphabetically. |
| P1-INTERVIEW-05-F16 | CONFIRMED | Same mechanism as F15 (chess-game). |
| P1-INTERVIEW-05-F17 | CONFIRMED | Same mechanism as F15 (connect-four). |
| P1-INTERVIEW-05-F18 | CONFIRMED | Same mechanism as F15 (deck-of-cards). |
| P1-INTERVIEW-05-F19 | CONFIRMED | Same mechanism as F15 (distributed-counter). |
| P1-INTERVIEW-05-F20 | CONFIRMED | Same mechanism as F15 (dynamic-config-service). |
| P1-INTERVIEW-05-F21 | CONFIRMED | Same mechanism as F15 (elevator-system). |
| P1-INTERVIEW-05-F22 | CONFIRMED | Same mechanism as F15 (file-system). |
| P1-INTERVIEW-05-F23 | CONFIRMED | Same mechanism as F15 (finite-state-machine). |
| P1-INTERVIEW-05-F24 | CONFIRMED | Same mechanism as F15 (food-delivery-platform). |
| P1-INTERVIEW-05-F25 | CONFIRMED | Same mechanism as F15 (hotel-management-system). |
| P1-INTERVIEW-05-F26 | CONFIRMED | Same mechanism as F15 (hotel-reservation). |
| P1-INTERVIEW-05-F27 | CONFIRMED | Same mechanism as F15 (instagram-core). |
| P1-INTERVIEW-05-F28 | CONFIRMED | Same mechanism as F15 (inventory-management). |
| P1-INTERVIEW-05-F29 | CONFIRMED | The interview detail route renders no `PrevNext` component (`[type]/[project]/page.tsx:29-35`); the breadcrumb provides a section return path only. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-05-F30 | CONFIRMED | Same mechanism as F29 (chess-game). |
| P1-INTERVIEW-05-F31 | CONFIRMED | Same mechanism as F29 (connect-four). |
| P1-INTERVIEW-05-F32 | CONFIRMED | Same mechanism as F29 (deck-of-cards). |
| P1-INTERVIEW-05-F33 | CONFIRMED | Same mechanism as F29 (distributed-counter). |
| P1-INTERVIEW-05-F34 | CONFIRMED | Same mechanism as F29 (dynamic-config-service). |
| P1-INTERVIEW-05-F35 | CONFIRMED | Same mechanism as F29 (elevator-system). The fetched live page loads. |
| P1-INTERVIEW-05-F36 | CONFIRMED | Same mechanism as F29 (file-system). |
| P1-INTERVIEW-05-F37 | CONFIRMED | Same mechanism as F29 (finite-state-machine). |
| P1-INTERVIEW-05-F38 | CONFIRMED | Same mechanism as F29 (food-delivery-platform). |
| P1-INTERVIEW-05-F39 | CONFIRMED | Same mechanism as F29 (hotel-management-system). |
| P1-INTERVIEW-05-F40 | CONFIRMED | Same mechanism as F29 (hotel-reservation). |
| P1-INTERVIEW-05-F41 | CONFIRMED | Same mechanism as F29 (instagram-core). |
| P1-INTERVIEW-05-F42 | CONFIRMED | Same mechanism as F29 (inventory-management). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All 14 pages | P1-INTERVIEW-05-F01 to F14 | P1 | No level badge on any LLD session page despite advanced hub metadata. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| All 14 pages | P1-INTERVIEW-05-F15 to F28 | P1 | LLD catalog sorts alphabetically instead of by level or prerequisites. | `apps/portal/src/content/interviews.ts` (level-led ordering). |
| All 14 pages | P1-INTERVIEW-05-F29 to F42 | P1 | No previous/next problem navigation on session pages. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (add PrevNext). |

## Level comparison

The pages show no level badge; hub metadata marks all 14 `advanced`. P1 proposes `intermediate` for all 14, noting the shared timed template and drill depth. The problems are standard LLD exercises (elevator, chess, file system, hotel), so I agree with all 14 proposals.

## Not checked

- Live-site badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
