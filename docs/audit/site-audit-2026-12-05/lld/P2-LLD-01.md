# P2-LLD-01 Findings

- Task ID: P2-LLD-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-01.md`
- Live site reachable: yes. Fetched `/lld/ad-click-aggregator/` on 2026-12-06; the page loads with the title "Ad Click Aggregator". All other evidence is from `main` source (commit a67965e4). Crawl counters such as `words_in_main`, `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 26 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 26 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-01-F01 | CONFIRMED | `apps/portal/src/app/lld/page.tsx` exports no `metadata`/`generateMetadata` (grep finds none), so the index falls back to the layout title `SITE_TITLE` ("System Design Prep", `app/layout.tsx:20-24`). The live project page fetched carries its own title, consistent with per-page metadata existing only under `[project]`. |
| P1-LLD-01-F02 | CONFIRMED | `app/lld/page.tsx:17-25` renders only the PageHeader (title + `${lldProjects.length} ... Java & Python` description) and level-grouped ContentLists. Crawl `words_in_main: 230` not re-measured, but the thin-index mechanism is confirmed in source. |
| P1-LLD-01-F03 | CONFIRMED | `app/lld/page.tsx:9-13` groups by difficulty with `.filter` only (no intra-level sort); `registry.ts:216-224` pushes projects in directory order, so within levels the order is directory/alphabetical. |
| P1-LLD-01-F04 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>`; `MarkdownRenderer.tsx:7-11` injects Markdown HTML via `dangerouslySetInnerHTML` without demoting headings; each of the 7 rendered docs for ad-click-aggregator has exactly 1 `# ` heading (fence-aware count), giving 8 h1. Crawl count not re-measured. |
| P1-LLD-01-F05 | CONFIRMED | `app/lld/[project]/page.tsx:51-68` renders 7 docs (problem, design, approach, walkthrough, rubric, pitfalls, followUps) and omits `strongAnswer`; `02-lld-projects/ad-click-aggregator/STRONG-ANSWER.md` exists (564 words). |
| P1-LLD-01-F06 | CONFIRMED | PrevNext uses flat registry order for LLD (`PrevNext.tsx:22-27` comment: "every other section is a single flat list... sorted directories"; rendered via `ContentArticlePage.tsx:94`). ad-click-aggregator is alphabetically first, so `has_previous: false` despite being advanced. Crawl `prev_next_links` not re-measured. |
| P1-LLD-01-F07 | CONFIRMED | Same mechanism as F04; each of amazon-locker's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F08 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/amazon-locker/STRONG-ANSWER.md` exists (573 words). The diagram-source GitHub link is consistent with the docs linking to repo files. |
| P1-LLD-01-F09 | CONFIRMED | Flat registry order drives neighbors (`PrevNext.tsx:22-27`): amazon-locker sits between ad-click-aggregator (advanced) and api-gateway (intermediate) alphabetically. |
| P1-LLD-01-F10 | CONFIRMED | Same mechanism as F04; each of api-gateway-middleware's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F11 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/api-gateway-middleware/STRONG-ANSWER.md` exists (942 words). |
| P1-LLD-01-F12 | CONFIRMED | Flat registry order places api-gateway-middleware between api-gateway and atm-system (`PrevNext.tsx:22-27`). Whether middleware should precede gateway is a sequencing judgment; the flat-order fact is confirmed. |
| P1-LLD-01-F13 | CONFIRMED | Same mechanism as F04; each of api-gateway's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F14 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/api-gateway/STRONG-ANSWER.md` exists (755 words). |
| P1-LLD-01-F15 | CONFIRMED | `api-gateway` appears nowhere in the `DIFFICULTY` map (grep over `registry.ts` finds no entry), so `getDifficulty` returns the default `"intermediate"` (`registry.ts:134-136`). Note: P1 cited `getDifficulty` at line 98; it is at lines 134-136 in current source. The rubric-depth assessment is P1's judgment, not re-litigated here. |
| P1-LLD-01-F16 | CONFIRMED | Flat registry order: api-gateway sits between amazon-locker and api-gateway-middleware (`PrevNext.tsx:22-27`). |
| P1-LLD-01-F17 | CONFIRMED | Same mechanism as F04; each of atm-system's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F18 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/atm-system/STRONG-ANSWER.md` exists (1020 words). |
| P1-LLD-01-F19 | CONFIRMED | Flat registry order: atm-system sits between api-gateway-middleware and car-rental (`PrevNext.tsx:22-27`). |
| P1-LLD-01-F20 | CONFIRMED | Same mechanism as F04; each of car-rental's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F21 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/car-rental/STRONG-ANSWER.md` exists (656 words). |
| P1-LLD-01-F22 | CONFIRMED | Flat registry order: car-rental sits between atm-system and chess-game (`PrevNext.tsx:22-27`). |
| P1-LLD-01-F23 | CONFIRMED | Same mechanism as F04; each of chess-game's 7 rendered docs has exactly 1 `# ` heading (fence-aware count), plus the title h1. |
| P1-LLD-01-F24 | CONFIRMED | Route omits `strongAnswer` (`[project]/page.tsx:51-68`); `02-lld-projects/chess-game/STRONG-ANSWER.md` exists (904 words). |
| P1-LLD-01-F25 | CONFIRMED | `registry.ts:64-66` classifies `"chess-game": "advanced"` (verified in source). Whether its local board/piece design meets the rubric's advanced bar is P1's judgment; the registry fact is confirmed. |
| P1-LLD-01-F26 | CONFIRMED | Flat registry order: chess-game sits between car-rental and circuit-breaker (`PrevNext.tsx:22-27`). |

## New findings

None. The 8th document per project (STRONG-ANSWER.md) is already covered by F05/F08/F11/F14/F18/F21/F24; FOLLOW-UPS.md is rendered. Java/Python source directories are intentionally repo-only.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/lld/` | P1-LLD-01-F02 | P1 | Index is a thin catalog: project count, one-line description, grouped cards. | `apps/portal/src/app/lld/page.tsx` |
| `/lld/` | P1-LLD-01-F03 | P1 | Within levels, projects follow directory order, not learning order. | `apps/portal/src/app/lld/page.tsx` / `registry.ts` ordering |
| `/lld/ad-click-aggregator/` | P1-LLD-01-F04 | P1 | 8 h1 on one page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| `/lld/ad-click-aggregator/` | P1-LLD-01-F05 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/ad-click-aggregator/` | P1-LLD-01-F06 | P1 | PrevNext from flat registry order; advanced project has no previous and an unrelated next. | `PrevNext.tsx` / registry ordering |
| `/lld/amazon-locker/` | P1-LLD-01-F07 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/amazon-locker/` | P1-LLD-01-F08 | P1 | STRONG-ANSWER (and diagram source) only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/amazon-locker/` | P1-LLD-01-F09 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |
| `/lld/api-gateway-middleware/` | P1-LLD-01-F10 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/api-gateway-middleware/` | P1-LLD-01-F11 | P1 | STRONG-ANSWER only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/api-gateway-middleware/` | P1-LLD-01-F12 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |
| `/lld/api-gateway/` | P1-LLD-01-F13 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/api-gateway/` | P1-LLD-01-F14 | P1 | STRONG-ANSWER only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/api-gateway/` | P1-LLD-01-F15 | P1 | Missing from DIFFICULTY map; defaults to intermediate despite advanced content. | `registry.ts` DIFFICULTY map |
| `/lld/api-gateway/` | P1-LLD-01-F16 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |
| `/lld/atm-system/` | P1-LLD-01-F17 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/atm-system/` | P1-LLD-01-F18 | P1 | STRONG-ANSWER only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/atm-system/` | P1-LLD-01-F19 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |
| `/lld/car-rental/` | P1-LLD-01-F20 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/car-rental/` | P1-LLD-01-F21 | P1 | STRONG-ANSWER only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/car-rental/` | P1-LLD-01-F22 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |
| `/lld/chess-game/` | P1-LLD-01-F23 | P1 | 8 h1 on one page. | Same renderer files |
| `/lld/chess-game/` | P1-LLD-01-F24 | P1 | STRONG-ANSWER only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/chess-game/` | P1-LLD-01-F25 | P1 | Classified advanced; content is a local board-game design without scale/failure/concurrency depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| `/lld/chess-game/` | P1-LLD-01-F26 | P1 | PrevNext from flat registry order. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1's level table marks `/lld/` as N/A (a mixed catalog) and proposes two changes: `/lld/api-gateway/` from intermediate to advanced and `/lld/chess-game/` from advanced to intermediate (F25), while keeping ad-click-aggregator advanced and amazon-locker, api-gateway-middleware, atm-system and car-rental intermediate. The cited content evidence exists in source (registry map and STRONG-ANSWER files verified above). The chess-game demotion rests on a rubric judgment about the design's depth, which I did not independently re-derive; I have no evidence contradicting it, so I agree with the proposals.

## Not checked

- Live-site `words_in_main`, `h1_count`, `level_badge_count` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and the rubric/pitfalls/follow-ups rendering on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
