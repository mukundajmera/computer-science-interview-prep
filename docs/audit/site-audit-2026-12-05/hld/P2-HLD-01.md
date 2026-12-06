# P2-HLD-01 Findings

- Task ID: P2-HLD-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-01.md`
- Live site reachable: yes. Fetched `/hld/api-gateway/` on 2026-12-06; it corroborates F08 (title tag and wrapper `<h1>` read `Api Gateway` while the source document's heading is `# API Gateway`). All other evidence is from `main` source (commit 9c370513). Crawl counters such as `h1_count`, `prev_next_links` and `words_in_main` were not re-measured with a browser; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all. Crawl counters were not re-measured; see "Not checked".

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-01-F01 | CONFIRMED | `ad-click-aggregator` has 8 rendered docs (PROBLEM/DESIGN/APPROACH/RUBRIC/PITFALLS/FOLLOW-UPS/COMPARISON/STRONG-ANSWER, mapped at `registry.ts:263-279` and loaded by `app/hld/[project]/page.tsx:51-69`), each opening with one `# ` heading; plus the wrapper `<h1>` (`ContentArticlePage.tsx:66`) that is 9 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLD-01-F02 | CONFIRMED | `api-gateway` has the same 8 rendered docs, each with one `# ` heading, plus the wrapper = 9. It also has a ninth source doc not rendered; see new finding N01. |
| P1-HLD-01-F03 | CONFIRMED | `bot-detection-platform`: same 8-doc mechanism, 9 `<h1>`s. |
| P1-HLD-01-F04 | CONFIRMED | `bot-detection`: same mechanism, 9 `<h1>`s. |
| P1-HLD-01-F05 | CONFIRMED | `brokerage-platform`: same mechanism, 9 `<h1>`s. `DESIGN.md` has a second line starting `# ` at line 336, but it is a Python comment inside a fenced code block (the `\`\`\`python` fence opens at line 335), so it does not render as a heading. |
| P1-HLD-01-F06 | CONFIRMED | `chat-service`: same mechanism, 9 `<h1>`s. |
| P1-HLD-01-F07 | CONFIRMED | `collaborative-doc-editor`: same mechanism, 9 `<h1>`s. |
| P1-HLD-01-F08 | CONFIRMED | `registry.ts:275` sets `title: slugToTitle(proj)`; `slugToTitle` (`utils.ts:2-7`) renders `api-gateway` as `Api Gateway`. Live fetch confirms the title tag and wrapper `<h1>` read `Api Gateway` while `PROBLEM.md`'s own heading is `# API Gateway`. |
| P1-HLD-01-F09 | CONFIRMED | HLD projects are discovered by sorted directory listing (`registry.ts:263-279`, `loader.ts:86`) and `PrevNext.tsx:22-27` preserves registry order. The first 7 sorted dirs are exactly `ad-click-aggregator` → `api-gateway` → `bot-detection` → `bot-detection-platform` → `brokerage-platform` → `chat-service` → `collaborative-doc-editor`, interleaving intermediate and advanced items. Crawl `prev_next_links` not re-measured. |
| P1-HLD-01-F10 | CONFIRMED | Badge `intermediate` comes from `getDifficulty(proj)` while the content matches advanced: `api-gateway/PROBLEM.md:4` (distributed rate limiting, auth/mTLS, circuit breaking), `:24-25` (10M DAU, 500M requests/day), `DESIGN.md:156-160` (circuit-breaker failure mechanics and alternatives). Level proposal assessed in the level table. |
| P1-HLD-01-F11 | CONFIRMED | `bot-detection/PROBLEM.md:25` (500M+ DAU), `:50` (account-level adversarial detection), `:68` (sparse gold labels under adversarial dynamics) confirmed verbatim. Level proposal assessed in the level table. |
| P1-HLD-01-F12 | CONFIRMED | `chat-service/PROBLEM.md:31` (10M+ concurrent sessions), `:39` (500M DAU, 40 sends/user/day), `:46` (20B messages/day, ~231K msg/s average), `:96` (multi-region, multi-device sync, ordering/replay) confirmed verbatim. Level proposal assessed in the level table. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-HLD-01-N01 | `/hld/api-gateway/` | 2 COMPLETE | P2 | `04-hld-projects/api-gateway/CODE-WALKTHROUGH.md` exists and opens with its own `# ` heading, but the HLD registry docs map (`apps/portal/src/content/registry.ts:263-279`) maps only the 8 standard docs — `walkthrough` is mapped only for LLD projects (`registry.ts:231`) — so the walkthrough is not rendered or linked on the portal page. | Add `CODE-WALKTHROUGH.md` to the HLD docs map and a corresponding tab, or link it from a rendered doc. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-HLD-01-F01, F02, F03, F04, F05, F06, F07 | 7 HLD project pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) plus demoted document titles in the source docs |
| P1-HLD-01-F09 | `/hld/` | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (curated prerequisite order) |
| P1-HLD-01-F10, F11, F12 | 3 HLD project pages | P1 | `apps/portal/src/content/registry.ts` (`DIFFICULTY` overrides for `api-gateway`, `bot-detection`, `chat-service`) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/hld/` | mixed badges | No single level (section index) | No single level (section index) | Yes |
| `/hld/ad-click-aggregator/` | advanced | advanced | advanced (watermarks, late-event correction, replay/idempotency) | Yes |
| `/hld/api-gateway/` | intermediate | advanced | advanced (10M DAU/500M req-day scale, distributed rate limiting, breaker failure design) | Yes |
| `/hld/bot-detection-platform/` | advanced | advanced | advanced (two scoring lanes, canary rollback at 500M DAU) | Yes |
| `/hld/bot-detection/` | intermediate | advanced | advanced (500M+ DAU adversarial detection, sparse-label trade-offs) | Yes |
| `/hld/brokerage-platform/` | advanced | advanced | advanced (double-entry ledger consistency, exchange failure reconciliation) | Yes |
| `/hld/chat-service/` | intermediate | advanced | advanced (10M+ concurrent sessions, 20B msgs/day, multi-device replay) | Yes |
| `/hld/collaborative-doc-editor/` | advanced | advanced | advanced (10M concurrent sockets, concurrent edit convergence) | Yes |

## Not checked

- Crawl counters (`h1_count`, `prev_next_links`, `title_tag` for pages other than api-gateway, `level_badges_shown`, `words_in_main`) were not re-measured with a browser; the live fetch returns Markdown. One live page (`/hld/api-gateway/`) was fetched and corroborates F08.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks, keyboard/screen-reader heading navigation) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected; Phase 1's evidence records rendered SVGs and no broken/blocked links.
- External link targets were not re-fetched; Phase 1's crawl recorded `broken_or_blocked_links: []` for all 8 pages.
- The other HLD project pages are covered by P2-HLD-02 through P2-HLD-07.
