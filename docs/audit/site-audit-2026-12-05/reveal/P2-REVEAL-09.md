# P2-REVEAL-09 Findings

- Task ID: P2-REVEAL-09
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-09.md`
- Live site reachable: yes. Fetched `/reveal/solution/lld/chess-game/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 9ef1c583). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 13 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 13 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-09-F01 | CONFIRMED | `solutions/lld-hotel-management-system.md:3` is `## Verbal Pacing (45-minute guide)` followed directly by `### 1. Requirements & Scope (0 - 5 mins)` at line 5 (verified) — a heading with no body. |
| P1-REVEAL-09-F02 | CONFIRMED | `solutions/lld-car-rental.md` is 31 words (P1's crawl: 37) pointing to the car-rental STRONG-ANSWER.md (656 words, verified in P2-LLD-01). |
| P1-REVEAL-09-F03 | CONFIRMED | `solutions/lld-chess-game.md` is 50 words (P1's crawl: 54) redirecting to the chess-game STRONG-ANSWER.md (904 words, verified in P2-LLD-01). |
| P1-REVEAL-09-F04 | CONFIRMED | `solutions/lld-deck-of-cards.md` is 234 words (P1's crawl: 231) summarizing and linking to the deck-of-cards STRONG-ANSWER.md (1095 words, verified earlier). |
| P1-REVEAL-09-F05 | CONFIRMED | `solutions/lld-elevator-system.md` is 97 words (P1's crawl: 100) pointing to the elevator-system STRONG-ANSWER.md (627 words, verified earlier). |
| P1-REVEAL-09-F06 | CONFIRMED | `solutions/lld-file-system.md` is 144 words (P1's crawl: 151) describing rather than containing the answer (file-system STRONG-ANSWER.md is 929 words, verified earlier). |
| P1-REVEAL-09-F07 | CONFIRMED | `solutions/lld-finite-state-machine.md` is 42 words (P1's crawl: 49), a pointer to the finite-state-machine STRONG-ANSWER.md (771 words, verified earlier). |
| P1-REVEAL-09-F08 | CONFIRMED | `solutions/lld-hotel-reservation.md` is 16 words (P1's crawl: 25), a one-line pointer to the hotel-reservation STRONG-ANSWER.md (648 words, verified earlier). |
| P1-REVEAL-09-F09 | CONFIRMED | `solutions/lld-connect-four.md` is 849 words (P1's crawl: 772) and its 9-19 range directs readers to the canonical breakdown plus Java/Python implementation files (STRONG-ANSWER.md is 836 words, verified earlier). |
| P1-REVEAL-09-F10 | CONFIRMED | `solutions/lld-food-delivery-platform.md:26-28` reads "## See Full Implementation / Please see `02-lld-projects/food-delivery-platform/` for the complete Java and Python source code." (verified verbatim) — a literal repo path, no clickable GitHub link (matching P1's empty `github_link_samples`). |
| P1-REVEAL-09-F11 | CONFIRMED | `solutions/lld-hotel-management-system.md` is 418 words (matches P1's crawl exactly) of verbal outline (3-25 verified) with no on-page implementation and no GitHub link. |
| P1-REVEAL-09-F12 | CONFIRMED | `interviews.ts:74-91` sorts LLD entries with `title.localeCompare` (alphabetical, verified); `LEVEL-RUBRIC.md:18` says "Order by prerequisites first, then by level, then by interview frequency. Alphabetical order is never a reason." (verified; P1 cited lines 22-23, the rule is at line 18 in current source). |
| P1-REVEAL-09-F13 | CONFIRMED | `reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article + MarkdownRenderer (verified; P1 cited 27-29, same block), no PrevNext. Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/reveal/solution/lld/hotel-management-system/` | P1-REVEAL-09-F01 | P1 | Heading with no body ("Verbal Pacing"). | `solutions/lld-hotel-management-system.md` |
| Nine LLD solution pages | P1-REVEAL-09-F02..F10 | P1 | Pointer/stub pages; canonical answers only on GitHub (or at a literal repo path). | The nine `solutions/lld-*.md` files |
| `/reveal/solution/lld/hotel-management-system/` | P1-REVEAL-09-F11 | P1 | Verbal outline only; no implementation on-page or linked. | `solutions/lld-hotel-management-system.md` |
| All twelve pages | P1-REVEAL-09-F12 | P1 | LLD reveal order is alphabetical, against the rubric. | `interviews.ts` |
| All twelve pages | P1-REVEAL-09-F13 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/reveal/solution/lld/distributed-counter/`, `/reveal/solution/lld/dynamic-config-service/`, `/reveal/solution/lld/file-system/` and `/reveal/solution/lld/hotel-management-system/` as Advanced, `/reveal/solution/lld/finite-state-machine/` as Beginner, and the other seven as Intermediate. The cited content evidence exists in source (verified above). The proposals rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
