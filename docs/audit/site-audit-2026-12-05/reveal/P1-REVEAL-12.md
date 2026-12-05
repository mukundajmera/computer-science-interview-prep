# P1-REVEAL-12

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-12.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-12-F01 | `/reveal/solution/lld/rideshare-matching-engine/`, `/snake-and-ladder/`, `/splitwise/`, `/task-planner/`, `/tic-tac-toe/`, `/vending-machine/`, `/web-crawler/`, `/webhook-dispatcher/` | 2 | P1 | Evidence JSON `words_in_main`: 173, 57, 55, 83, 91, 106, 33, and 72 respectively; each `github_link_samples` sends readers to that project's `STRONG-ANSWER.md`, but these pages mostly present a wrapper/link rather than the full answer. For example, `solutions/lld-web-crawler.md:1-6` is a short challenge and a link to the strong answer; `solutions/lld-snake-and-ladder.md:9-13` directs readers to the canonical answer and source code. | Put the complete coach answer on the reveal page (or make the boundary explicit and provide an in-site route to the full answer); avoid requiring a GitHub visit to read the answer. Include required implementation material or clearly identify what remains external. |
| P1-REVEAL-12-F02 | `/reveal/solution/lld/social-post-search/`, `/stack-overflow/`, `/text-editor/`, `/unix-vfs/` | 2 | P1 | Evidence JSON reports `words_in_main` 762, 738, 762, and 770 and `github_link_samples` three times per page, including a canonical answer plus Java and Python implementation links. The local source explicitly calls itself a “coach wrapper” and points to the authoritative project answer (e.g. `solutions/lld-social-post-search.md:8-19`; `solutions/lld-unix-vfs.md:8-19`). | Keep the lesson and canonical explanation available in the portal; link to the local project/implementation pages where possible, and clarify which core material the reader must leave the page to access. |
| P1-REVEAL-12-F03 | All 12 listed pages | 4 | P1 | Evidence JSON `level_badges_shown: []` and `level_badge_count: 0` on every page. The page markdowns show mixed `Difficulty` values (e.g. `solutions/lld-tic-tac-toe.md:3-5` says Beginner; `solutions/lld-rideshare-matching-engine.md:3-5` says Hard), while `apps/portal/src/components/interview/interview-data.ts:1043-1124` assigns `advanced` to every listed LLD reveal. | Show a rubric-aligned Beginner/Intermediate/Advanced level on each page and reconcile it with the content and interview metadata. See level proposals below. |
| P1-REVEAL-12-F04 | All 12 listed pages | 5 | P2 | Evidence JSON `path` records the audited set; `apps/portal/src/content/interviews.ts:74-91` sorts LLD interview problems by title (`a.title.localeCompare(b.title)`). That is alphabetical, not a learning sequence by prerequisites and level as required by `docs/backlog/site-audit/LEVEL-RUBRIC.md` (“Ordering inside a section”). | Order these reveal entries by prerequisites and level rather than title. Among this audited set, a reasonable progression is Snake and Ladder, Tic-Tac-Toe, Vending Machine; then Task Planner, Text Editor, Splitwise, Stack Overflow; then Rideshare Matching Engine, Web Crawler, Webhook Dispatcher, Social Post Search, Unix VFS. Place them relative to the wider LLD curriculum according to its prerequisite path. |
| P1-REVEAL-12-F05 | All 12 listed pages | 6 | P1 | Evidence JSON `prev_next_links: []`, `has_previous: false`, and `has_next: false` on every page. `breadcrumb: true` does confirm a route back to a parent, but there is no in-sequence previous/next navigation. | Add previous/next links for the reveal sequence while retaining the breadcrumb back to the section. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/solution/lld/rideshare-matching-engine/` | - | Advanced | Matching, spatial indexing, concurrency, and failure rollback require several interacting design concepts. |
| `/reveal/solution/lld/snake-and-ladder/` | - | Beginner | A small board-game model is a useful first exercise in entities, turns, and simple rules. |
| `/reveal/solution/lld/social-post-search/` | - | Advanced | Search indexing, ranking, distributed scale, concurrency, and freshness/failure trade-offs span multiple concepts. |
| `/reveal/solution/lld/splitwise/` | - | Intermediate | Expense splitting and balance settlement combine domain modeling with transaction and calculation rules, but need not imply distributed-system depth. |
| `/reveal/solution/lld/stack-overflow/` | - | Intermediate | Posts, votes, reputation, and consistency are a standard multi-entity LLD exercise with meaningful trade-offs. |
| `/reveal/solution/lld/task-planner/` | - | Intermediate | Scheduling and task dependencies require combining domain rules and ordering/validation logic. |
| `/reveal/solution/lld/text-editor/` | - | Intermediate | Editing, undo/redo, and choosing a text representation involve standard data-structure and pattern trade-offs. |
| `/reveal/solution/lld/tic-tac-toe/` | - | Beginner | A compact turn-based game can be solved with basic programming and simple state/rule modeling. |
| `/reveal/solution/lld/unix-vfs/` | - | Advanced | Filesystem paths, inodes, links, permissions, and concurrent open-file behavior assume several underlying concepts. |
| `/reveal/solution/lld/vending-machine/` | - | Beginner | A single-machine state-transition model is a foundational exercise in encapsulation and state handling. |
| `/reveal/solution/lld/web-crawler/` | - | Advanced | A serious crawler design involves frontier scheduling, deduplication, concurrency, and fetch failures. |
| `/reveal/solution/lld/webhook-dispatcher/` | - | Advanced | Reliable delivery requires retries, idempotency, ordering, and failure handling beyond a basic LLD warm-up. |

## Not checked

- Round B independent verification and Round C sample review remain pending; no confirmation status is claimed for another round.
- The supplied rendered crawl and polite link-check record were used as the live-page observation; I did not independently repeat the browser crawl. The evidence reports all 12 pages returned HTTP 200, one H1, no raw Markdown or unrendered Mermaid, no empty headings, no desktop/mobile overflow, no console errors, and no broken or blocked links. No external links were present in these page records.
- No Check 1 or Check 3 failures were found in the supplied evidence. Check 7 was reviewed against the supplied lesson text; no concrete tone failure was established.
