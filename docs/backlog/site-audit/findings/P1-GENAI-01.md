# P1-GENAI-01

- Round A: Copilot CLI
- Round B: AGY CLI (Gemini 4 Hydrogen medium)
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-GENAI-01-F01 | `/genai/` | 4 LEVEL | P1 | The evidence pack lists the page badge as `advanced`, but the page is a 226-word section index, not a lesson. It introduces sections and links rather than teaching a topic. The source is `06-genai-systems/README.md`, which describes entry points and prerequisites. | Remove the section-index badge or set it to `intermediate`, based on the rubric. |
| P1-GENAI-01-F02 | `/genai/` | 5 ORDER | P1 | The live card order begins Agents, Attention, DPO, Fine-Tuning, GenAI Design Patterns, Inference Serving, and LLM Evaluation. The registry builds this list from `listDirs("06-genai-systems/00-concepts")`, and `loader.ts` sorts directory names alphabetically. The section source gives a separate prerequisite-based 16-topic suggested order in `06-genai-systems/00-concepts/README.md`. | Replace alphabetical registry order with the documented prerequisite-based concept order, or update the index explicitly to a learner-facing order. |
| P1-GENAI-01-F03 | `/genai/` | 6 NAVIGATION | P2 | The evidence pack reports breadcrumb `True` and previous/next nav `False`. The index has no previous/next cards, although this is optional for an index; it does not provide a direct next GenAI concept from the page. | Add a clear next suggested lesson, or label this page as a section index if previous/next navigation is intentionally omitted. |
| P1-GENAI-01-F04 | `/genai/concepts/agents-mcp-memory/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Agents Mcp Memory` and `Agents, MCP, and Memory Architectures`. The source article begins with `# Agents, MCP, and Memory Architectures` in `06-genai-systems/00-concepts/agents-mcp-memory/README.md`, while the layout also renders the page title as h1. | Render the layout title and article title as one h1 so the page has one clear title. |
| P1-GENAI-01-F05 | `/genai/concepts/attention-variants-gqa-mqa/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Attention Variants Gqa Mqa` and `Concept: Attention Variants (MHA, MQA, GQA)`. The article source starts with `# Concept: Attention Variants (MHA, MQA, GQA)` in `06-genai-systems/00-concepts/attention-variants-gqa-mqa/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F06 | `/genai/concepts/dpo-preference-optimization/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Dpo Preference Optimization` and `Concept: Preference Alignment (RLHF, PPO, DPO)`. The article source starts with `# Concept: Preference Alignment (RLHF, PPO, DPO)` in `06-genai-systems/00-concepts/dpo-preference-optimization/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F07 | `/genai/concepts/fine-tuning-and-adaptation/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Fine Tuning And Adaptation` and `Fine-Tuning and Adaptation`. The article source starts with `# Fine-Tuning and Adaptation` in `06-genai-systems/00-concepts/fine-tuning-and-adaptation/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F08 | `/genai/concepts/genai-design-patterns/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Genai Design Patterns` and `GenAI Design Patterns`. The article source starts with `# GenAI Design Patterns` in `06-genai-systems/00-concepts/genai-design-patterns/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F09 | `/genai/concepts/inference-serving/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Inference Serving` and `Concept: LLM Inference Serving`. The article source starts with `# Concept: LLM Inference Serving` in `06-genai-systems/00-concepts/inference-serving/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F10 | `/genai/concepts/llm-evaluation/` | 1 RENDERS | P1 | The evidence pack reports two h1 elements: `Llm Evaluation` and `LLM Evaluation`. The article source starts with `# LLM Evaluation` in `06-genai-systems/00-concepts/llm-evaluation/README.md`. | Render one h1, and demote or remove the duplicate article title. |
| P1-GENAI-01-F11 | `/genai/concepts/genai-design-patterns/` | 4 LEVEL | P1 | The page is one catalog of RAG, agents, reasoning, safety, routing, human review, and feedback loops, with trade-offs and selection guidance, but it has no deep scale, failure, or concurrency analysis. This matches intermediate content in the rubric. The badge shown is `advanced` in the evidence pack. | Set this page to `intermediate`. |
| P1-GENAI-01-F12 | `/genai/concepts/inference-serving/` | 3 LINKS | P1 | The evidence pack identifies a GitHub link with text `Interview Q&A for this concept`. The source points that text to `INTERVIEW-QA.md` in `06-genai-systems/00-concepts/inference-serving/README.md`, and the static crawl records 1 GitHub link. | Add the interview Q&A inside the portal page or provide a working portal route; do not send this lesson to a GitHub source file. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/genai/` | advanced | intermediate | It is a section index for readers who already know classical HLD and introduces several GenAI areas; it does not teach a single advanced topic deeply. |
| `/genai/concepts/agents-mcp-memory/` | advanced | advanced | It combines autonomous agents, MCP security, durable execution, memory tiers, scale, observability, and multiple failure modes. |
| `/genai/concepts/attention-variants-gqa-mqa/` | advanced | advanced | It provides KV-cache calculations, batch and memory trade-offs, serving effects, and model conversion choices. |
| `/genai/concepts/dpo-preference-optimization/` | advanced | advanced | It explains RLHF and DPO math, training infrastructure, reward hacking, distribution shift, and production trade-offs. |
| `/genai/concepts/fine-tuning-and-adaptation/` | advanced | advanced | It covers memory math, LoRA and QLoRA, distributed training, catastrophic forgetting, serving economics, and failure mitigation. |
| `/genai/concepts/genai-design-patterns/` | advanced | intermediate | It combines patterns and trade-offs, but mainly catalogs definitions and selection guidance rather than scale, failure, concurrency, and senior-level system analysis. |
| `/genai/concepts/inference-serving/` | advanced | advanced | It covers memory-bandwidth bounds, KV-cache math, batching, parallelism, SLOs, disaggregation, hardware, and production failure modes. |
| `/genai/concepts/llm-evaluation/` | advanced | advanced | It combines offline and online evaluation, automated and human judging, production safety gates, metrics, drift, bias, and red-team thresholds. |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-GENAI-01-F01 | CONFIRMED | Evidence pack shows `level badge shown: advanced` on `/genai/`, and `apps/portal/src/content/registry.ts` hardcodes `difficulty: "advanced"` for all GenAI items. |
| P1-GENAI-01-F02 | CONFIRMED | `registry.ts` iterates `listDirs("06-genai-systems/00-concepts")` alphabetically rather than using the prerequisite order in `06-genai-systems/00-concepts/README.md`. |
| P1-GENAI-01-F03 | CONFIRMED | Evidence pack reports `breadcrumb: True; previous/next nav: False` on `/genai/`. |
| P1-GENAI-01-F04 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Agents Mcp Memory` and `Agents, MCP, and Memory Architectures`), with wrong acronym casing (`Mcp`). |
| P1-GENAI-01-F05 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Attention Variants Gqa Mqa` and `Concept: Attention Variants (MHA, MQA, GQA)`), with wrong acronym casing (`Gqa Mqa`). |
| P1-GENAI-01-F06 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Dpo Preference Optimization` and `Concept: Preference Alignment (RLHF, PPO, DPO)`), with wrong acronym casing (`Dpo`). |
| P1-GENAI-01-F07 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Fine Tuning And Adaptation` and `Fine-Tuning and Adaptation`). |
| P1-GENAI-01-F08 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Genai Design Patterns` and `GenAI Design Patterns`), with wrong casing (`Genai`). |
| P1-GENAI-01-F09 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Inference Serving` and `Concept: LLM Inference Serving`). |
| P1-GENAI-01-F10 | CONFIRMED | Evidence pack reports two `<h1>` elements (`Llm Evaluation` and `LLM Evaluation`), with wrong casing (`Llm`). |
| P1-GENAI-01-F11 | CONFIRMED | Evidence pack shows `advanced` on `/genai/concepts/genai-design-patterns/`, while content is an intermediate pattern catalog with trade-offs and selection guidance. |
| P1-GENAI-01-F12 | CONFIRMED | Evidence pack shows 1 GitHub link (`Interview Q&A for this concept`) on `/genai/concepts/inference-serving/`, pointing to `INTERVIEW-QA.md`. |

### Findings missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-GENAI-01-B01 | `/genai/concepts/agents-mcp-memory/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/agents-mcp-memory/INTERVIEW-QA.md` (156 lines) exists and is referenced in `README.md` line 390, but `registry.ts` only loads `README.md`, omitting the Interview Q&A from the portal page. | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B02 | `/genai/concepts/attention-variants-gqa-mqa/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/attention-variants-gqa-mqa/INTERVIEW-QA.md` (47 lines) exists in the repo but is omitted from the portal page (`registry.ts` only loads `README.md`). | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B03 | `/genai/concepts/dpo-preference-optimization/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/dpo-preference-optimization/INTERVIEW-QA.md` (46 lines) exists in the repo but is omitted from the portal page (`registry.ts` only loads `README.md`). | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B04 | `/genai/concepts/fine-tuning-and-adaptation/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/fine-tuning-and-adaptation/INTERVIEW-QA.md` (49 lines) exists in the repo but is omitted from the portal page (`registry.ts` only loads `README.md`). | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B05 | `/genai/concepts/genai-design-patterns/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/genai-design-patterns/INTERVIEW-QA.md` (43 lines) exists in the repo but is omitted from the portal page (`registry.ts` only loads `README.md`). | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B06 | `/genai/concepts/llm-evaluation/` | 2 COMPLETE | P1 | `06-genai-systems/00-concepts/llm-evaluation/INTERVIEW-QA.md` (49 lines) exists in the repo but is omitted from the portal page (`registry.ts` only loads `README.md`). | Render `INTERVIEW-QA.md` on the portal concept page or add a working portal route/tab for it. |
| P1-GENAI-01-B07 | `/genai/` | 2 COMPLETE | P2 | Section-level guides in `06-genai-systems/` (`GENAI-SD-FRAMEWORK.md`, `CLASSIC-VS-GENAI.md`, `PITFALLS.md`) are not listed or linked on `/genai/` (`apps/portal/src/app/genai/page.tsx` only renders Concepts, LLD Components, and HLD Systems). | Surface the section-level framework, comparison, and pitfalls guides on `/genai/`. |
| P1-GENAI-01-B08 | `/genai/concepts/llm-evaluation/` | 3 LINKS | P2 | `06-genai-systems/00-concepts/llm-evaluation/README.md` lines 338-340 link to parent directories (`../../01-llm-lld-projects/` and `../../02-llm-hld-projects/`) instead of specific target projects. | Point each "See Also" link to its specific project page rather than the parent directory. |
| P1-GENAI-01-B09 | `/genai/concepts/fine-tuning-and-adaptation/` | 5 ORDER | P1 | Missing from `06-genai-systems/00-concepts/README.md` Concept Index and Suggested Learning Order (despite `<!-- Register in concepts README. -->` on line 1), and placed #4 alphabetically before `Prompting, Tools & Agents` and `RAG Architecture`. | Register `fine-tuning-and-adaptation` in `06-genai-systems/00-concepts/README.md` and order it after `RAG Architecture` and `Prompting, Tools & Agents`. |
| P1-GENAI-01-B10 | `/genai/concepts/inference-serving/` | 5 ORDER | P1 | Missing from `06-genai-systems/00-concepts/README.md` Concept Index and Suggested Learning Order, and placed #6 alphabetically before `Streaming & KV-Cache` and `Token Economics`. | Register `inference-serving` in `06-genai-systems/00-concepts/README.md` and order it after `Streaming & KV-Cache`, `Attention Variants`, and `Token Cost & Latency`. |
| P1-GENAI-01-B11 | `/genai/concepts/attention-variants-gqa-mqa/` | 4 LEVEL | P1 | Labeled `advanced` on the site, but its own frontmatter specifies `difficulty: 2` and content focuses on one design axis (K/V head sharing) with a single worked example and trade-off table, fitting `intermediate` under `LEVEL-RUBRIC.md`. | Set this page to `intermediate`. |
| P1-GENAI-01-B12 | `/genai/concepts/llm-evaluation/` | 4 LEVEL | P1 | Labeled `advanced` on the site, but defines evaluation concepts, judge pitfalls, and golden sets with standard interview trade-offs rather than distributed-systems concurrency or scaling depth, fitting `intermediate` under `LEVEL-RUBRIC.md`. | Set this page to `intermediate`. |

### Level-proposal disagreements

- `/genai/concepts/attention-variants-gqa-mqa/`: Round A proposes `advanced`; Round B proposes `intermediate` (matches the file's own `difficulty: 2` frontmatter; covers one design axis—K/V head sharing—with a single worked memory example and trade-off table rather than multi-system concurrency or production failure modes).
- `/genai/concepts/llm-evaluation/`: Round A proposes `advanced`; Round B proposes `intermediate` (defines evaluation concepts, judge bias mitigations, and golden sets with standard interview trade-offs, fitting `intermediate` under `LEVEL-RUBRIC.md`).

## Not checked

- Desktop and mobile visual layout, responsive overflow, and whether the h1/title duplication looks visually acceptable were not reached with the static evidence.
- Mermaid rendering, diagram labels, diagram legibility, and diagram layout were not checked because the evidence pack records Mermaid code but explicitly does not provide client-rendered diagrams.
- Client-side rendering, search, local storage, mobile navigation, and browser interactions were not observed.
- External link targets and browser-only behavior were not checked; the evidence reports no dead or failing links.
- Content completeness was not checked through a browser; findings use article word counts and source Markdown, and long content may still have browser rendering issues.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/genai/` | 200 | 1 / 1 | 226 / 226 | matches crawl |
| `/genai/concepts/attention-variants-gqa-mqa/` | 200 | 2 / 2 | 1492 / 1492 | matches crawl |
| `/genai/concepts/fine-tuning-and-adaptation/` | 200 | 2 / 2 | 4491 / 4491 | matches crawl |

P0 rows re-checked: 0.
- none
