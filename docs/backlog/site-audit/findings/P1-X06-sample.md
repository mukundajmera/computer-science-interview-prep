# P1-X06

**Task ID:** P1-X06
**Round A:** Copilot CLI
**Round B:** AGY CLI (Gemini 4 Hydrogen medium)
**Date:** 2026-12-04
**Evidence:** orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Round A findings

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| P1-X06-F01 | `/quizzes/hld-concepts/` | P1 | P1-X06.extra.md reports 12 visible raw-Markdown lines at 1280 px, including "## Section 2: CAP and consistency (5)". The source uses Markdown headings as quiz section headings in quizzes/hld-concepts-quiz.md. | Re-render section headings as HTML headings and render the quiz through the normal quiz page component. |
| P1-X06-F02 | `/resources/study-plans/genai-deep-dive/` | P1 | P1-X06.extra.md reports five visible raw-Markdown lines at 1280 px, including "## My GenAI Deep Dive Progress" and week headings. The source is resources/study-plans/genai-deep-dive.md. | Determine whether progress-template headings belong in a code block or should be rendered normally; remove visible raw Markdown markers. |
| P1-X06-F03 | `/lld/payment-gateway-router/`, `/hld/ecommerce-backend/`, `/hld-concepts/kafka/`, `/theory/oop-principles/solid-principles/`, `/patterns/structural/composite/`, `/coding/`, `/coding/11-graphs/`, `/case-studies/github-copilot/`, `/genai/concepts/llmops-observability/`, `/resources/study-plans/genai-deep-dive/` | P1 | P1-X06.extra.md reports 2 h1 elements on SOLID, Composite, coding, graphs, GitHub Copilot, LLMOps, and study-plan pages; 8 on payment gateway; 9 on ecommerce; and 3 on Kafka. | Render one page-level h1 and demote concatenated document titles and section documents to h2 or lower. |
| P1-X06-F04 | `/lld/payment-gateway-router/` | P1 | P1-X06.extra.md reports one code element extending past the right edge at 390 px and no document-level sideways scrolling. | Move that code block into a local horizontal scroll box or reduce/format it for narrow viewports. |
| P1-X06-F05 | `/hld-concepts/kafka/` | P1 | P1-X06.extra.md reports three code elements extending past the right edge at 768 px and 390 px; document-level sideways scrolling is absent. | Give Kafka code blocks or tables an explicit local overflow box that remains inside the viewport. |
| P1-X06-F06 | `/hld/ecommerce-backend/` | P1 | P1-X06.extra.md reports 1 unrendered Mermaid block at 768 px and 390 px after 3 seconds, while 9 diagrams render at 1280 px and 8 render at narrower widths. | Reproduce and fix the responsive Mermaid lifecycle failure, and retain a readable source fallback on every viewport. |
| P1-X06-F07 | `/start-here/` | P1 | P1-X06.extra.md says /start-here/ has the same title and text as /start/. | Keep one canonical route or redirect /start-here/ with clear canonical metadata, rather than publishing duplicate content. |
| P1-X06-F08 | `/` and section/index pages | P2 | P1-X06.extra.md reports generic "System Design Prep" titles for home-adjacent and several index pages, including /coding/, /quizzes/, /flashcards/, /interview/, and reveal routes. | Give section, quiz, flashcard, interview, reveal, and home pages route-specific title tags and descriptions. |
| P1-X06-F09 | `/`, `/theory/`, `/patterns/`, `/lld/`, `/hld/`, `/hld-concepts/`, `/genai/`, `/coding/`, `/case-studies/`, `/quizzes/`, `/resources/`, `/flashcards/`, `/interview/` | P2 | P1-X06.extra.md reports visible "Auto-discovered" wording on home sidebar and cards. apps/portal/src/content/section-summaries.ts exposes "Auto-discovered" strings for section descriptions and summaries. | Replace implementation-oriented discovery wording with learner-facing section descriptions. |
| P1-X06-F10 | `/hld-concepts/kafka/` | P1 | apps/portal/src/content/registry.ts assigns HLD concepts the intermediate level by default. 03-hld-concepts/kafka/THEORY.md assumes Kafka internals, ISR, KRaft, quorum semantics, failure modes, and cluster sizing, so the rubric places it at advanced. | Reclassify Kafka as advanced and document the prerequisite chain in its metadata. |
| P1-X06-F11 | `/hld/ecommerce-backend/` | P1 | apps/portal/src/content/registry.ts does not list ecommerce-backend in the advanced HLD map, so it defaults to intermediate. 04-hld-projects/ecommerce-backend/PROBLEM.md provides 50 million DAU, 10 million orders/day, 50,000 peak orders/sec, consistency modes, and flash-sale failure scenarios. The rubric places this senior-level scale and failure analysis at advanced. | Add ecommerce-backend to the advanced HLD difficulty map. |
| P1-X06-F12 | Section ordering | P1 | apps/portal/src/content/loader.ts alphabetically sorts directories and Markdown files. apps/portal/src/components/content/PrevNext.tsx reads the resulting registry order. The level rubric requires prerequisite order, then level, then interview frequency, not alphabetical order. | Build a curated reading order for theory and pattern groups instead of directory/file sort order. |
| P1-X06-F13 | `/patterns/`, `/progress/`, `/case-studies/`, `/flashcards/lld-projects/`, `/coding/11-graphs/`, `/interview/genai-hld/llm-eval-benchmark-platform/` | P2 | P1-X06.extra.md reports static text counts of 67, 78, 73, 81, 150, and 115 words respectively. | Expand thin index or target pages with a purpose, prerequisites, learning path, examples or next actions. |

## Not checked

- Screenshots and screenshot file names. P1-X06.extra.md says no screenshots were taken.
- Visual overlap, clipping beyond the measured overflow cases, contrast, dark theme, and real phone devices.
- Slow-network behavior and 4G throttling. P1-X06.extra.md measured load events under 1 second in a same-origin iframe with warm-cache effects.
- Link validity and dead-link counts. P1-X06.md contains no per-page crawl facts; P1-X06.extra.md does not report dead links.
- Missing previous/next navigation at the rendered-page level. P1-X06.extra.md does not report navigation link counts or link targets.
- The live level badge for every page. P1-X06.extra.md has no level-badge column and P1-X06.md contains no level facts.
- A complete thin-page verdict for every 32-page sample. P1-X06.extra.md has word counts but no rubric-specific completeness measure.
- A complete toy-wording audit across every source page. The evidence pack and extra pack do not identify toy wording as a page-specific sample.
- Alphabetical or prerequisite-order defects in every section. The source sort implementation was verified, but a complete curated-order comparison was not performed.
- Mermaid visual appearance after rendering, aside from the measured raw-block fallback.

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-X06-F01 | CONFIRMED | `P1-X06.extra.md` reports 12 raw Markdown lines on `/quizzes/hld-concepts/`. Verified in `quizzes/hld-concepts-quiz.md` and `apps/portal/src/content/quiz-parser.ts` (lines 50-82: `sectionMatch`/`strictSectionMatch` lack `continue`, appending `## Section ...` lines to the preceding question's `qText`). |
| P1-X06-F02 | NOT REPRODUCIBLE | `resources/study-plans/genai-deep-dive.md` (lines 520-556) places `## My GenAI Deep Dive Progress` and `### Week 1...` inside an intentional ```` ```markdown ```` fenced code block meant as a copyable progress-tracker template, not leaked raw Markdown. |
| P1-X06-F03 | CONFIRMED | `P1-X06.extra.md` reports multiple `h1` elements on all 10 listed pages (9 on `/hld/ecommerce-backend/`, 8 on `/lld/payment-gateway-router/`, 3 on `/hld-concepts/kafka/`, and 2 on the other 7 pages). |
| P1-X06-F04 | CONFIRMED | `P1-X06.extra.md` reports 1 `code` element past the right edge at 390 px on `/lld/payment-gateway-router/` with no document-level sideways scrolling; `globals.css` lacks `overflow-wrap` on inline `.prose code`. |
| P1-X06-F05 | CONFIRMED | `P1-X06.extra.md` reports 3 `code` elements past the right edge at 768 px and 390 px on `/hld-concepts/kafka/`. Verified in `03-hld-concepts/kafka/THEORY.md` (lines 100-118: long unbroken inline JMX metric names) and `globals.css` (no `overflow-wrap` on inline `.prose code`). |
| P1-X06-F06 | CONFIRMED | `P1-X06.extra.md` reports 1 unrendered Mermaid block after 3 s at 768 px and 390 px on `/hld/ecommerce-backend/` (8 rendered, vs 9 rendered / 0 raw at 1280 px). `MermaidBlock.tsx` renders diagrams sequentially in an `await` loop, exceeding the 3 s window on this 14,627-word page. |
| P1-X06-F07 | CONFIRMED | `P1-X06.extra.md` reports identical title and 378-word text for `/start-here/` and `/start/`. Verified in `apps/portal/src/app/start-here/page.tsx` (client-side `router.replace("/start")` redirect). |
| P1-X06-F08 | CONFIRMED | `P1-X06.extra.md` reports the generic `"System Design Prep"` `<title>` from `apps/portal/src/app/layout.tsx` on index pages and `/quizzes/hld-concepts/`, `/flashcards/lld-projects/`, `/interview/genai-hld/...`, `/reveal/solution/...`. |
| P1-X06-F09 | CONFIRMED | `P1-X06.extra.md` reports `"Auto-discovered"` visible on the home sidebar/cards; verified in `apps/portal/src/content/section-summaries.ts` (lines 47-137, including fallback `summary: "Auto-discovered"`). |
| P1-X06-F10 | CONFIRMED | `apps/portal/src/content/registry.ts` (line 250) sets `difficulty: "intermediate"` for all `hldConcepts`, whereas `03-hld-concepts/kafka/THEORY.md` covers staff-depth internals, failure modes, and cluster sizing (`advanced` per `LEVEL-RUBRIC.md`). |
| P1-X06-F11 | CONFIRMED | `apps/portal/src/content/registry.ts` omits `ecommerce-backend` from `DIFFICULTY` (defaulting to `"intermediate"`), whereas `04-hld-projects/ecommerce-backend/PROBLEM.md` specifies 50M DAU, 50k peak orders/sec, and flash-sale failure scenarios (`advanced` per `LEVEL-RUBRIC.md`). |
| P1-X06-F12 | NOT REPRODUCIBLE | Not observed in Step 1 evidence (`P1-X06.extra.md` does not test section ordering, and `loader.ts` / `PrevNext.tsx` were not inspected in Step 1). |
| P1-X06-F13 | CONFIRMED | `P1-X06.extra.md` reports word counts of 67, 78, 73, 81, 150, and 115 words for the 6 listed pages. |

### Findings Round A Missed

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| P1-X06-B01 | `/theory/oop-principles/solid-principles/`, `/genai/concepts/llmops-observability/`, `/case-studies/github-copilot/` | P2 | `P1-X06.extra.md` reports mangled acronym/brand casing in `<title>` tags (`Solid Principles`, `Llmops Observability`, `Github Copilot`) from `slugToTitle`. | Add an acronym/brand override map in `slugToTitle` (e.g., `SOLID`, `LLMOps`, `GitHub`). |

### Level-proposal disagreements

None on the checked items (`P1-X06-F10` and `P1-X06-F11` both match `LEVEL-RUBRIC.md`).

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|

P0 rows re-checked: 0.
- none
