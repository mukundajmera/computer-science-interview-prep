# P2-LLD-02 Findings

- Task ID: P2-LLD-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-02.md`
- Live site reachable: yes. Fetched `/lld/connect-four/` on 2026-12-06; the page loads with the title "Connect Four". All other evidence is from `main` source (commit 9fc5943a). Crawl counters such as `h1_count`, `link_counts` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-02-F01 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>` (P1 cited lines 63-68, which cover it); `MarkdownRenderer.tsx:7-11` (within P1's cited 4-12) injects doc HTML via `dangerouslySetInnerHTML` without demoting headings. Each of the 8 projects' 7 rendered docs has exactly 1 `# ` heading (fence-aware counts per doc: circuit-breaker-engine, circuit-breaker, connect-four, deck-of-cards, distributed-counter, dynamic-config-feature-flag, dynamic-config-service, elevator-system all total 7 doc h1), giving 8 h1 per page. Crawl counts not re-measured. |
| P1-LLD-02-F02 | CONFIRMED | `02-lld-projects/circuit-breaker-engine/CODE-WALKTHROUGH.md` (among others) links implementation files such as `CircuitBreakerConfig.java` / `circuit_breaker_config.py` (grep confirms the references in the doc). The route renders the walkthrough on-page (`app/lld/[project]/page.tsx:51-68`), so the links point to GitHub for the code itself. Crawl `link_counts.github_repo: 23` not re-measured. |
| P1-LLD-02-F03 | CONFIRMED | Badge fact: `"circuit-breaker": "intermediate"` in the `registry.ts` DIFFICULTY map. Content fact: `02-lld-projects/circuit-breaker/PROBLEM.md:15-25` does require sliding-window metrics, thread-safe transitions, fast-fail and fallback (verified by reading the cited lines). Whether that meets the rubric's advanced bar is P1's judgment, not re-derived here. |
| P1-LLD-02-F04 | CONFIRMED | Badge fact: `"dynamic-config-service": "intermediate"` in the `registry.ts` DIFFICULTY map. Content fact: `02-lld-projects/dynamic-config-service/APPROACH.md:21-47` covers thread-safe updates and atomic immutable config snapshots (verified by reading the cited lines). The advanced-level assessment is P1's judgment. |
| P1-LLD-02-F05 | CONFIRMED | `registry.ts:216` iterates `listDirs("02-lld-projects")` (sorted directories) and `PrevNext.tsx:22-27` treats LLD as one flat list in registry order, so prev/next runs alphabetically: circuit-breaker-engine → connect-four → deck-of-cards. Badges intermediate/beginner/beginner as stated. Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-02-N01 | All eight pages | P1 | STRONG-ANSWER.md is not rendered for any of the eight projects. The route renders 7 docs and omits `strongAnswer` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), while every project has the file: circuit-breaker-engine (744 words), circuit-breaker (827), connect-four (836), deck-of-cards (1095), distributed-counter (775), dynamic-config-feature-flag (401), dynamic-config-service (1011), elevator-system (627). P1 reported this omission per page for the P2-LLD-01 set (F05/F08/F11/F14/F18/F21/F24) but not for this set. | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-LLD-02-F01 | P1 | 8 h1 per page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| All eight pages | P2-LLD-02-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/circuit-breaker-engine/` | P1-LLD-02-F02 | P1 | Implementation code reachable only via GitHub links. | `02-lld-projects/circuit-breaker-engine/CODE-WALKTHROUGH.md` / route |
| `/lld/circuit-breaker/` | P1-LLD-02-F03 | P1 | Badged intermediate; content requires advanced concurrency/resilience design (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| `/lld/dynamic-config-service/` | P1-LLD-02-F04 | P1 | Badged intermediate; content covers snapshots/rollback/concurrency at advanced depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| LLD sequence | P1-LLD-02-F05 | P1 | PrevNext follows alphabetical registry order, mixing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes two changes: `/lld/circuit-breaker/` intermediate to advanced (F03) and `/lld/dynamic-config-service/` intermediate to advanced (F04); the other six pages keep their current badges (circuit-breaker-engine, distributed-counter, dynamic-config-feature-flag and elevator-system intermediate; connect-four and deck-of-cards beginner). The cited content evidence exists in source (verified above). Both promotions rest on rubric judgments about design depth that I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `h1_count`, `link_counts` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
