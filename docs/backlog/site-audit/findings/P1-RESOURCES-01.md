# P1-RESOURCES-01 Findings

- Task ID: P1-RESOURCES-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-RESOURCES-01-F01 | `/resources/cheatsheets/complexity-reference/` | 1 | P1 | Evidence line 36 reports two h1 elements: `['Complexity Reference', '📊 Complexity Reference Cheatsheet']`. | Render one h1 per page by suppressing the duplicate markdown h1 or PageHeader h1. |
| P1-RESOURCES-01-F02 | `/resources/cheatsheets/genai-system-design-one-pager/` | 1 | P1 | Evidence line 50 reports two h1 elements: `['Genai System Design One Pager', '🤖 GenAI System Design One-Pager']`; `slugToTitle` in `apps/portal/src/content/resources.ts` outputs `Genai` instead of `GenAI`. | Deduplicate h1 rendering and preserve `GenAI` acronym casing in `slugToTitle`. |
| P1-RESOURCES-01-F03 | `/resources/cheatsheets/hld-components-map/` | 1 | P1 | Evidence line 64 reports two h1 elements: `['Hld Components Map', '🗺️ HLD Components Map']`; `slugToTitle` outputs `Hld` instead of `HLD`. | Deduplicate h1 rendering and preserve `HLD` acronym casing in `slugToTitle`. |
| P1-RESOURCES-01-F04 | `/resources/cheatsheets/pattern-decision-tree/` | 1 | P1 | Evidence line 78 reports two h1 elements: `['Pattern Decision Tree', '🎨 Pattern Decision Tree']`. | Deduplicate h1 rendering so only one h1 appears on the page. |
| P1-RESOURCES-01-F05 | `/resources/cheatsheets/rag-architecture-cheatsheet/` | 1 | P1 | Evidence line 92 reports two h1 elements: `['Rag Architecture Cheatsheet', '🔍 RAG Architecture Cheatsheet']`; `slugToTitle` outputs `Rag` instead of `RAG`. | Deduplicate h1 rendering and preserve `RAG` acronym casing in `slugToTitle`. |
| P1-RESOURCES-01-F06 | `/resources/cheatsheets/trade-offs-matrix/` | 1 | P1 | Evidence line 106 reports two h1 elements: `['Trade Offs Matrix', '⚖️ Trade-offs Matrix']`; `slugToTitle` drops the hyphen in `Trade-offs`. | Deduplicate h1 rendering and preserve hyphenated title casing (`Trade-offs`). |
| P1-RESOURCES-01-F07 | `/resources/interview-tips/ai-codebase-orientation/` | 1 | P1 | Evidence line 134 reports two h1 elements: `['Ai Codebase Orientation', '🧭 AI Codebase Orientation']`; `slugToTitle` outputs `Ai` instead of `AI`. | Deduplicate h1 rendering and preserve `AI` acronym casing in `slugToTitle`. |
| P1-RESOURCES-01-F08 | `/resources/cheatsheets/` | 2 | P1 | Evidence line 24 reports only 28 article words. `apps/portal/src/app/resources/[category]/page.tsx` ignores `resources/cheatsheets/README.md`, omitting "How to Use Cheatsheets", "Quick Links to CONCEPTS.md", and "Print-Friendly Tips". | Render the guidance sections from `resources/cheatsheets/README.md` on the category page. |
| P1-RESOURCES-01-F09 | `/resources/interview-tips/` | 2 | P1 | Evidence line 122 reports only 71 article words. `apps/portal/src/app/resources/[category]/page.tsx` ignores `resources/interview-tips/README.md`, omitting "General Interview Strategy", "Time Management", "Interview Day Checklist", "Useful Phrases", and "Quick Links". | Render the guidance sections from `resources/interview-tips/README.md` on the category page. |
| P1-RESOURCES-01-F10 | `/resources/interview-tips/ai-codebase-orientation/` | 2 | P1 | Evidence lines 140-142 report `github 1` (`AI Coding Copilot Interview Guide`). `resources/interview-tips/ai-codebase-orientation.md` line 98 links to `../../06-genai-systems/02-llm-hld-projects/ai-coding-copilot/INTERVIEW-GUIDE.md` on GitHub instead of the portal. | Map internal curriculum cross-links to the corresponding portal route. |
| P1-RESOURCES-01-F11 | All 10 pages in task | 4 | P1 | Evidence lines 9, 23, 37, 51, 65, 79, 93, 107, 121, 135 all report `level badge shown: none`. | Assign content-based levels per `LEVEL-RUBRIC.md` and render level badges on resource pages. |
| P1-RESOURCES-01-F12 | `/resources/cheatsheets/` and 6 cheatsheet pages | 5 | P1 | Evidence line 31 and `apps/portal/src/content/resources.ts` (`listResourceEntries`) sort files alphabetically: `Complexity Reference`, `Genai System Design One Pager` (Advanced), `Hld Components Map` (Intermediate), `Pattern Decision Tree` (Intermediate), `Rag Architecture Cheatsheet` (Advanced), `Trade Offs Matrix` (Intermediate). | Order by prerequisites and level: Complexity Reference -> Pattern Decision Tree -> HLD Components Map -> Trade-offs Matrix -> GenAI System Design One-Pager -> RAG Architecture Cheatsheet. |
| P1-RESOURCES-01-F13 | `/resources/interview-tips/` and `/resources/interview-tips/ai-codebase-orientation/` | 5 | P1 | Evidence line 129 lists guides alphabetically, placing `Ai Codebase Orientation` first overall and before `Ai Coding Interview Playbook` and core frameworks (`Interview Framework`, `LLD Checklist`, `HLD Checklist`). | Order by progression: place core frameworks first, and place `Ai Codebase Orientation` after `Ai Coding Interview Playbook` and before `Ai Coding Practice Drills`. |
| P1-RESOURCES-01-F14 | All 10 pages in task | 6 | P1 | Evidence lines 13, 27, 41, 55, 69, 83, 97, 111, 125, 139 all report `previous/next nav: False` and `navs: ['', 'Breadcrumb']`. Readers cannot move to previous or next pages without using the browser back button. | Add previous and next page navigation following the recommended curriculum order. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/` | - | N/A (index) | Hub index linking to Beginner through Advanced resource categories; no standalone lesson content. |
| `/resources/cheatsheets/` | - | N/A (index) | Category index linking to Beginner through Advanced cheatsheets; no standalone lesson content. |
| `/resources/cheatsheets/complexity-reference/` | - | Beginner | Covers Big-O rules, basic data structures, sorting, and algorithm patterns; requires only basic programming and no distributed-systems prerequisites (`resources/cheatsheets/complexity-reference.md`). |
| `/resources/cheatsheets/genai-system-design-one-pager/` | - | Advanced | Requires HLD, RAG, caching, and LLM inference prerequisites; covers token budgets, cost math, latency budgets, multi-component architecture, and safety (`resources/cheatsheets/genai-system-design-one-pager.md`). |
| `/resources/cheatsheets/hld-components-map/` | - | Intermediate | Combines 10 distributed-systems components with trade-offs and system mappings; requires basic backend and networking knowledge (`resources/cheatsheets/hld-components-map.md`). |
| `/resources/cheatsheets/pattern-decision-tree/` | - | Intermediate | Combines 23 GoF design patterns with comparison matrices and LLD problem mappings; requires OOP prerequisites (`resources/cheatsheets/pattern-decision-tree.md`). |
| `/resources/cheatsheets/rag-architecture-cheatsheet/` | - | Advanced | Deep dive into RAG pipelines, hybrid/cascading retrieval, RRF, 4 architecture patterns, 6 vector DBs, latency/cost tuning, and failure anti-patterns (`resources/cheatsheets/rag-architecture-cheatsheet.md`). |
| `/resources/cheatsheets/trade-offs-matrix/` | - | Intermediate | Compares 10 core architectural trade-offs with interview decision criteria and justification phrases; combines multiple HLD concepts (`resources/cheatsheets/trade-offs-matrix.md`). |
| `/resources/interview-tips/` | - | N/A (index) | Category index linking to 20 interview-tip guides spanning Intermediate to Advanced/Staff topics; no standalone lesson content. |
| `/resources/interview-tips/ai-codebase-orientation/` | - | Intermediate | Assumes multi-file codebase, domain model, persistence, and testing prerequisites; teaches a 10-minute orientation workflow and AI guardrails (`resources/interview-tips/ai-codebase-orientation.md`). |

## Round B

### Round A verdicts

| Round A ID | Verdict | Note |
|---|---|---|
| P1-RESOURCES-01-F01 | CONFIRMED | Evidence pack reports two H1s on this route. I consider this a P2 semantic/title polish issue rather than P1 unreadability. |
| P1-RESOURCES-01-F02 | CONFIRMED | Two H1s are reported. The capitalization mismatch in the route-generated title is also visible in the evidence. |
| P1-RESOURCES-01-F03 | CONFIRMED | Two H1s are reported. The capitalization mismatch in the route-generated title is also visible in the evidence. |
| P1-RESOURCES-01-F04 | CONFIRMED | Evidence pack reports two H1s on this route. I consider this a P2 semantic/title polish issue rather than P1 unreadability. |
| P1-RESOURCES-01-F05 | CONFIRMED | Two H1s are reported. The capitalization mismatch in the route-generated title is also visible in the evidence. |
| P1-RESOURCES-01-F06 | CONFIRMED | Two H1s are reported. The wording/punctuation mismatch in the route-generated title is also visible in the evidence. |
| P1-RESOURCES-01-F07 | CONFIRMED | Two H1s are reported. The capitalization mismatch in the route-generated title is also visible in the evidence. |
| P1-RESOURCES-01-F08 | CONFIRMED | The live category excerpt is only 28 words, while `resources/cheatsheets/README.md` contains additional usage, concepts links, and print guidance. |
| P1-RESOURCES-01-F09 | CONFIRMED | The live category excerpt is only 71 words, while `resources/interview-tips/README.md` contains strategy, time-management, checklist, phrase, and quick-link sections. |
| P1-RESOURCES-01-F10 | NOT REPRODUCIBLE | The crawl reports one GitHub link and no dead/failing links; the source's relative link is supplementary to the orientation lesson, not half of its content. The evidence pack does not give the resolved href or establish that a portal destination is required, so I cannot verify that it is wrong. |
| P1-RESOURCES-01-F11 | CONFIRMED | Evidence pack reports no level badge on any of the ten routes. Index-page level proposals differ; see disagreements below. |
| P1-RESOURCES-01-F12 | CONFIRMED | The live cheatsheets listing in the evidence excerpt is alphabetical rather than the prerequisite progression. The source README's order supports the proposed progression. |
| P1-RESOURCES-01-F13 | CONFIRMED | The live interview-tips excerpt starts with AI Codebase Orientation, followed by the playbook and drills, before the broader frameworks. The ordering is alphabetical rather than prerequisite-based; the exact proposed position after the playbook is a reasonable choice, though not uniquely determined by the evidence. |
| P1-RESOURCES-01-F14 | CONFIRMED | Evidence pack reports breadcrumbs but no previous/next navigation on all ten routes. |

### Findings missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|

None independently established beyond Round A's findings. Desktop rendering and live link targets could not be independently checked; see `Not checked`.

### Level-proposal disagreements

| Page | Round A proposal | Round B proposal | Note |
|---|---|---|---|
| `/resources/` | N/A (index) | Beginner | Both are defensible; Round B treats a navigational overview as beginner-accessible rather than a standalone lesson. |
| `/resources/cheatsheets/` | N/A (index) | Beginner | Both are defensible; Round B treats the directory as beginner-accessible rather than a standalone lesson. |
| `/resources/cheatsheets/genai-system-design-one-pager/` | Advanced | Intermediate | Round A emphasizes its prerequisites and breadth; Round B weighs it as an interview flow/reference without the deeper failure, scale, and production analysis expected for Advanced. |
| `/resources/interview-tips/` | N/A (index) | Beginner | Both are defensible; Round B treats the introductory directory page as beginner-accessible rather than a standalone lesson. |

## Not checked

- Desktop browser visual layout, responsive behavior, typography, and ASCII box-diagram wrapping were not checked because only static HTML crawl data was provided.
- Client-side rendered UI elements (search dialog, interactive controls, client-side route transitions) were not checked.
- In-page anchor targets (`#...` fragments) and whether the GitHub target for `AI Coding Copilot Interview Guide` has a matching portal page were not checked beyond the crawl's `dead or failing links: none` report.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/resources/` | 200 | 1 / 1 | 204 / 204 | matches crawl |
| `/resources/cheatsheets/genai-system-design-one-pager/` | 200 | 2 / 2 | 1217 / 1217 | matches crawl |
| `/resources/cheatsheets/rag-architecture-cheatsheet/` | 200 | 2 / 2 | 1345 / 1345 | matches crawl |

P0 rows re-checked: 0.
- none
