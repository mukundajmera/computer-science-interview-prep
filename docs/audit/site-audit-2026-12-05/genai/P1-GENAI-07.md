# P1-GENAI-07

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-07.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-GENAI-07-F01 | All six listed pages | 1 | P1 | Evidence `h1_count: 4` for each page; e.g. Semantic Embedding Cache has `h1: ["Semantic Embedding Cache", "Problem: Semantic Embedding Cache#", "Design: Semantic Embedding Cache#", "Approach: Semantic Embedding Cache#"]`. `ContentArticlePage.tsx:65-67` adds the page-title `<h1>` while Markdown is rendered via `MarkdownRenderer.tsx` without heading-level adjustment. | Keep one page-level H1 and demote each source document's top-level heading when combining the Problem, Design, and Approach documents (or otherwise ensure a single meaningful H1 and logical heading hierarchy). |
| P1-GENAI-07-F02 | All six listed pages | 5 | P1 | Evidence neighbor sequence runs `Safety Filter Policy Engine → Semantic Embedding Cache → Speculative Decoding Cache → Streaming Token Aggregator → Token Streaming Server → Tool Router → Vector Store Inverted Index`; e.g. each record's `prev_next_links` shows this sequence. `registry.ts:312-321` iterates the LLD folders, and `loader.ts:82-86` sorts directory names alphabetically. | Replace alphabetical directory order with an explicit, prerequisite-led reading order. For this subset, consider Tool Router before the domain-specific cache/vector and streaming projects, and place speculative decoding after relevant inference foundations; state prerequisites or skip guidance where helpful. |
| P1-GENAI-07-F03 | `/genai/lld/tool-router/` | 4 | P1 | Evidence shows `level_badges_shown: ["advanced"]`. `tool-router/PROBLEM.md:31-35` constrains handlers to synchronous callables and basic schema types; `tool-router/APPROACH.md:192-215` treats v1/v2/v3 progression as staged extensions, with concurrency in later versions. The core is a standard registry/schema-validation/middleware LLD problem rather than a senior-scale design. | Change the level to intermediate; retain advanced as an optional follow-up only if a distinct senior-scale/concurrent extension is added. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/genai/lld/semantic-embedding-cache/` | advanced | advanced | Combines semantic similarity search, eviction/TTL, and tenant isolation; the source discusses linear-scan scaling limits and failure/trade-offs. |
| `/genai/lld/speculative-decoding-cache/` | advanced | advanced | Assumes LLM inference/KV-cache concepts and covers distribution-preserving verification, rejection/resampling, and speed/VRAM trade-offs. |
| `/genai/lld/streaming-token-aggregator/` | advanced | advanced | Requires producer-consumer concurrency reasoning and compares bounded-buffer backpressure behavior and failure trade-offs. |
| `/genai/lld/token-streaming-server/` | advanced | advanced | Combines async generation, SSE, cancellation, privacy boundaries, and backpressure/failure handling. |
| `/genai/lld/tool-router/` | advanced | intermediate | Core is synchronous tool registration, schema validation, middleware, and structured errors; concurrency/scaling are staged extensions rather than core requirements. |
| `/genai/lld/vector-store-inverted-index/` | advanced | advanced | Requires vector similarity and ANN graph-search concepts, compares exact/approximate retrieval, and discusses memory/recall/filtering trade-offs. |

## Not checked

Round B's independent repeat of checks 1–7 and Round C's sample verification are pending. This report uses the supplied 2026-12-05 rendered crawl as the live-page observation; no new live crawl was run. The supplied evidence records all six pages as HTTP 200, no load or console errors, no raw Markdown, no unrendered Mermaid, no document-level overflow, and no broken or blocked links. Its `headings_with_no_body` entries are parent headings with substantive nested sections in the source, not empty lesson sections.
