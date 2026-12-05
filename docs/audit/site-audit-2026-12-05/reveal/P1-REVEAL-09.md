# P1-REVEAL-09

- **Round A:** Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- **Round B:** Phase 2 Instinct AI (pending)
- **Date:** 2026-12-05
- **Live evidence:** `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-09.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-09-F01 | `/reveal/solution/lld/hotel-management-system/` | 1 | P1 | Evidence `headings_with_no_body: ["Verbal Pacing (45-minute guide)"]`; source `solutions/lld-hotel-management-system.md:3` opens that section before its content at line 5. | Remove the redundant heading or add its promised pacing overview/body. |
| P1-REVEAL-09-F02 | `/reveal/solution/lld/car-rental/` | 2 | P1 | Evidence `words_in_main: 37`, `github_link_samples: ["STRONG-ANSWER.md -> …/02-lld-projects/car-rental/STRONG-ANSWER.md"]`; `solutions/lld-car-rental.md:9-11` is a pointer, while the canonical answer is 656 words. | Render the canonical answer on this page (or clearly label this as a short link-out, not the solution); make the required answer readable here. |
| P1-REVEAL-09-F03 | `/reveal/solution/lld/chess-game/` | 2 | P1 | Evidence `words_in_main: 54`, `github_link_samples: ["Canonical Strong Answer -> …/02-lld-projects/chess-game/STRONG-ANSWER.md"]`; `solutions/lld-chess-game.md:9-13` redirects to the canonical answer, which is 906 words. | Include the answer and reference solution material here rather than requiring a GitHub visit for the core answer. |
| P1-REVEAL-09-F04 | `/reveal/solution/lld/deck-of-cards/` | 2 | P1 | Evidence `words_in_main: 231`, `github_link_samples: ["View Canonical Strong Answer -> …/02-lld-projects/deck-of-cards/STRONG-ANSWER.md"]`; `solutions/lld-deck-of-cards.md:9-23` summarizes and links away, while the canonical answer is 1,095 words. | Put the complete canonical walkthrough on-page; retain the external link only as an optional code/source reference. |
| P1-REVEAL-09-F05 | `/reveal/solution/lld/elevator-system/` | 2 | P1 | Evidence `words_in_main: 100`, `github_link_samples: ["Canonical Elevator System Answer -> …/02-lld-projects/elevator-system/STRONG-ANSWER.md"]`; `solutions/lld-elevator-system.md:9-17` points away, while the canonical answer is 627 words. | Include the full interview answer on-page instead of making the reader leave for its core material. |
| P1-REVEAL-09-F06 | `/reveal/solution/lld/file-system/` | 2 | P1 | Evidence `words_in_main: 151`, `github_link_samples: ["Canonical File System Answer -> …/02-lld-projects/file-system/STRONG-ANSWER.md"]`; `solutions/lld-file-system.md:9-22` describes the linked answer rather than reproducing it; canonical answer is 941 words. | Render the full answer here, leaving the canonical source link as supplementary. |
| P1-REVEAL-09-F07 | `/reveal/solution/lld/finite-state-machine/` | 2 | P1 | Evidence `words_in_main: 49`, `github_link_samples: ["Read the Canonical Strong Answer -> …/02-lld-projects/finite-state-machine/STRONG-ANSWER.md"]`; `solutions/lld-finite-state-machine.md:9-13` is only a redirect; canonical answer is 771 words. | Include the solution content on this page rather than sending readers to GitHub for nearly all of it. |
| P1-REVEAL-09-F08 | `/reveal/solution/lld/hotel-reservation/` | 2 | P1 | Evidence `words_in_main: 25`, `github_link_samples: ["Hotel Reservation System Strong Answer -> …/02-lld-projects/hotel-reservation/STRONG-ANSWER.md"]`; `solutions/lld-hotel-reservation.md:3` is a one-line link-out; canonical answer is 652 words. | Render the complete interview answer here; make the canonical file an optional reference. |
| P1-REVEAL-09-F09 | `/reveal/solution/lld/connect-four/` | 2 | P1 | Evidence `words_in_main: 772` and GitHub samples include `Java Implementation` and `Python Implementation`; `solutions/lld-connect-four.md:9-19` says the canonical breakdown is at the linked file and lists the Java/Python contracts, while its code remains linked out. | Keep the explanation on-page and add a concise code excerpt or clearly mark the separate implementations as optional references; avoid making code/examples necessary to understand the answer depend on GitHub. |
| P1-REVEAL-09-F10 | `/reveal/solution/lld/food-delivery-platform/` | 2 | P1 | Evidence `words_in_main: 213`, `github_link_samples: []`; `solutions/lld-food-delivery-platform.md:26-28` sends readers to a literal repository path for the “complete Java and Python source code,” not a clickable link. | Link the implementations or embed the necessary reference code on-page; do not leave the advertised continuation as plain text. |
| P1-REVEAL-09-F11 | `/reveal/solution/lld/hotel-management-system/` | 2 | P1 | Evidence `words_in_main: 418`, `github_link_samples: []`; the page gives a verbal outline (`solutions/lld-hotel-management-system.md:3-25`) but no on-page implementation, and no GitHub link is exposed in the evidence. | Add the reference implementation links (or the necessary code) and make clear what is deliberately out of scope for this solution. |
| P1-REVEAL-09-F12 | All 12 listed pages | 5 | P1 | `apps/portal/src/content/interviews.ts:74-91` sorts LLD reveal entries by `title.localeCompare`, i.e. alphabetically; `docs/backlog/site-audit/LEVEL-RUBRIC.md:22-23` says order by prerequisites, then level, then interview frequency and that alphabetical is not a reason. | Replace alphabetical reveal ordering with a documented prerequisite/level/interview-frequency order and group or label the progression. |
| P1-REVEAL-09-F13 | All 12 listed pages | 6 | P1 | Evidence for each page has `breadcrumb: true`, `prev_next_links: []`, `has_previous: false`, `has_next: false`. Reveal pages render only `MarkdownRenderer` in `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:27-29`; unlike `ContentArticlePage`, they do not render `PrevNext` (`apps/portal/src/components/content/ContentArticlePage.tsx:68-69`). The breadcrumb route list is built from the search index (`apps/portal/src/app/layout.tsx:41-42`), not reveal entries. | Add section return navigation and previous/next links for reveal entries; ensure the breadcrumb's section crumb is an actual link. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/solution/lld/car-rental/` | - | Intermediate | A standard LLD interview problem; the linked canonical answer is a 45-minute solution, not a deep distributed-systems treatment. |
| `/reveal/solution/lld/chess-game/` | - | Intermediate | The canonical answer is a standard object-modeling/rules interview problem; the live wrapper itself is only a pointer. |
| `/reveal/solution/lld/connect-four/` | - | Intermediate | Combines modeling, win checks, trade-offs, concurrency, and failure cases, but does not reach production-scale depth. |
| `/reveal/solution/lld/deck-of-cards/` | - | Intermediate | The referenced answer combines game state, API/design choices, and failure/concurrency handling beyond a one-concept beginner lesson. |
| `/reveal/solution/lld/distributed-counter/` | - | Advanced | The page assumes concurrency/CAS knowledge and discusses contention striping, resizing, snapshot consistency, and false sharing. |
| `/reveal/solution/lld/dynamic-config-service/` | - | Advanced | The page combines concurrent immutable config, deterministic rollouts, distributed propagation, consistency, and production trade-offs. |
| `/reveal/solution/lld/elevator-system/` | - | Intermediate | The canonical answer covers scheduling/state and concurrency for a standard interview design, without broad production-scale analysis. |
| `/reveal/solution/lld/file-system/` | - | Advanced | The canonical answer promises versioned implementations, correctness, concurrency, capacity boundaries, and rollback/failure discussion. |
| `/reveal/solution/lld/finite-state-machine/` | - | Beginner | A finite-state machine is a foundational single-topic design lesson; the page currently only points to its fuller example. |
| `/reveal/solution/lld/food-delivery-platform/` | - | Intermediate | Combines order state, dispatch strategy, pricing, and concurrency as a standard multi-concept LLD problem. |
| `/reveal/solution/lld/hotel-management-system/` | - | Advanced | The page assumes concurrency/transaction concepts and covers concurrent room allocation, folios, rollback, and partitioning trade-offs. |
| `/reveal/solution/lld/hotel-reservation/` | - | Intermediate | A standard booking/reservation LLD problem; the live page is only a pointer to the fuller answer. |

## Not checked

- Round B was not run; Phase 2 Instinct AI verification is pending. No Round B confirmations or new findings are claimed.
- The provided rendered crawl is treated as the live observation. The report did not independently reopen the pages in a browser or repeat the external link checker. The evidence records no broken/blocked links for these 12 pages (`broken_or_blocked_links: []` in each page record), but this report does not claim a separate link-check attempt.
- No 403/429 host responses were recorded for these pages; no blocked-link case is classified as dead.
