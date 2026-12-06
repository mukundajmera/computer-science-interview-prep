# P2-REVEAL-05 Findings

- Task ID: P2-REVEAL-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-05.md`
- Live site reachable: yes (corroborated on the same route during P2-REVEAL-04: `/reveal/solution/coding/trie-pack/` loads). Evidence for this task is from `main` source (commit 37b90d6e). Crawl counters such as `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 18 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 18 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-05-F01 | CONFIRMED | `registry.ts:334-341` builds the genai-hld section from `listDirs("06-genai-systems/02-llm-hld-projects")` (verified); `loader.ts:82-86` returns directory names `.sort()`ed (verified); `LEVEL-RUBRIC.md:18` indeed says "Alphabetical order is never a reason" (verified). P1 files this as P2 severity. |
| P1-REVEAL-05-F02 | CONFIRMED | Same mechanism as F01 (ai-coding-copilot). P2 severity. |
| P1-REVEAL-05-F03 | CONFIRMED | Same mechanism (ai-search-engine). P2 severity. |
| P1-REVEAL-05-F04 | CONFIRMED | Same mechanism (document-qa-rag). P2 severity. |
| P1-REVEAL-05-F05 | CONFIRMED | Same mechanism (fine-tuning-pipeline). P2 severity. |
| P1-REVEAL-05-F06 | CONFIRMED | Same mechanism (inference-serving-platform). P2 severity. |
| P1-REVEAL-05-F07 | CONFIRMED | The reveal solution route renders only `<article>` + MarkdownRenderer (`reveal/solution/[type]/[slug]/page.tsx:33-36`), no PrevNext; `Breadcrumb.tsx:35-44` renders links only for crumbs flagged `isRoute` (verified). Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-05-F08 | CONFIRMED | Same route evidence as F07 (heap-priority-queue-pack). |
| P1-REVEAL-05-F09 | CONFIRMED | Same route evidence (sliding-window-pack). |
| P1-REVEAL-05-F10 | CONFIRMED | Same route evidence (trie-pack). |
| P1-REVEAL-05-F11 | CONFIRMED | Same route evidence (two-pointers-pack). |
| P1-REVEAL-05-F12 | CONFIRMED | Same route evidence (union-find-pack). |
| P1-REVEAL-05-F13 | CONFIRMED | Same route evidence (agentic-workflow-orchestrator). |
| P1-REVEAL-05-F14 | CONFIRMED | Same route evidence (ai-coding-copilot). |
| P1-REVEAL-05-F15 | CONFIRMED | Same route evidence (ai-search-engine). |
| P1-REVEAL-05-F16 | CONFIRMED | Same route evidence (document-qa-rag). |
| P1-REVEAL-05-F17 | CONFIRMED | Same route evidence (fine-tuning-pipeline). |
| P1-REVEAL-05-F18 | CONFIRMED | Same route evidence (inference-serving-platform). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Twelve solution pages | P1-REVEAL-05-F07..F18 | P1 | No previous/next navigation on reveal solution pages. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes the six coding packs (greedy, heap-priority-queue, sliding-window, trie, two-pointers, union-find) as Intermediate and the six genai-hld solutions (agentic-workflow-orchestrator, ai-coding-copilot, ai-search-engine, document-qa-rag, fine-tuning-pipeline, inference-serving-platform) as Advanced, matching the registry's `difficulty: "advanced"` for genai-hld entries (`registry.ts:340`, verified). P1's level table gives no further per-page evidence citations. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `prev_next_links` per page: not re-measured (mechanisms confirmed in source; the route's live reachability was corroborated in P2-REVEAL-04).
- Solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
