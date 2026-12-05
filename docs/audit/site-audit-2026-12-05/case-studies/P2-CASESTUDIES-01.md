# P2-CASESTUDIES-01 Findings

- Task ID: P2-CASESTUDIES-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-01.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit e51823b5). Three flagged external URLs were fetched once each from outside the repo (results noted per finding); no interactive browser or viewport measurement was used.

## Finding check

| ID | Verdict | Evidence |
|---|---|---|
| P1-CASESTUDIES-01-F01 | CONFIRMED | `apps/portal/src/app/case-studies/page.tsx` (whole file, 21 lines) exports no `metadata`; `apps/portal/src/app/layout.tsx` line 22 sets `title: SITE_TITLE`, so the index falls back to the site title. |
| P1-CASESTUDIES-01-F02 | CONFIRMED | `apps/portal/src/app/case-studies/page.tsx` lines 6-20 renders only `PageHeader` and `ContentList`; the Pack-to-Case-Study Matrix, Scale Baseline and Learning Path exist only in `case-studies/README.md` lines 6-148. |
| P1-CASESTUDIES-01-F03 | CONFIRMED | `apps/portal/src/content/registry.ts` line 382: `difficulty: "advanced"` hardcoded for every entry in the `case-studies` loop; `case-studies/README.md` lines 88-109 group studies into Beginner, Intermediate and Advanced. |
| P1-CASESTUDIES-01-F04 | CONFIRMED | `apps/portal/src/content/registry.ts` line 374 uses `listDirs("case-studies")`; `apps/portal/src/content/loader.ts` line 86 ends the listing with `.sort()`, giving alphabetical order. |
| P1-CASESTUDIES-01-F05 | CONFIRMED | `case-studies/diagrams/` contains only `stripe-ledger-engine-architecture.mmd` (no `README.md`); `ContentList.tsx` lines 64-66 renders `DifficultyBadge` whenever `item.difficulty` is set, which the hardcoded value always is, so the `coming-soon` status never shows. |
| P1-CASESTUDIES-01-F06 | CONFIRMED | `apps/portal/src/components/content/ContentArticlePage.tsx` line 66 renders `<h1>{title}</h1>`; `case-studies/airbnb-search/README.md` line 1 is `# Airbnb Search & Booking Architecture`, a second h1. |
| P1-CASESTUDIES-01-F07 | CANNOT TELL | Medium serves bots inconsistently. Fetched once each on 2026-12-06: `chronon-airbnbs-ml-feature-platform-...` returned a page; `elasticsearch-at-airbnb-7c08d55e730f` was not retrievable by the fetcher. Both may still load in an interactive browser; that check was not done. |
| P1-CASESTUDIES-01-F08 | CONFIRMED | Alphabetical sort (`loader.ts` line 86) places `airbnb-search` first of the 19 `case-studies/` directories. |
| P1-CASESTUDIES-01-F09 | CONFIRMED | `case-studies/amazon-orders/README.md` line 1 is `# Amazon Order Processing Architecture`; second h1 from `ContentArticlePage.tsx` line 66. |
| P1-CASESTUDIES-01-F10 | CONFIRMED (cause); exact element count CANNOT TELL | `apps/portal/src/app/globals.css` has no `overflow-wrap` or `break-words` rule (grep finds none); long raw URLs sit in `case-studies/amazon-orders/README.md` lines 424, 432 and 440. The `wide: 3` count comes from the Phase 1 crawl and was not re-measured. |
| P1-CASESTUDIES-01-F11 | CONFIRMED | `case-studies/amazon-orders/README.md` line 424 and the Sources entry "How Amazon Handles Peak Traffic" (line 482) both link `https://aws.amazon.com/solutions/case-studies/amazon-retail/`; a fetch on 2026-12-06 returned not found. |
| P1-CASESTUDIES-01-F12 | CONFIRMED | Alphabetical ordering places `amazon-orders` 2nd of 19. |
| P1-CASESTUDIES-01-F13 | CONFIRMED | `case-studies/amazon-orders/README.md` lines 444-450: the Evolution Timeline `Scale` column is `N/A` in every row (1995-2020). |
| P1-CASESTUDIES-01-F14 | CONFIRMED | `apps/portal/src/lib/utils.ts` lines 2-7 capitalizes each hyphen part, emitting `Chatgpt`; `case-studies/chatgpt-inference/README.md` line 1 is a second h1. |
| P1-CASESTUDIES-01-F15 | CONFIRMED | Alphabetical ordering places `chatgpt-inference` 3rd of 19, ahead of `discord-messaging-storage`, `whatsapp-messaging` and `google-spanner-truetime`. |
| P1-CASESTUDIES-01-F16 | CONFIRMED | Alphabetically `diagrams` is the next entry after `chatgpt-inference`, so Next points at the empty stub. |
| P1-CASESTUDIES-01-F17 | CONFIRMED | `case-studies/diagrams/` has no `README.md`; `apps/portal/src/app/case-studies/[study]/page.tsx` lines 47-56 renders `emptyText="Content coming soon."` when the markdown file is missing. |
| P1-CASESTUDIES-01-F18 | CONFIRMED | The stub entry gets `difficulty: "advanced"` from `registry.ts` line 382 like every other directory. |
| P1-CASESTUDIES-01-F19 | CONFIRMED | The empty-state render path in `[study]/page.tsx` lines 47-56 passes no `contentId`, so no Previous/Next navigation renders. |
| P1-CASESTUDIES-01-F20 | CONFIRMED | `registry.ts` line 409 passes `null` as `mainDoc` when the README is absent, and `flagDraft` (lines 152-156) returns early on `null`, so the stub is never draft-flagged and stays in search; `route-manifest.ts` line 66 feeds all `caseStudies` (including the stub) into the sitemap. |
| P1-CASESTUDIES-01-F21 | CONFIRMED | `case-studies/discord-messaging-storage/README.md` line 1 is `# Discord Message Storage Case Study`; second h1 from `ContentArticlePage.tsx` line 66. |
| P1-CASESTUDIES-01-F22 | CONFIRMED | `case-studies/discord-messaging-storage/README.md` contains 0 Mermaid blocks (grep count); the only diagram is the ASCII layout at lines 50-56. |
| P1-CASESTUDIES-01-F23 | CONFIRMED | Section 12 of `case-studies/discord-messaging-storage/README.md` (lines 251-263) contrasts against `whatsapp-messaging` as the companion study, yet alphabetical order puts Discord 5th, ahead of WhatsApp. |
| P1-CASESTUDIES-01-F24 | CONFIRMED | Alphabetically `diagrams` precedes `discord-messaging-storage`, so Previous points at the empty stub. |
| P1-CASESTUDIES-01-F25 | CONFIRMED | `slugToTitle` emits `Github`; `case-studies/github-copilot/README.md` line 1 is a second h1. |
| P1-CASESTUDIES-01-F26 | CONFIRMED | Alphabetical ordering places `github-copilot` 6th of 19, before the distributed-data studies. |
| P1-CASESTUDIES-01-F27 | CONFIRMED | `slugToTitle` emits `Truetime`; `case-studies/google-spanner-truetime/README.md` line 1 is a second h1. |
| P1-CASESTUDIES-01-F28 | CONFIRMED | `apps/portal/src/content/loader.ts` lines 181-196 builds the remark/rehype pipeline with no `remark-math` or `rehype-katex`; `case-studies/google-spanner-truetime/README.md` uses `$...$` and `$$...$$` throughout (lines 11, 41, 43, 45-46, 54, 57, 60, 64, 102-104, 107, 126, 139-140, 155-156 and more). |
| P1-CASESTUDIES-01-F29 | CONFIRMED (cause); exact element count CANNOT TELL | No `overflow-wrap` in `globals.css`; `case-studies/google-spanner-truetime/README.md` lines 356-358 carry long bare URLs in angle brackets. The `wide: 1` count was not re-measured. |
| P1-CASESTUDIES-01-F30 | CONFIRMED | `case-studies/google-spanner-truetime/README.md` line 115 is the plain text `(See architecture diagram in \`diagrams/architecture.mmd\`)`; the referenced `case-studies/google-spanner-truetime/diagrams/architecture.mmd` is a 78-line Mermaid file that is never embedded. |
| P1-CASESTUDIES-01-F31 | CONFIRMED | Alphabetical ordering places `google-spanner-truetime` 7th of 19, before `instagram-feed`, `stripe-ledger-engine` and `twitter-timeline`. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-CASESTUDIES-01-N01 | `/case-studies/airbnb-search/` | 7 | P2 | `case-studies/airbnb-search/README.md` lines 416 and 424 use full raw URLs as their own link text (`[https://medium.com/...](https://medium.com/...)`), which reads as filler and worsens the mobile overflow pattern behind F10/F29. | Give both links descriptive text, as the Sources list at lines 466-471 already does for the same URLs. |
| P2-CASESTUDIES-01-N02 | `/case-studies/` | 1 | P2 | `apps/portal/src/app/case-studies/page.tsx` line 12 sets the visible header title to `📊 Case Studies`, leading with an emoji; other checks on tone (F13-style template cells) suggest the section index presentation is not yet at interview-prep standard. Low priority. | Drop or trailing-place the emoji for a plain `Case Studies` header when the index is reworked for F02. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CASESTUDIES-01-F03 | `/case-studies/` | P1 | `apps/portal/src/content/registry.ts` (per-study difficulty) |
| P1-CASESTUDIES-01-F04 | `/case-studies/` | P1 | `apps/portal/src/content/registry.ts` (explicit order) |
| P1-CASESTUDIES-01-F05 | `/case-studies/` | P1 | `apps/portal/src/content/registry.ts` (exclude `diagrams`) |
| P1-CASESTUDIES-01-F06 | `/case-studies/airbnb-search/` | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` or strip the Markdown h1 |
| P1-CASESTUDIES-01-F08 | `/case-studies/airbnb-search/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |
| P1-CASESTUDIES-01-F09 | `/case-studies/amazon-orders/` | P1 | same single-h1 fix as F06 |
| P1-CASESTUDIES-01-F11 | `/case-studies/amazon-orders/` | P1 | `case-studies/amazon-orders/README.md` lines 424 and 482 |
| P1-CASESTUDIES-01-F12 | `/case-studies/amazon-orders/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |
| P1-CASESTUDIES-01-F14 | `/case-studies/chatgpt-inference/` | P1 | single-h1 fix plus title casing map in `apps/portal/src/lib/utils.ts` |
| P1-CASESTUDIES-01-F15 | `/case-studies/chatgpt-inference/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |
| P1-CASESTUDIES-01-F16 | `/case-studies/chatgpt-inference/` | P1 | `apps/portal/src/content/registry.ts` (exclude `diagrams`) |
| P1-CASESTUDIES-01-F17 | `/case-studies/diagrams/` | P1 | `apps/portal/src/content/registry.ts` (remove route) |
| P1-CASESTUDIES-01-F18 | `/case-studies/diagrams/` | P1 | `apps/portal/src/content/registry.ts` (remove route) |
| P1-CASESTUDIES-01-F19 | `/case-studies/diagrams/` | P1 | `apps/portal/src/app/case-studies/[study]/page.tsx` plus registry exclusion |
| P1-CASESTUDIES-01-F20 | `/case-studies/diagrams/` | P1 | `apps/portal/src/content/registry.ts` (remove route; treat missing README as excluded) |
| P1-CASESTUDIES-01-F21 | `/case-studies/discord-messaging-storage/` | P1 | same single-h1 fix as F06 |
| P1-CASESTUDIES-01-F23 | `/case-studies/discord-messaging-storage/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |
| P1-CASESTUDIES-01-F24 | `/case-studies/discord-messaging-storage/` | P1 | `apps/portal/src/content/registry.ts` (exclude `diagrams`) |
| P1-CASESTUDIES-01-F25 | `/case-studies/github-copilot/` | P1 | single-h1 fix plus casing map |
| P1-CASESTUDIES-01-F26 | `/case-studies/github-copilot/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |
| P1-CASESTUDIES-01-F27 | `/case-studies/google-spanner-truetime/` | P1 | single-h1 fix plus casing map |
| P1-CASESTUDIES-01-F28 | `/case-studies/google-spanner-truetime/` | P1 | `apps/portal/src/content/loader.ts` (add remark-math + rehype-katex and allow KaTeX in the sanitize schema) or rewrite formulas in Unicode |
| P1-CASESTUDIES-01-F30 | `/case-studies/google-spanner-truetime/` | P1 | `case-studies/google-spanner-truetime/README.md` line 115 (embed the Mermaid block) |
| P1-CASESTUDIES-01-F31 | `/case-studies/google-spanner-truetime/` | P1 | `apps/portal/src/content/registry.ts` (ordering) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/case-studies/` | advanced | none (section index) | none (section index) | Yes |
| `/case-studies/airbnb-search/` | advanced | advanced | advanced (3+ HLD prerequisites: sharding, caching, queues, geo-search) | Yes |
| `/case-studies/amazon-orders/` | advanced | advanced | advanced (Saga vs 2PC, eventual consistency, 10x peak scaling) | Yes |
| `/case-studies/chatgpt-inference/` | advanced | advanced | advanced (cross-section HLD + GenAI prerequisites) | Yes |
| `/case-studies/diagrams/` | advanced | remove (not a lesson) | remove (not a lesson) | Yes |
| `/case-studies/discord-messaging-storage/` | advanced | advanced | advanced (partitioning, LSM compaction, live migration) | Yes |
| `/case-studies/github-copilot/` | advanced | advanced | advanced (cross-section HLD + GenAI safety/evals) | Yes |
| `/case-studies/google-spanner-truetime/` | advanced | advanced | advanced (strict serializability, Commit Wait, MVCC reads) | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): duplicate-h1 counts, `words_in_main`, badge counts, `says_coming_soon` and prev/next link text are confirmed from source code paths, not re-measured on the rendered site.
- Interactive browser check of the two Medium URLs flagged in F07 (bot blocking cannot be distinguished from a dead link by a fetcher).
- Mobile 390 px overflow element counts for F10 and F29 (the CSS cause is confirmed; exact element counts come from the Phase 1 crawl).
- Dark mode styling, Mermaid dark-theme re-rendering, and interactive UI (search modal, TOC scroll-spy, mark-complete persistence, mobile drawer).
- Pages assigned to P1-CASESTUDIES-02 and P1-CASESTUDIES-03.
