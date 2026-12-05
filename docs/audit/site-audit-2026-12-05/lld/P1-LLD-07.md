# P1-LLD-07 — LLD projects pages 7 of 8

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: docs/audit/site-audit-2026-12-05/evidence/P1-LLD-07.json

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-07-F01 | All eight listed pages | 1 | P1 | Evidence JSON pages[].h1_count is 8 for every page; each h1 list contains the page title plus seven document headings. apps/portal/src/components/content/ContentArticlePage.tsx:65-67 renders the page title as an H1; apps/portal/src/components/content/MarkdownRenderer.tsx:7-10 inserts the Markdown HTML unchanged. | Normalize Markdown heading levels in the shared renderer so the page title is the only H1 and lesson sections start at H2, retaining nested heading hierarchy and anchors. |
| P1-LLD-07-F02 | All eight listed pages | 5 | P1 | Evidence JSON prev_next_links show the sequence Ride Sharing System → Rideshare Matching Engine → Snake And Ladder → Social Post Search → Splitwise → Stack Overflow → Task Planner → Text Editor. apps/portal/src/content/loader.ts:75-86 sorts directory names; apps/portal/src/components/content/PrevNext.tsx:22-26,39 uses registry order for the flat LLD sequence. This places a beginner page after two advanced/intermediate pages, with levels interleaved thereafter. | Define a learner-oriented LLD order rather than inheriting alphabetical directory order: put beginner material first, then intermediate, then advanced; among these pages, place the focused matching-engine lesson before the broader ride-sharing design. |
| P1-LLD-07-F03 | /lld/rideshare-matching-engine/ | 4 | P1 | Evidence JSON pages[1].level_badges_shown is ["intermediate"]. 02-lld-projects/rideshare-matching-engine/PROBLEM.md:4,9-18,26-29,43-46 combines concurrent atomic allocation, a driver FSM, nearest-neighbor ranking, surge pricing, thread safety, rollback/failure handling, and geohash/fine-grained-lock progression. | Change this page difficulty metadata to advanced; its concurrency, failure, and optimization concerns go beyond a standard intermediate interview exercise. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| /lld/ride-sharing-system/ | advanced | advanced | Assumes concurrency and matching trade-offs and targets thousands of concurrent requests (02-lld-projects/ride-sharing-system/PROBLEM.md:39-53). |
| /lld/rideshare-matching-engine/ | intermediate | advanced | Atomic allocation, thread safety, rollback, and spatial-index/locking alternatives (02-lld-projects/rideshare-matching-engine/PROBLEM.md:4-18,26-46). |
| /lld/snake-and-ladder/ | beginner | beginner | Starts from a familiar game and defines a bounded board/turn-taking problem without requiring site prerequisites (02-lld-projects/snake-and-ladder/PROBLEM.md:3-17,31-38). |
| /lld/social-post-search/ | advanced | advanced | Requires inverted-index/query-planning concepts and compares ranking, indexing consistency, and idempotent ingestion (02-lld-projects/social-post-search/PROBLEM.md:12,20-44). |
| /lld/splitwise/ | advanced | advanced | Combines balance correctness, concurrent expense mutations, and settlement minimization (02-lld-projects/splitwise/PROBLEM.md:21-29,115). |
| /lld/stack-overflow/ | advanced | advanced | Calls for concurrency, consistency, availability, and millions-scale Q&A/search concerns (02-lld-projects/stack-overflow/PROBLEM.md:22-46). |
| /lld/task-planner/ | intermediate | intermediate | A standard LLD task combines task/sprint state, hierarchy, and rollover with explicit in-memory scope (02-lld-projects/task-planner/PROBLEM.md:5-19,27-30). |
| /lld/text-editor/ | intermediate | intermediate | Applies Command/undo-redo plus buffer-structure trade-offs, but remains a bounded in-memory exercise (02-lld-projects/text-editor/PROBLEM.md:3-33). |

## Not checked

- Round B independent re-check and comparison are pending; no Round B confirmations or new findings are claimed here. Round C was not performed.
- This report treats the supplied 2026-12-05 rendered crawl and polite link-check result as live-site evidence, as instructed; I did not launch a separate browser session. The evidence reports HTTP 200 for all eight pages, no load or console errors, no raw Markdown or unrendered Mermaid, breadcrumbs and previous/next navigation on each, and an empty broken_or_blocked_links list. External-link failures were therefore not observed in this task evidence.
