# P2-GENAI-07 Findings

- Task ID: P2-GENAI-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-07.md`
- Live site reachable: not fetched for this task. All evidence below is from `main` source (commit b33d8103). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-07-F01 | CONFIRMED | Each of the 6 project folders opens all three documents with `# ` headings: `semantic-embedding-cache` (`# Problem: Semantic Embedding Cache`, `# Design: ...`, `# Approach: ...`), `speculative-decoding-cache` (`# Speculative Decoding: The Problem Space`, `# ...: Design`, `# ...: Approach`), `streaming-token-aggregator` (`# Problem Statement: ...`, `# Design: ...`, `# Approach: ...`), `token-streaming-server` (same pattern), `tool-router` (`# Tool Router`, `# Design for Tool Router`, `# Design Approach for Tool Router`), `vector-store-inverted-index` (`# Vector Store & Inverted Index: Problem Definition`, `# ...: System Design`, `# ...: Algorithm Approach`). With the wrapper `<h1>` (`ContentArticlePage.tsx:66`, route `app/genai/lld/[project]/page.tsx:51-68`) that is 4 `<h1>`s per page. Crawl `h1_count` values not re-measured. |
| P1-GENAI-07-F02 | CONFIRMED | Sorted LLD directory order places these 6 projects 12th-17th of 17: `semantic-embedding-cache` → `speculative-decoding-cache` → `streaming-token-aggregator` → `token-streaming-server` → `tool-router` → `vector-store-inverted-index`, preceded by `safety-filter-policy-engine` (11th) (`registry.ts:314-321`, `loader.ts:86`; `PrevNext.tsx:22-27` inherits registry order). The recommended prerequisite-led order is a curriculum judgement; no curated LLD learning order exists in `01-llm-lld-projects/` to compare against. |
| P1-GENAI-07-F03 | CONFIRMED | Badge shows `advanced` (hardcoded at `registry.ts:320`). `tool-router/PROBLEM.md:31-35` confirmed (handlers are synchronous callables; parameter schemas cover basic types) and `APPROACH.md:192-200` confirms the staged v1/v2/v3 progression with concurrency deferred to later versions. Level proposal assessed in the level table. |

## New findings

None beyond the Phase 1 list for these 6 pages.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-07-F01 | all 6 LLD pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) plus demoted document titles in the source docs |
| P1-GENAI-07-F02 | GenAI LLD sequence | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit prerequisite order) |
| P1-GENAI-07-F03 | `/genai/lld/tool-router/` | P1 | `apps/portal/src/content/registry.ts` (per-unit difficulty) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/lld/semantic-embedding-cache/` | advanced | advanced | advanced (similarity search plus eviction/TTL and tenant isolation, with scaling limits) | Yes |
| `/genai/lld/speculative-decoding-cache/` | advanced | advanced | advanced (assumes inference/KV-cache concepts; distribution-preserving verification) | Yes |
| `/genai/lld/streaming-token-aggregator/` | advanced | advanced | advanced (producer-consumer concurrency and backpressure trade-offs) | Yes |
| `/genai/lld/token-streaming-server/` | advanced | advanced | advanced (async generation, SSE, cancellation, privacy boundaries) | Yes |
| `/genai/lld/tool-router/` | advanced | intermediate | intermediate (synchronous registry/validation/middleware core; concurrency staged) | Yes |
| `/genai/lld/vector-store-inverted-index/` | advanced | advanced | advanced (ANN graph search, exact/approximate trade-offs, memory/recall) | Yes |

## Not checked

- Crawl counters (`h1_count`, `prev_next_links`, `level_badges_shown`) were not re-measured; no live page was fetched for this task. Duplicate `<h1>`s and ordering are confirmed through source instead.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The other GenAI pages are covered by P2-GENAI-01 through P2-GENAI-06.
