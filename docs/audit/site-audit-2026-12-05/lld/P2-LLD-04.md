# P2-LLD-04 Findings

- Task ID: P2-LLD-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-04.md`
- Live site reachable: yes. Fetched `/lld/job-scheduler/` on 2026-12-06; the page loads with the title "Job Scheduler". All other evidence is from `main` source (commit c673e5fe). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-04-F01 | CONFIRMED | The route renders 7 docs and omits `strongAnswer` (`app/lld/[project]/page.tsx:51-68`), while the registry captures it (`registry.ts:235`, `strongAnswer: checkDoc(base, "STRONG-ANSWER.md")`, within P1's cited 227-235). All eight projects have the file; my `wc -w` counts: instagram-core 879, inventory-management 1585, job-scheduler 486, key-value-store-lsm 767, library-management 527, linkedin-connection 1065, live-comments 1378, logging-framework 534. Note: P1 cites 1,591 words for Inventory Management; `wc -w` gives 1,585 (counter difference only, the substance holds). |
| P1-LLD-04-F02 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>`; `MarkdownRenderer.tsx:7-11` injects doc HTML without demoting headings. Each of the 8 projects' 7 rendered docs has exactly 1 `# ` heading (fence-aware counts all total 7), giving 8 h1 per page. Crawl counts not re-measured. P1 files this as P2 severity. |
| P1-LLD-04-F03 | CONFIRMED | `registry.ts:216` iterates `listDirs("02-lld-projects")` in sorted directory order and `PrevNext.tsx:22-27` treats LLD as one flat list in registry order, so prev/next runs alphabetically across this set, crossing levels (advanced instagram-core between intermediate in-memory-event-bus and intermediate inventory-management, etc.). The rubric's ordering rule is quoted by P1 from `docs/backlog/site-audit/LEVEL-RUBRIC.md`. Crawl `prev_next_links` not re-measured. |

## New findings

None. The STRONG-ANSWER omission for this set is P1's own F01.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-LLD-04-F01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| LLD sequence | P1-LLD-04-F03 | P1 | PrevNext follows alphabetical registry order, crossing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes no level changes for this set: instagram-core, job-scheduler, key-value-store-lsm, linkedin-connection and live-comments stay advanced; inventory-management, library-management and logging-framework stay intermediate. The registry facts behind the current badges exist in source (DIFFICULTY map). I agree with the proposals (no changes).

## Not checked

- Live-site `h1_count` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
