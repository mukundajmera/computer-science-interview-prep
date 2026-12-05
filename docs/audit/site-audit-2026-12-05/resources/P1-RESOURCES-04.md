# P1-RESOURCES-04

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-RESOURCES-04-F01 | All study-plan details and `/resources/templates/behavioral-story-template/` (9 detail pages; not `/resources/templates/`) | 1 | P1 | Evidence JSON: each listed page has `h1_count: 2`; e.g. `/resources/study-plans/1-month-plan/` has `h1: ["1 Month Plan", "📚 1-Month Deep Dive Study Plan"]`. The resource detail route adds an `<h1>` before rendering the source Markdown (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-51`); each source starts with its own `#` heading (e.g. `resources/study-plans/1-month-plan.md:1`). | Render the source's first heading as non-H1 or omit the route-level title heading so each detail page has one H1. |
| P1-RESOURCES-04-F02 | All 10 listed pages | 1 | P1 | Evidence JSON: `title_tag: "System Design Prep"` on every page record. The root layout sets only the site-wide default title (`apps/portal/src/app/layout.tsx:20-24`); resource routes do not provide page-specific metadata (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:26-51`). | Generate descriptive per-page document titles, retaining the site name as a suffix. |
| P1-RESOURCES-04-F03 | `/resources/study-plans/system-design-in-a-hurry/` | 2 | P1 | Evidence JSON: `words_in_main: 69`, `github_link_samples: ["Technology Selection Guide -> https://github.com/mukundajmera/computer-science-interview-prep/blob/main/03-hld-concepts/TECHNOLOGY-SELECTION.md"]`. Source contains only four topic bullets and two quick-start links (`resources/study-plans/system-design-in-a-hurry.md:5-13`), with no timed schedule or practice plan. | Expand it into a usable crash plan with sequence, time estimates, and practice tasks, or clearly relabel it as a brief link hub and connect it to the study-plan index. |
| P1-RESOURCES-04-F04 | All 10 listed pages | 4 | P1 | Evidence JSON: every page has `level_badge_count: 0`; task page inventory lists `Level now: -` for each. | Assign and display the level shown in the Level proposals table; add a short prerequisite note where useful. |
| P1-RESOURCES-04-F05 | All eight `/resources/study-plans/*/` pages | 5 | P1 | `apps/portal/src/content/resources.ts:82-99` obtains entries from `listMarkdownFiles`; `apps/portal/src/content/loader.ts:90-100` sorts filenames alphabetically. Thus the portal order differs from the deliberate learner sequence in `resources/study-plans/README.md:9-17` (for example, 1-Month precedes 1-Week, while Topic-Based follows the GenAI tracks instead of appearing before them as in the curated index). | Preserve the curated ordering from the study-plans README (or define an explicit learner order) in the portal list. |
| P1-RESOURCES-04-F06 | `/resources/study-plans/system-design-in-a-hurry/` | 5 | P1 | The study-plan index enumerates seven plans but omits this page (`resources/study-plans/README.md:9-17`); it is nevertheless auto-discovered from Markdown files (`apps/portal/src/content/resources.ts:79-99`). | Add it to the index and place it relative to the crash/interview-in-a-hurry options, or intentionally exclude it from learner-facing plan listings. |
| P1-RESOURCES-04-F07 | All 10 listed pages | 6 | P1 | Evidence JSON: all page records have `prev_next_links: []`, `has_previous: false`, and `has_next: false`. Breadcrumbs are present (`breadcrumb: true`), but the detail route renders Markdown without article navigation (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-51`). | Add category-aware previous/next links for resource details (and clear section links for category landing pages); keep the breadcrumb for return to the section. |
| P1-RESOURCES-04-F08 | `/resources/study-plans/60-day-plan/` | 1 | P2 | Evidence JSON: `overflow_390px: {"docScroll": false, "wide": 17}`; desktop is `overflow_1280px: {"docScroll": false, "wide": 0}`. | Find the element extending 17 px beyond the mobile viewport and make it wrap or scroll locally. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/study-plans/1-month-plan/` | - | Intermediate | Combines foundations, patterns, LLD and HLD interview practice across a month. |
| `/resources/study-plans/1-week-plan/` | - | Intermediate | Compressed schedule assumes interview-prep context and combines multiple design topics and timed practice. |
| `/resources/study-plans/60-day-plan/` | - | Intermediate | Progresses through fundamentals, LLD, distributed systems, HLD and GenAI; broader than one introductory topic. |
| `/resources/study-plans/90-day-plan/` | - | Advanced | Explicitly targets Staff+ and covers consensus, storage internals, transactions, scale and architecture defense. |
| `/resources/study-plans/genai-crash-track/` | - | Intermediate | Applies several GenAI concepts and LLD/HLD patterns in interview-style designs, with classical system-design knowledge assumed. |
| `/resources/study-plans/genai-deep-dive/` | - | Advanced | Combines GenAI concepts, LLD, HLD, safety and evaluation with multiple prerequisites and alternatives. |
| `/resources/study-plans/system-design-in-a-hurry/` | - | Intermediate | Assumes system-design context and points to technology and pattern selection material; the current page is too brief to support a beginner label. |
| `/resources/study-plans/topic-based-plan/` | - | Intermediate | Requires selecting among multiple topic paths and applying existing knowledge to target gaps. |
| `/resources/templates/` | - | Beginner | A catalog of templates with descriptions and links; no topic prerequisites are needed to browse it. |
| `/resources/templates/behavioral-story-template/` | - | Intermediate | The worksheet combines story selection, signal mapping, CARL drafting and adaptation for interview use. |

## Not checked

- Round B independent re-check and Round C spot-check were not performed; Round B is pending as specified in the header.
- I did not independently launch a browser crawl. For live rendering, viewport, link-check and console observations I relied on the supplied 2026-12-05 Playwright evidence. The evidence reports `broken_or_blocked_links: []` for all ten pages and zero external links on each, so there were no external-host 403/429 cases to classify.
- I did not find a source basis to treat the crawler's `headings_with_no_body` entries as empty sections: the corresponding Markdown contains nested content, e.g. the accelerated-plan headings have child subsections and text (`resources/study-plans/1-month-plan.md:552-562`, `resources/study-plans/genai-deep-dive.md:560-573`), and the flagged behavioral-template headings have worksheet prompts/tables (`resources/templates/behavioral-story-template.md:21-42`, `63-88`, `91-104`).
