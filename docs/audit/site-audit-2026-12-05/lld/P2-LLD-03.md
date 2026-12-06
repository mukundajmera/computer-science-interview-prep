# P2-LLD-03 Findings

- Task ID: P2-LLD-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-03.md`
- Live site reachable: yes. Fetched `/lld/file-system/` on 2026-12-06; the page loads with the title "File System". All other evidence is from `main` source (commit a2506fc3). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 2 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 2 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-03-F01 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>` (within P1's cited 63-67); `MarkdownRenderer.tsx:7-11` injects doc HTML without demoting headings. Each of the 8 projects' 7 rendered docs has exactly 1 `# ` heading (fence-aware counts: event-bus-pubsub-broker, file-system, finite-state-machine, food-delivery-platform, food-delivery-system, hotel-management-system, hotel-reservation and in-memory-event-bus all total 7 doc h1), giving 8 h1 per page. Crawl counts not re-measured. |
| P1-LLD-03-F02 | CONFIRMED | `registry.ts:216` iterates `listDirs("02-lld-projects")` in sorted directory order and `PrevNext.tsx:22-27` treats LLD as one flat list in registry order, so prev/next runs alphabetically across this set (event-bus-pubsub-broker → file-system → finite-state-machine → food-delivery-platform → ... → in-memory-event-bus), mixing advanced and intermediate entries. Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-03-N01 | All eight pages | P1 | STRONG-ANSWER.md is not rendered for any of the eight projects. The route renders 7 docs and omits `strongAnswer` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), while every project has the file: event-bus-pubsub-broker (409 words), file-system (929), finite-state-machine (771), food-delivery-platform (639), food-delivery-system (1096), hotel-management-system (901), hotel-reservation (648), in-memory-event-bus (1054). P1 reported this omission per page for the P2-LLD-01 set but not for this set. | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-LLD-03-F01 | P1 | 8 h1 per page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| All eight pages | P2-LLD-03-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| Eight-page sequence | P1-LLD-03-F02 | P1 | PrevNext follows alphabetical registry order, mixing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes two changes: `/lld/event-bus-pubsub-broker/` from intermediate to advanced, and `/lld/finite-state-machine/` from advanced to intermediate; the other six pages keep their current badges (file-system advanced; food-delivery-platform, food-delivery-system, hotel-management-system, hotel-reservation and in-memory-event-bus intermediate). P1 filed no level findings for this set, and its level table gives no per-page evidence citations; the registry facts behind the current badges exist in source (DIFFICULTY map). I have no evidence contradicting the proposals, so I agree with them while noting the level table's basis was not re-derived.

## Not checked

- Live-site `h1_count` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
