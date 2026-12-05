# P2-REVEAL-12 Findings

- Task ID: P2-REVEAL-12
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-12.md`
- Live site reachable: yes. Fetched `/reveal/solution/lld/splitwise/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-12-F01 | CONFIRMED | Word counts: rideshare-matching-engine 174, snake-and-ladder 52, splitwise 52, task-planner 81, tic-tac-toe 86, vending-machine 100, web-crawler 23, webhook-dispatcher 65 (P1 crawl: 173, 57, 55, 83, 91, 106, 33, 72 — consistent stubs). Samples verified verbatim: `solutions/lld-web-crawler.md:1-6` is a short challenge plus one Strong Answer link; `solutions/lld-snake-and-ladder.md:9-13` directs readers to the canonical answer and source code. |
| P1-REVEAL-12-F02 | CONFIRMED | Word counts: social-post-search 838, stack-overflow 815, text-editor 839, unix-vfs 847 (P1 crawl: 762, 738, 762, 770 — same substantial-wrapper range). `solutions/lld-social-post-search.md:8-19` and `solutions/lld-unix-vfs.md:8-19` both read "This is a coach wrapper" and point to the canonical project answer plus Java/Python implementations (verified verbatim). |
| P1-REVEAL-12-F03 | CONFIRMED | No level badge on the route (page.tsx:31-36, verified). Label conflicts verified: `solutions/lld-tic-tac-toe.md:3-5` says `**Difficulty:** Beginner`; `solutions/lld-rideshare-matching-engine.md:3-5` says `**Difficulty:** Hard`; `apps/portal/src/components/interview/interview-data.ts:1043-1124` assigns `difficulty: "advanced"` to all 12 entries in that range (12 occurrences verified). |
| P1-REVEAL-12-F04 | CONFIRMED | `content/interviews.ts:74-91` sorts by `a.title.localeCompare(b.title)` (verified); `LEVEL-RUBRIC.md:18` says alphabetical order is never a reason (verified). |
| P1-REVEAL-12-F05 | CONFIRMED | `app/reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article (verified); no PrevNext component (verified in prior P2-REVEAL tasks). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Eight stub pages (rideshare-matching-engine, snake-and-ladder, splitwise, task-planner, tic-tac-toe, vending-machine, web-crawler, webhook-dispatcher) | P1-REVEAL-12-F01 | P1 | Wrapper/link pages; canonical answers only on GitHub. | The eight `solutions/lld-*.md` files |
| social-post-search, stack-overflow, text-editor, unix-vfs | P1-REVEAL-12-F02 | P1 | "Coach wrapper" pages defer the canonical answer to GitHub. | The four `solutions/lld-*.md` files |
| All 12 pages | P1-REVEAL-12-F03 | P1 | No level badge; source labels conflict with the all-advanced curated metadata. | `interview-data.ts` + the `solutions/lld-*.md` files |
| All 12 pages | P1-REVEAL-12-F05 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes: Beginner for snake-and-ladder, tic-tac-toe, vending-machine; Intermediate for splitwise, stack-overflow, task-planner, text-editor; Advanced for rideshare-matching-engine, social-post-search, unix-vfs, web-crawler, webhook-dispatcher. P1 also proposes an in-set progression (Snake and Ladder, Tic-Tac-Toe, Vending Machine; then Task Planner, Text Editor, Splitwise, Stack Overflow; then Rideshare Matching Engine, Web Crawler, Webhook Dispatcher, Social Post Search, Unix VFS). These proposals are rubric judgments whose per-page canonical depth I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat. The curated metadata currently marks all twelve advanced, which conflicts with the Beginner proposals and supports P1-F03.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Line-level re-read of each linked canonical STRONG-ANSWER for the level proposals.
- Mobile viewport overflow: not measured (cannot render mobile).
- Reviewer-follow-up from prior rounds: none.
