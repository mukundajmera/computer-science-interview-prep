# P1-HLD-06 — HLD projects pages 6 of 7

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLD-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLD-06-F01 | `/hld/realtime-gaming-leaderboard/` | 1 | P2 | Evidence `pages[0].h1_count` is `9`; `pages[0].h1` contains the page title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders its own H1 while imported Markdown headings are also retained. | Keep the page title as the sole H1; demote included document headings to appropriate nested levels. |
| P1-HLD-06-F02 | `/hld/realtime-metrics-platform/` | 1 | P2 | Evidence `pages[1].h1_count` is `9`; `pages[1].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F03 | `/hld/ride-sharing/` | 1 | P2 | Evidence `pages[2].h1_count` is `9`; `pages[2].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F04 | `/hld/search-autocomplete/` | 1 | P2 | Evidence `pages[3].h1_count` is `9`; `pages[3].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F05 | `/hld/social-graph-engine-tao/` | 1 | P2 | Evidence `pages[4].h1_count` is `9`; `pages[4].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F06 | `/hld/social-post-search/` | 1 | P2 | Evidence `pages[5].h1_count` is `9`; `pages[5].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F07 | `/hld/stock-exchange-matching-engine/` | 1 | P2 | Evidence `pages[6].h1_count` is `9`; `pages[6].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F08 | `/hld/ticketing-platform/` | 1 | P2 | Evidence `pages[7].h1_count` is `9`; `pages[7].h1` contains the title plus eight lesson headings. `ContentArticlePage.tsx:65-67` renders the title H1 separately from Markdown. | Keep one page-level H1 and render the document headings below it in hierarchy. |
| P1-HLD-06-F09 | `/hld/realtime-metrics-platform/` | 1 | P2 | Evidence `pages[1].overflow_390px.wide` is `1` (desktop `wide` is `0`). | Identify the offending wide element and make it wrap or scroll within its own container on narrow screens. |
| P1-HLD-06-F10 | `/hld/social-post-search/` | 5 | P2 | Evidence `pages[5].level_badges_shown` is `advanced`; its `prev_next_links` place it between Social Graph Engine Tao and Stock Exchange Matching Engine. Registry ordering follows `listDirs("04-hld-projects")` (`registry.ts:261-264`), not learner level. | Order this advanced unit after the intermediate HLD projects, or otherwise group the project sequence by prerequisites and level. |
| P1-HLD-06-F11 | `/hld/realtime-gaming-leaderboard/` | 4 | P1 | Evidence `pages[0].level_badges_shown` is `intermediate`; source `04-hld-projects/realtime-gaming-leaderboard/APPROACH.md:35-59` treats 500M users, 250k QPS and score-range sharding trade-offs. | Propose advanced: it assumes scale/sharding knowledge and analyzes alternatives and hotspot failure modes. |
| P1-HLD-06-F12 | `/hld/realtime-metrics-platform/` | 4 | P1 | Evidence `pages[1].level_badges_shown` is `intermediate`; source `04-hld-projects/realtime-metrics-platform/APPROACH.md:17-48` covers million-point/sec scale, 64-shard fan-out, degraded reads and staff-level trade-offs. | Propose advanced: scale, failure semantics and depth-oriented alternatives match the rubric's advanced signals. |
| P1-HLD-06-F13 | `/hld/ride-sharing/` | 4 | P1 | Evidence `pages[2].level_badges_shown` is `intermediate`; source `04-hld-projects/ride-sharing/APPROACH.md:33-68` requires strong assignment consistency, eventual location consistency and 250K QPS reasoning. | Propose advanced: it combines high-scale geo/dispatch concerns with consistency and failure trade-offs. |
| P1-HLD-06-F14 | `/hld/social-graph-engine-tao/` | 4 | P1 | Evidence `pages[4].level_badges_shown` is `intermediate`; source `04-hld-projects/social-graph-engine-tao/APPROACH.md:47-77` compares TAO-style two-tier caches, sharding, consistency and supernode handling. | Propose advanced: production-scale architecture, cache consistency, alternatives and supernode failure modes exceed the intermediate rubric. |
| P1-HLD-06-F15 | `/hld/stock-exchange-matching-engine/` | 4 | P1 | Evidence `pages[6].level_badges_shown` is `intermediate`; source `04-hld-projects/stock-exchange-matching-engine/APPROACH.md:5-12,47-48` covers extreme latency optimization, deterministic state machines and active-passive replication. | Propose advanced: ultra-low latency, deterministic failover, concurrency constraints and production trade-offs are senior-level signals. |
| P1-HLD-06-F16 | `/hld/ticketing-platform/` | 4 | P1 | Evidence `pages[7].level_badges_shown` is `intermediate`; source `04-hld-projects/ticketing-platform/DESIGN.md:216-245,278-296` handles concurrent seat transitions, payment retries, failure/reconciliation and alternative locking/conditional-update strategies. | Propose advanced: high-concurrency correctness, failure modes and alternative designs meet the rubric's advanced signals. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/realtime-gaming-leaderboard/` | intermediate | advanced | 500M-user/250k-QPS scale, sharding alternatives and hotspot trade-offs (APPROACH.md:35-59). |
| `/hld/realtime-metrics-platform/` | intermediate | advanced | Million-point/sec sizing, shard fan-out and degraded-read/failure semantics (APPROACH.md:17-48). |
| `/hld/ride-sharing/` | intermediate | advanced | High-QPS geospatial dispatch and explicit strong/eventual consistency split (APPROACH.md:33-68). |
| `/hld/search-autocomplete/` | intermediate | intermediate | Standard interview design with latency, read/write separation, RAM sizing and sharding/trending trade-offs (APPROACH.md:17-67). |
| `/hld/social-graph-engine-tao/` | intermediate | advanced | Production-scale two-tier cache, sharding, consistency and supernode alternatives (APPROACH.md:47-77). |
| `/hld/social-post-search/` | advanced | advanced | Search-index derived read model, scale and consistency trade-offs; current level is appropriate (STRONG-ANSWER.md:6-20). |
| `/hld/stock-exchange-matching-engine/` | intermediate | advanced | Ultra-low-latency matching, deterministic sequencing/replication and failover alternatives (APPROACH.md:5-12,47-48). |
| `/hld/ticketing-platform/` | intermediate | advanced | High-concurrency seat correctness, payment retry and recovery, plus locking alternatives (DESIGN.md:216-245,278-296). |

## Not checked

- Round A relied on the supplied rendered Playwright crawl and external link-check evidence; no independent live browser session was run. The evidence records all eight pages as HTTP 200 with no load errors, raw Markdown, unrendered Mermaid, console errors, or broken/blocked links. Per task instructions, an external 403/429 would be treated as “verify in browser,” not dead; none is recorded here.
- The evidence's `headings_with_no_body` values were not treated as proof of empty sections: the rendered crawl itself can flag heading structures without confirming missing Markdown body. A source-by-source audit for every empty heading was not completed.
- The crawl link checker reports no broken links, but no manual click-through of every internal, GitHub, or external link was performed in this round.
- No independent Round B checks were performed; Round B remains pending.
