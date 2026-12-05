# P2-CASESTUDIES-02 Findings

- Task ID: P2-CASESTUDIES-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-02.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit e51823b5). Eleven flagged external URLs were fetched once each from outside the repo on 2026-12-06 (results noted per finding); no interactive browser or viewport measurement was used.

## Finding check

| ID | Verdict | Evidence |
|---|---|---|
| P1-CASESTUDIES-02-F01 | CONFIRMED | All 8 `case-studies/<name>/README.md` files start with a `# ...` h1 on line 1, and `apps/portal/src/components/content/ContentArticlePage.tsx` line 66 renders a second `<h1>{title}</h1>`. |
| P1-CASESTUDIES-02-F02 | CONFIRMED | `apps/portal/src/lib/utils.ts` lines 2-7 capitalizes only the first letter of each hyphen token, producing `Linkedin Feed` and `Meta Memcache Tao` (the README h1s read `LinkedIn Professional Feed Architecture` and `Meta Memcache and TAO Case Study`). |
| P1-CASESTUDIES-02-F03 | CONFIRMED (cause); exact element counts CANNOT TELL | `apps/portal/src/app/globals.css` line 27 sets `overflow-x: clip` and contains no `overflow-wrap`/`break-words` rule (grep finds none); long unbroken URLs sit at `case-studies/linkedin-feed/README.md` line 436, `case-studies/meta-memcache-tao/README.md` line 302 and `case-studies/snowflake-data-warehouse/README.md` line 303. The `wide` counts come from the Phase 1 crawl and were not re-measured. |
| P1-CASESTUDIES-02-F04 | CONFIRMED | `case-studies/snowflake-data-warehouse/README.md` line 292 links `diagrams/architecture.mmd`; `apps/portal/src/content/resource-links.ts` lines 310-316 return `null` for case-studies paths deeper than 2 segments, so lines 401-405 rewrite the link to GitHub instead of rendering the diagram. The page has 0 Mermaid blocks (grep count). |
| P1-CASESTUDIES-02-F05 | CONFIRMED | `case-studies/stripe-ledger-engine/README.md` line 49 links `diagrams/architecture.mmd` under the same rewrite path; 0 Mermaid blocks in the file. |
| P1-CASESTUDIES-02-F06 | CONFIRMED | `case-studies/meta-memcache-tao/README.md` and `case-studies/shopify-flash-sale/README.md` each contain 0 Mermaid blocks and no `.mmd` link. |
| P1-CASESTUDIES-02-F07 | CONFIRMED in part | `case-studies/instagram-feed/README.md` line 438's `https://www.infoq.com/presentations/instagram-scale/` was not found when fetched on 2026-12-06. The line 434 `https://instagram-engineering.com/` timeout was NOT reproduced: the site loaded on 2026-12-06 with title "Instagram Engineering". |
| P1-CASESTUDIES-02-F08 | CONFIRMED in part | Fetched 2026-12-06: `engineering.linkedin.com/blog/2022/venice` (line 480) and `engineering.linkedin.com/blog/2018/06/scaling-linkedin-feed-with-machine-learning` (line 482) were not found. The third URL, `.../log-what-every-software-engineer-should-know-about-real-time-datas-unifying` (lines 436, 481), LOADED with the correct article title, so its 404 claim is not supported. |
| P1-CASESTUDIES-02-F09 | CONFIRMED | All 5 URLs (`case-studies/spotify-streaming/README.md` lines 472-477, including `infoq.com/presentations/spotify-backend/`) were fetched on 2026-12-06 and none were found. The "Event Delivery System" label at line 472 indeed points at a DevOps-productivity article. |
| P1-CASESTUDIES-02-F10 | NOT SUPPORTED | `https://dl.acm.org/doi/10.1145/2882903.2903741` (`case-studies/snowflake-data-warehouse/README.md` line 303) loaded on 2026-12-06 with the correct title "The Snowflake Elastic Data Warehouse". The 403 was crawler bot blocking; the link is live. |
| P1-CASESTUDIES-02-F11 | CONFIRMED | `case-studies/instagram-feed/README.md` lines 442-444 reference `` `04-hld-projects/news-feed/` `` and `` `02-lld-projects/instagram-core/` `` as unlinked inline code. |
| P1-CASESTUDIES-02-F12 | CONFIRMED | `apps/portal/src/content/registry.ts` line 382 hardcodes `difficulty: "advanced"` for every case study; `case-studies/README.md` lines 88-109 place `instagram-feed` and `linkedin-feed` under Beginner and `netflix-streaming` and `spotify-streaming` under Intermediate. |
| P1-CASESTUDIES-02-F13 | CONFIRMED | `apps/portal/src/content/loader.ts` line 86 sorts directory names alphabetically; the stated cross-references (`instagram-feed/README.md` line 394 builds on twitter-timeline; `shopify-flash-sale/README.md` lines 287-288 name amazon-orders and stripe-ledger-engine) are present. |
| P1-CASESTUDIES-02-F14 | CONFIRMED | `case-studies/stripe-ledger-engine/README.md`: `*End of Case Study*` sits mid-file at line 188 of 378, followed by 8 unnumbered `###` subsections (lines 190-228) and generic `## 12.`–`## 18.` sections (lines 232-364); duplicate `---` at lines 51-53; `## Related Repo Content` at line 373 follows body text without a blank line. |
| P1-CASESTUDIES-02-F15 | CONFIRMED | `instagram-feed/README.md` line 476 says MySQL in 2010 vs PostgreSQL at line 45; `linkedin-feed/README.md` line 442 says Oracle in 2003 with all-`N/A` Scale cells (lines 442-446); `spotify-streaming/README.md` lines 438-442 are all-`N/A` and give 2014 for leaving P2P vs 2012 at lines 77 and 343; `[not public]` sources appear at `instagram-feed:462`, `linkedin-feed:428`, `netflix-streaming:442`, `spotify-streaming:416` and `:424`; `## 📚 Sources` sits mid-article at `instagram-feed:432` and `netflix-streaming:418`. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-CASESTUDIES-02-N01 | `/case-studies/linkedin-feed/` | 7 | P2 | `case-studies/linkedin-feed/README.md` line 436 uses a full raw URL as its own link text (`[https://engineering.linkedin.com/...](...)`), the same readability/overflow defect filed for airbnb-search in P2-CASESTUDIES-01-N01. | Give the link descriptive text, matching the Sources list style at line 481. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CASESTUDIES-02-F01 | All 8 pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (or strip the Markdown h1) |
| P1-CASESTUDIES-02-F04 | `/case-studies/snowflake-data-warehouse/` | P1 | `case-studies/snowflake-data-warehouse/README.md` line 292 (inline the Mermaid block) or `apps/portal/src/content/resource-links.ts` |
| P1-CASESTUDIES-02-F05 | `/case-studies/stripe-ledger-engine/` | P1 | `case-studies/stripe-ledger-engine/README.md` line 49 (inline the Mermaid block) |
| P1-CASESTUDIES-02-F07 | `/case-studies/instagram-feed/` | P1 | `case-studies/instagram-feed/README.md` line 438 (dead InfoQ link) |
| P1-CASESTUDIES-02-F08 | `/case-studies/linkedin-feed/` | P1 | `case-studies/linkedin-feed/README.md` lines 480 and 482 (2 dead links) |
| P1-CASESTUDIES-02-F09 | `/case-studies/spotify-streaming/` | P1 | `case-studies/spotify-streaming/README.md` lines 472-477 (5 dead links) |
| P1-CASESTUDIES-02-F13 | All 8 pages | P1 | `apps/portal/src/content/registry.ts` (explicit prerequisite order) |
| P1-CASESTUDIES-02-F14 | `/case-studies/stripe-ledger-engine/` | P1 | `case-studies/stripe-ledger-engine/README.md` (mid-file End marker, boilerplate sections 12-18, separators) |

Note: P1-CASESTUDIES-02-F10 is removed from the failing list because the ACM link is live as of 2026-12-06. F07's instagram-engineering.com line and F08's "The Log" line need no fix.

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/case-studies/instagram-feed/` | advanced | advanced | advanced (4+ prerequisites: sharding, caching, CDN, queues) | Yes |
| `/case-studies/linkedin-feed/` | advanced | advanced | advanced (Kafka, custom storage engines, graph ranking) | Yes |
| `/case-studies/meta-memcache-tao/` | advanced | advanced | advanced (USENIX paper internals, 9 failure modes) | Yes |
| `/case-studies/netflix-streaming/` | advanced | advanced | advanced (global CDN placement, chaos engineering) | Yes |
| `/case-studies/shopify-flash-sale/` | advanced | advanced | advanced (7+ prerequisites, pod isolation, SKU contention) | Yes |
| `/case-studies/snowflake-data-warehouse/` | advanced | advanced | advanced (3 architectures compared, MVCC pruning, cost modeling) | Yes |
| `/case-studies/spotify-streaming/` | advanced | advanced | advanced (P2P-to-GCP evolution, ML pipelines) | Yes |
| `/case-studies/stripe-ledger-engine/` | advanced | advanced | advanced (double-entry invariants, idempotency locking) | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts, overflow counts and prev/next link text are confirmed from source code paths, not re-measured on the rendered site.
- Mobile 390 px `wide` element counts for F03 (CSS cause confirmed; counts come from the Phase 1 crawl).
- Dark mode, Mermaid dark-theme rendering, and interactive UI (search modal, TOC scroll-spy, mark-complete, mobile drawer).
- Whether the confirmed-dead external links have live replacements (finding replacements is fix work, not audit work).
- Pages assigned to P1-CASESTUDIES-01 and P1-CASESTUDIES-03.
