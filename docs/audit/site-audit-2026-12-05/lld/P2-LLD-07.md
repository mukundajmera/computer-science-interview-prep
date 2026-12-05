# P2-LLD-07 Findings

- Task ID: P2-LLD-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-07.md`
- Live site reachable: yes. Fetched `/lld/splitwise/` on 2026-12-06; the page loads with the title "Splitwise". All other evidence is from `main` source (commit 9fc5943a). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-07-F01 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>` (within P1's cited 65-67); `MarkdownRenderer.tsx:7-11` injects doc HTML without demoting headings. Each of the 8 projects' 7 rendered docs has exactly 1 `# ` heading (fence-aware counts: ride-sharing-system, rideshare-matching-engine, snake-and-ladder, social-post-search, splitwise, stack-overflow, task-planner and text-editor all total 7), giving 8 h1 per page. Crawl counts not re-measured. |
| P1-LLD-07-F02 | CONFIRMED | `registry.ts:216` iterates `listDirs("02-lld-projects")` in sorted directory order and `PrevNext.tsx:22-27` treats LLD as one flat list in registry order, so prev/next runs alphabetically through exactly the sequence P1 lists (ride-sharing-system → rideshare-matching-engine → snake-and-ladder → social-post-search → splitwise → stack-overflow → task-planner → text-editor), crossing levels. Crawl `prev_next_links` not re-measured. |
| P1-LLD-07-F03 | CONFIRMED | Badge fact: `rideshare-matching-engine` has no entry in the `registry.ts` DIFFICULTY map (grep finds none), so it defaults to intermediate via `getDifficulty` (`registry.ts:134-136`). Content fact: `02-lld-projects/rideshare-matching-engine/PROBLEM.md:4,9-18,26-29,43-46` covers concurrent atomic driver allocation, nearest-neighbor ranking, rollback on partial assignment, surge pricing and v3 geohashing with fine-grained locks (verified by reading the cited lines). Whether that lifts the page to advanced is P1's rubric judgment. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-07-N01 | All eight pages | P1 | STRONG-ANSWER.md is not rendered for any of the eight projects. The route renders 7 docs and omits `strongAnswer` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), while every project has the file: ride-sharing-system (884 words), rideshare-matching-engine (746), snake-and-ladder (753), social-post-search (794), splitwise (973), stack-overflow (738), task-planner (1492), text-editor (708). P1 reported this omission per page for the P2-LLD-01 set and as its own F01 for the P2-LLD-04 set, but not for this set. | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-LLD-07-F01 | P1 | 8 h1 per page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| All eight pages | P2-LLD-07-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| Eight-page sequence | P1-LLD-07-F02 | P1 | PrevNext follows alphabetical registry order, crossing levels. | `PrevNext.tsx` / registry ordering |
| `/lld/rideshare-matching-engine/` | P1-LLD-07-F03 | P1 | Badged intermediate (map default); content covers concurrency, spatial indexing and surge pricing at advanced depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |

## Level comparison

P1 proposes one change: `/lld/rideshare-matching-engine/` from intermediate to advanced (F03); the other seven keep their current badges (ride-sharing-system, social-post-search, splitwise and stack-overflow advanced; snake-and-ladder beginner; task-planner and text-editor intermediate). The cited content evidence exists in source (registry default and the cited PROBLEM.md lines verified above). The promotion rests on a rubric judgment I did not independently re-derive; I have no evidence contradicting it, so I agree with the proposals.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge evidence: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
