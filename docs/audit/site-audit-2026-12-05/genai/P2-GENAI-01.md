# P2-GENAI-01 Findings

- Task ID: P2-GENAI-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-01.md`
- Live site reachable: yes. Fetched `/genai/` and `/genai/concepts/inference-serving/` on 2026-12-06; both corroborate the source findings (generic `System Design Prep` title, 53 cards all badged `advanced`, acronym mis-casing, literal `$...$` math). All other evidence is from `main` source (commit 4fd63a26). Crawl counters such as `words_in_main` and `h1_count` were not re-measured with a browser; the fetch returns Markdown, so rendered-HTML counts come from the Phase 1 crawl and the underlying mechanism was confirmed in source.

## Finding check

Verdict tally: 46 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 46 findings in all. Four Phase 1 word counts could not be reproduced exactly (F20, F30, F37, F42); see those rows.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-01-F01 | CONFIRMED | `apps/portal/src/app/genai/page.tsx:1-29` exports no `metadata`; the fallback is `title: SITE_TITLE` in `apps/portal/src/app/layout.tsx:22`. Live fetch of `/genai/` shows the title `System Design Prep`. |
| P1-GENAI-01-F02 | CONFIRMED | `page.tsx:9-27` renders a `PageHeader` plus three `ContentList` grids and nothing else. The section guides exist at `06-genai-systems/README.md:63-67` (`GENAI-SD-FRAMEWORK.md`, `CLASSIC-VS-GENAI.md`, `PITFALLS.md`) and the 16-item suggested learning order at `06-genai-systems/00-concepts/README.md:30-47`. `words_in_main: 226` not re-measured. |
| P1-GENAI-01-F03 | CONFIRMED | `apps/portal/src/content/registry.ts:304,320,340` hardcode `difficulty: "advanced"` for genai concepts, LLD and HLD. The badge count 53 reproduces exactly: 20 concept dirs + 17 LLD dirs + 16 HLD dirs = 53, and the live `/genai/` fetch shows 20 + 17 + 16 cards all badged `advanced`. |
| P1-GENAI-01-F04 | CONFIRMED | `registry.ts:296` iterates `listDirs("06-genai-systems/00-concepts")`; `apps/portal/src/content/loader.ts:86` sorts directory names alphabetically. The live Concepts list is alphabetical (`agents-mcp-memory` first, then `attention-variants-gqa-mqa`, `dpo-preference-optimization`, ...), contradicting the learning order at `00-concepts/README.md:32-47`. |
| P1-GENAI-01-F05 | CONFIRMED | `apps/portal/src/components/layout/Breadcrumb.tsx:20` renders `slugToTitle(seg)`, so the segment shows as `Genai`. No prev/next or "start here" link on the index page (`page.tsx:9-27` has none). Crawl fields `prev_next_links: []`, `has_previous: false`, `has_next: false` not re-measured. |
| P1-GENAI-01-F06 | CONFIRMED | `registry.ts:302` sets `title: slugToTitle(concept)`; `slugToTitle` at `apps/portal/src/lib/utils.ts:2-7` only capitalizes words. Live `/genai/` shows `Agents Mcp Memory`, `Attention Variants Gqa Mqa`, `Dpo Preference Optimization`, `Genai Design Patterns`, `Llm Evaluation`. |
| P1-GENAI-01-F07 | CONFIRMED | `apps/portal/src/components/content/ContentArticlePage.tsx:66` renders `<h1>{title}</h1>` (`Agents Mcp Memory`) and `06-genai-systems/00-concepts/agents-mcp-memory/README.md:1` is `# Agents, MCP, and Memory Architectures`, so two `<h1>`s render. |
| P1-GENAI-01-F08 | CONFIRMED | `apps/portal/src/app/genai/concepts/[concept]/page.tsx:46-66` loads only `README.md` and renders a single section. `agents-mcp-memory/INTERVIEW-QA.md` measures 156 lines / 1,614 words; README 5,854 words; module total 7,468 words matches Phase 1 exactly. `README.md:390` points readers at `INTERVIEW-QA.md`. |
| P1-GENAI-01-F09 | CONFIRMED | `agents-mcp-memory/README.md:440-441` links `../../diagrams/agent_loop.mmd` and `../../diagrams/gen_pat_agent.mmd`; both files exist in `06-genai-systems/diagrams/`. `apps/portal/src/content/resource-links.ts:281-308` has no `diagrams` branch in the `06-genai-systems` block, so both fall through to `return "/genai"` (line 307). |
| P1-GENAI-01-F10 | CONFIRMED | `agents-mcp-memory` is absent from the concept index (`00-concepts/README.md:11-26`) and the learning order (`32-47`). Alphabetically it sorts 1st of the 20 concept dirs, so it leads the Concepts list. |
| P1-GENAI-01-F11 | CONFIRMED | `agents-mcp-memory/README.md:167-385` repeats A2A, capability access, prompt injection and evals in "Extended Topic Dive" sections already covered earlier; `### Conclusion` sits at line 386 before `## Architecture Diagrams` at 392. |
| P1-GENAI-01-F12 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 (`ContentArticlePage.tsx:66`) plus `attention-variants-gqa-mqa/README.md:8` `# Concept: Attention Variants (MHA, MQA, GQA)`; `Gqa Mqa` mis-casing from `slugToTitle`. |
| P1-GENAI-01-F13 | CONFIRMED | `attention-variants-gqa-mqa/README.md` has inline `$...$` math at lines 18, 26, 29, 34, 37, 47, 53, 54, 55, 56, 66 (Phase 1 cited 18, 26, 29, 34-35, 47, 53-56, 66; line 37 is one more occurrence). `apps/portal/src/content/loader.ts:181-196` configures no math plugin, so the delimiters render literally. |
| P1-GENAI-01-F14 | CONFIRMED | `attention-variants-gqa-mqa/INTERVIEW-QA.md` measures 47 lines / 1,015 words, matching Phase 1; module total 2,558 = 1,543 + 1,015 matches. Omitted by `page.tsx:46-66` with no link. |
| P1-GENAI-01-F15 | CONFIRMED | `attention-variants-gqa-mqa/README.md:142-143` links `../../diagrams/kv_cache_flow.mmd` and `../../diagrams/kv_cache_paged.mmd`; both exist; both rewrite to `/genai` via `resource-links.ts:307`. |
| P1-GENAI-01-F16 | CONFIRMED | Badge shows `advanced` (hardcoded, F03) while `attention-variants-gqa-mqa/README.md:3` frontmatter sets `difficulty: 2`. Level proposal assessed in the level table. |
| P1-GENAI-01-F17 | CONFIRMED | `attention-variants-gqa-mqa` sorts 2nd alphabetically. In the learning order, `Streaming & KV-Cache` is #10 (`00-concepts/README.md:42`) and `Attention Variants` is #15 (line 45), so it sits before its prerequisite. Crawl prev/next text not re-measured. |
| P1-GENAI-01-F18 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 plus `dpo-preference-optimization/README.md:8` `# Concept: Preference Alignment (RLHF, PPO, DPO)`; `Dpo` mis-casing from `slugToTitle`. |
| P1-GENAI-01-F19 | CONFIRMED | `dpo-preference-optimization/README.md` has raw LaTeX at lines 18, 20, 28, 31, 54, 55 as cited (`$x$`, `$y_w$`, `$y_l$`, `$r(x, y)$`, `$\pi$`, `$\pi_{ref}$`); no math plugin in `loader.ts:181-196`. Line 126 also contains `~$20`, but that is a price, not math, and is not in Phase 1's list. |
| P1-GENAI-01-F20 | CONFIRMED | `dpo-preference-optimization/INTERVIEW-QA.md` measures 46 lines / 1,018 words (Phase 1 says 1,019, off by one) and the module totals 2,702 words against Phase 1's 2,705 (off by 3). Counts not reproduced exactly; the omission mechanism (`page.tsx:46-66`, no link) is confirmed. |
| P1-GENAI-01-F21 | CONFIRMED | `dpo-preference-optimization` sorts 3rd alphabetically. In the learning order `Preference Alignment` is #16 (`00-concepts/README.md:48`), after `Model Adaptation & LoRA` (#13); the README cross-links those prerequisites at lines 138-140. Crawl prev/next text not re-measured. |
| P1-GENAI-01-F22 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 plus `fine-tuning-and-adaptation/README.md:2` `# Fine-Tuning and Adaptation` (line 1 is the HTML comment from F27). |
| P1-GENAI-01-F23 | CONFIRMED | `fine-tuning-and-adaptation/README.md:186-188` (`## Advanced Implementation Details`) and `237-239` (`## Detailed Case Studies in Fine-Tuning`) each go straight into an H3 with no intro sentence. |
| P1-GENAI-01-F24 | CONFIRMED | `fine-tuning-and-adaptation/INTERVIEW-QA.md` measures 49 lines / 961 words, matching Phase 1; module total 5,551 = 4,590 + 961 matches. Omitted by `page.tsx:46-66` with no link. |
| P1-GENAI-01-F25 | CONFIRMED | `fine-tuning-and-adaptation/README.md` duplicates 5 topics: `## Catastrophic Forgetting` (102) / `## Deep Dive into Catastrophic Forgetting` (130), `## Data Curation` (94) / `## Comprehensive Guide to Data Curation for LLM Adaptation` (144), `## Adapter Serving and Multi-Tenant LoRA` (110) / `## Adapter Serving Architecture in Detail` (158), `## Knowledge Distillation` (88) / `## The Nuances of Knowledge Distillation` (174), and Evaluation as `### Evaluation of Fine-Tuned Models` (217) / `## Evaluating Fine-Tuned Models: Beyond Perplexity` (264). `## Conclusion` is at 257 with 3 more sections after it (264, 281, 291). The TOC (4-17) lists 13 entries against 22 `##` headings, so 9 headings are omitted, matching Phase 1's count. |
| P1-GENAI-01-F26 | CONFIRMED | `fine-tuning-and-adaptation/README.md:342-343` links `../../diagrams/lora_arch.mmd` and `../../diagrams/lora_serve.mmd`; both exist; both rewrite to `/genai` via `resource-links.ts:307`. |
| P1-GENAI-01-F27 | CONFIRMED | `fine-tuning-and-adaptation/README.md:1` still carries `<!-- Register in concepts README. -->`; the dir is absent from the index (`00-concepts/README.md:11-26`) and learning order (`32-47`). Alphabetically it sorts 4th, before `rag-architecture` and `prompting-tools-agents`. |
| P1-GENAI-01-F28 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 plus `genai-design-patterns/README.md:1` `# GenAI Design Patterns`; `Genai` mis-casing from `slugToTitle`. |
| P1-GENAI-01-F29 | CONFIRMED | `genai-design-patterns/README.md:23-25`: `## 🏗️ Pattern Catalog` goes straight into `### 1. RAG Pattern` with no intro sentence. |
| P1-GENAI-01-F30 | CONFIRMED | `genai-design-patterns/INTERVIEW-QA.md` measures 43 lines / 1,193 words (Phase 1 says 1,201) and the module totals 2,968 words against Phase 1's 3,480. Counts not reproduced; the omission mechanism (`page.tsx:46-66`, no link) is confirmed. |
| P1-GENAI-01-F31 | CONFIRMED | `genai-design-patterns/README.md:386-387` links `../../diagrams/gen_pat_agent.mmd` and `../../diagrams/gen_pat_rag.mmd`; both exist; both rewrite to `/genai` via `resource-links.ts:307`. |
| P1-GENAI-01-F32 | CONFIRMED | `genai-design-patterns/README.md` is a 7-pattern catalog (`### 1.` through `### 7.`) whose See Also section (~lines 351-360) links out to deep dives (`rag-architecture`, `prompting-tools-agents`, `safety-governance`, `model-routing-orchestration`, `llm-evaluation`, `vector-databases`, `token-cost-latency`). Level proposal assessed in the level table. |
| P1-GENAI-01-F33 | CONFIRMED | `genai-design-patterns` sorts 5th alphabetically. In the learning order it is #12 (`00-concepts/README.md:44`), after the foundational concepts it references. Crawl prev/next text not re-measured. |
| P1-GENAI-01-F34 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 plus `inference-serving/README.md:1` `# Concept: LLM Inference Serving`. |
| P1-GENAI-01-F35 | CONFIRMED | `inference-serving/README.md:103,105` contain literal control characters: a byte-level read finds 7 `\t`, 2 `\f` and 1 `\a` across the two lines, rendering `imes`, `rac`, `ext`, `pprox` where `\times`, `\frac`, `\text`, `\approx` were meant. Unrendered `$...$` at lines 37-40, 97-105, 254, 266-270 as cited (plus 90-91); no math plugin in `loader.ts:181-196`. The live page fetch shows literal `$L$`, `$H_{kv}$`, `$D$`, `$b$` in the KV-cache section. |
| P1-GENAI-01-F36 | CONFIRMED | `inference-serving/README.md:232-234`: `## Trade-off Tables` goes straight into `### Tensor Parallelism vs Pipeline Parallelism`. |
| P1-GENAI-01-F37 | CONFIRMED | `inference-serving/INTERVIEW-QA.md` measures 304 lines (matching) and holds 68 `## ` Q&A headings (matching); word count is 5,430 against Phase 1's 5,431, and the module totals 9,643 against 9,656. Counts not reproduced exactly; the omission mechanism (`page.tsx:46-66`, no link) is confirmed. |
| P1-GENAI-01-F38 | CONFIRMED | `inference-serving/README.md:436` links `INTERVIEW-QA.md` relatively. `resourceRouteForMarkdown` returns null for it (`resource-links.ts:281-308`: 4 segments, fourth is not `README`), so `rewritePortalHref` falls back to `githubSourceHref` (`resource-links.ts:400-403`); the crawl recorded the resulting GitHub URL. The 4 `.mmd` links at `README.md:429-432` rewrite to `/genai` via line 307. |
| P1-GENAI-01-F39 | CONFIRMED | `inference-serving` is absent from the concept index (`00-concepts/README.md:11-26`) and the learning order (`32-47`); alphabetically it sorts 6th, before `streaming-kv-cache` (#10) and `token-cost-latency` (#11). |
| P1-GENAI-01-F40 | CONFIRMED | Same duplicate-`<h1>` mechanism as F07 plus `llm-evaluation/README.md:1` `# LLM Evaluation`; `Llm` mis-casing from `slugToTitle`. |
| P1-GENAI-01-F41 | CONFIRMED | `llm-evaluation/README.md:21-23` (`## Core Ideas`), `218-220` (`## How it works`) and `300-302` (`## Real-world examples`) each go straight into an H3 with no intro sentence. |
| P1-GENAI-01-F42 | CONFIRMED | `llm-evaluation/INTERVIEW-QA.md` measures 49 lines (matching) / 1,291 words (Phase 1 says 1,295); the module totals 3,217 words against Phase 1's 3,552. Counts not reproduced; the omission mechanism (`page.tsx:46-66`, no link) is confirmed. |
| P1-GENAI-01-F43 | CONFIRMED | `llm-evaluation/README.md:338-340` links `[Evaluation Harness (LLD)](../../01-llm-lld-projects/)` and two HLD links to `../../02-llm-hld-projects/`; the `06-genai-systems` branches in `resource-links.ts` return `/genai` when no project segment follows (`!third || isSectionDoc(third)`), so all three rewrite to `/genai`. The 3 `.mmd` links at lines 367-369 rewrite to `/genai` via line 307. |
| P1-GENAI-01-F44 | CONFIRMED | Badge shows `advanced` (hardcoded, F03). Level proposal assessed in the level table. |
| P1-GENAI-01-F45 | CONFIRMED | `llm-evaluation` sorts 7th alphabetically, before its prerequisites `rag-architecture` (14th) and `safety-governance` (18th), while the curated learning order places it #5 (`00-concepts/README.md:37`), after them; `safety-governance` is linked at `llm-evaluation/README.md:342`. Crawl prev/next text not re-measured. |
| P1-GENAI-01-F46 | CONFIRMED | `apps/portal/src/content/route-manifest.ts:160-188` (`addGroupingRoutes`) registers only theory topic areas and pattern categories, never `/genai/concepts`, so `Breadcrumb.tsx` (`isRoute: knownRoutes.has(href)`, lines 16-25) renders `Concepts` as unlinked plain text, and `slugToTitle("genai")` (line 20) renders `Genai`. `PrevNext` order follows the alphabetical registry lists (F04). |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-GENAI-01-N01 | `/genai/` | 5 ORDER | P1 | `llmops-observability` is a 20th concept dir with a README (it renders in the live Concepts list) but is absent from the concept index (`06-genai-systems/00-concepts/README.md:11-26`) and the suggested learning order (`32-47`), the same defect Phase 1 recorded for `agents-mcp-memory` (F10), `fine-tuning-and-adaptation` (F27) and `inference-serving` (F39). Its own page is outside this task's scope (covered by P2-GENAI-02 through P2-GENAI-07). | Register `llmops-observability` in `06-genai-systems/00-concepts/README.md` when its position in the learning order is decided. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-01-F03 | `/genai/` | P1 | `apps/portal/src/content/registry.ts` (per-unit difficulty) |
| P1-GENAI-01-F04, F17, F21, F33, F45 | `/genai/` + 4 concept pages | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order) |
| P1-GENAI-01-F07, F12, F18, F22, F28, F34, F40 | 7 concept pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) and acronym casing via `registry.ts` / `utils.ts` |
| P1-GENAI-01-F08, F14, F20, F24, F30, F37, F42 | 7 concept pages | P1 | `apps/portal/src/app/genai/concepts/[concept]/page.tsx` (render `INTERVIEW-QA.md`) |
| P1-GENAI-01-F09, F15, F26, F31, F38, F43 | 6 concept pages | P1 | `apps/portal/src/content/resource-links.ts` (`.mmd` and parent-folder resolution); F38 also `[concept]/page.tsx` |
| P1-GENAI-01-F10, F27, F39, P2-GENAI-01-N01 | 4 concept pages | P1 | `06-genai-systems/00-concepts/README.md` (register the 4 missing concepts) |
| P1-GENAI-01-F13, F19 | 2 concept pages | P1 | `apps/portal/src/content/loader.ts` (math plugin) or the READMEs (plain math) |
| P1-GENAI-01-F35 | `/genai/concepts/inference-serving/` | P0 | `06-genai-systems/00-concepts/inference-serving/README.md` (control characters) and `loader.ts` (math) |
| P1-GENAI-01-F16, F32, F44 | 3 concept pages | P1 | `apps/portal/src/content/registry.ts` (per-unit difficulty) |
| P1-GENAI-01-F25 | `/genai/concepts/fine-tuning-and-adaptation/` | P1 | `06-genai-systems/00-concepts/fine-tuning-and-adaptation/README.md` (deduplicate, move Conclusion, sync TOC) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/` | advanced | intermediate | intermediate (index page; teaches nothing deeply itself) | Yes |
| `/genai/concepts/agents-mcp-memory/` | advanced | advanced | advanced (assumes RAG, sagas/consensus, security/evals) | Yes |
| `/genai/concepts/attention-variants-gqa-mqa/` | advanced | intermediate | intermediate (matches its own `difficulty: 2` frontmatter at `README.md:3`) | Yes |
| `/genai/concepts/dpo-preference-optimization/` | advanced | advanced | advanced (matches `difficulty: 3` frontmatter; KL divergence and DPO loss math) | Yes |
| `/genai/concepts/fine-tuning-and-adaptation/` | advanced | advanced | advanced (memory math, DP/TP/PP/ZeRO, multi-tenant serving) | Yes |
| `/genai/concepts/genai-design-patterns/` | advanced | intermediate | intermediate (7-pattern catalog that defers depth to linked deep dives) | Yes |
| `/genai/concepts/inference-serving/` | advanced | advanced | advanced (memory-bandwidth bounds, 70B concurrency math, TP/PP/EP) | Yes |
| `/genai/concepts/llm-evaluation/` | advanced | intermediate | intermediate (standard offline/online eval and judge-bias trade-offs, no scale math) | Yes |

## Not checked

- Crawl counters (`words_in_main`, `h1_count`, `prev_next_links`, `level_badge_count`) were not re-measured with a browser; the two live fetches return Markdown. Duplicate `<h1>`s and prev/next text are confirmed through the source mechanism instead.
- Word counts that did not reproduce exactly (F20, F30, F37, F42) are noted in their rows; the omission mechanism behind each is confirmed.
- Interactive client-side behaviors (theme toggle, `MarkCompleteButton` persistence, `SearchBox`, mobile nav drawer, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and label overlap inside rendered Mermaid SVGs and dark-mode styling were not inspected.
- The external GitHub target of the `inference-serving` INTERVIEW-QA link (F38) was not re-fetched; Phase 1's crawl recorded `broken_or_blocked_links: []` for it.
- The remaining 13 GenAI concept pages, the LLD projects and the HLD projects are covered by P2-GENAI-02 through P2-GENAI-07.
