# P2-LLD-06 Findings

- Task ID: P2-LLD-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-06.md`
- Live site reachable: yes. Fetched `/lld/parking-lot/` on 2026-12-06; the page loads with the title "Parking Lot". All other evidence is from `main` source (commit 9fc5943a). Crawl counters such as `h1_count`, `prev_next_links` and `overflow_390px` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-06-F01 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>` (within P1's cited 65-67); `MarkdownRenderer.tsx:7-11` injects doc HTML without demoting headings. Each of the 8 projects' 7 rendered docs has exactly 1 `# ` heading (fence-aware counts: online-code-judge, online-shopping-cart, parking-lot, payment-gateway-router, payment-system, price-tracking-service, rate-limiter and restaurant-management all total 7), giving 8 h1 per page. Crawl counts not re-measured. P1 files this as P2 severity. |
| P1-LLD-06-F02 | CANNOT TELL | `overflow_390px.wide` values (1 for payment-gateway-router, 8 for payment-system) are mobile-viewport rendering measurements I cannot reproduce with my tools (no live mobile rendering). The `docScroll: false` detail cannot be verified either way. |
| P1-LLD-06-F03 | CONFIRMED | Badge fact: `"parking-lot": "beginner"` (`registry.ts:31`). Content fact: `02-lld-projects/parking-lot/DESIGN.md:3-20` covers decoupled allocation/ticket/pricing concerns, concurrency-safe spot assignment and v1→v3 version progression (verified by reading the cited lines). Whether that lifts the page to intermediate is P1's rubric judgment. |
| P1-LLD-06-F04 | CONFIRMED | `registry.ts:216` iterates `listDirs("02-lld-projects")` in sorted directory order and `PrevNext.tsx:22-27` treats LLD as one flat list in registry order, so prev/next runs alphabetically: online-shopping-cart → parking-lot → payment-gateway-router and rate-limiter → restaurant-management, crossing levels. Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-06-N01 | All eight pages | P1 | STRONG-ANSWER.md is not rendered for any of the eight projects. The route renders 7 docs and omits `strongAnswer` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`), while every project has the file: online-code-judge (662 words), online-shopping-cart (419), parking-lot (1056), payment-gateway-router (539), payment-system (420), price-tracking-service (453), rate-limiter (681), restaurant-management (1275). P1 reported this omission per page for the P2-LLD-01 set and as its own F01 for the P2-LLD-04 set, but not for this set. | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P2-LLD-06-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/parking-lot/` | P1-LLD-06-F03 | P1 | Badged beginner; design covers allocation, pricing, concurrency and version progression (P1's rubric judgment for intermediate). | `registry.ts` DIFFICULTY map |
| LLD sequence | P1-LLD-06-F04 | P1 | PrevNext follows alphabetical registry order, crossing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes one change: `/lld/parking-lot/` from beginner to intermediate (F03); the other seven keep their current badges (payment-gateway-router, payment-system, price-tracking-service and rate-limiter advanced; online-code-judge, online-shopping-cart and restaurant-management intermediate). The cited content evidence exists in source (registry entry and the cited DESIGN.md lines verified above). The promotion rests on a rubric judgment I did not independently re-derive; I have no evidence contradicting it, so I agree with the proposals.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge evidence: not re-measured (mechanisms confirmed in source; one live page fetched).
- `overflow_390px.wide` on `/lld/payment-gateway-router/` and `/lld/payment-system/` (F02): CANNOT TELL, needs a mobile viewport render.
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
