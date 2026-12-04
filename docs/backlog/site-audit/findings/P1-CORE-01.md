# P1-CORE-01 Findings: Home, start, learning paths and progress pages

- Task ID: P1-CORE-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CORE-01-F01 | `/` | 7 | P2 | `evidence/tasks/P1-CORE-01.md` line 17; `apps/portal/src/content/section-summaries.ts` lines 47-137: Section cards show internal build text (`Auto-discovered`, `Auto-discovered from 11 topic areas`, `Auto-discovered from ... folders`) instead of learner-facing copy. | Replace `Auto-discovered` labels and descriptions with clear topic summaries and counts. |
| P1-CORE-01-F02 | `/` | 5 | P1 | `evidence/tasks/P1-CORE-01.md` line 17; `apps/portal/src/app/page.tsx` lines 60-72: Home page renders all 15 sections in a flat grid without showing a beginner-to-advanced study order across sections. | Group or label section cards by recommended progression (Theory, Patterns, LLD, HLD, GenAI, Practice). |
| P1-CORE-01-F03 | `/` | 6 | P2 | `evidence/tasks/P1-CORE-01.md` line 13, 17; `apps/portal/src/app/page.tsx` lines 52-57: `Continue Learning` links to `/progress`, which is a dead end with no topic links when no progress is saved. | Link `Continue Learning` to `/learning-paths` or add section links on `/progress`. |
| P1-CORE-01-F04 | `/start/` | 5 | P1 | `apps/portal/src/app/start/page.tsx` lines 61-68: Curriculum Map jumps from `Section 04` (`HLD Projects`) to `Section 06` (`GenAI Systems`), omitting `05 Coding Patterns`, `Case Studies`, `Quizzes`, and `Flashcards`. | Add `05 Coding Patterns` and practice sections to the Curriculum Map so section numbering is contiguous. |
| P1-CORE-01-F05 | `/start/` | 5 | P2 | `apps/portal/src/components/start/level-assessment.tsx` lines 82-123: Self-assessment results link only to top-level section indexes (`/theory`, `/patterns`, `/lld`, `/hld-concepts`, `/hld`, `/genai`) and never link to `/learning-paths`. | Add direct links to the matching `/learning-paths` track in each assessment outcome. |
| P1-CORE-01-F06 | `/start/` | 6 | P2 | `evidence/tasks/P1-CORE-01.md` line 27: `previous/next nav: False`. No next-step navigation links from `/start/` to `/learning-paths/`. | Add previous/next navigation linking `/` and `/learning-paths`. |
| P1-CORE-01-F07 | `/start-here/` | 1 | P1 | `evidence/tasks/P1-CORE-01.md` lines 35-45; `apps/portal/src/app/start-here/page.tsx` lines 11-33: Thin 19-word client-side redirect stub (`This page has moved`) with generic `<title>System Design Prep</title>`. | Use a static redirect or meta refresh with a descriptive title, or remove `/start-here/` if no longer needed. |
| P1-CORE-01-F08 | `/start-here/` | 6 | P2 | `evidence/tasks/P1-CORE-01.md` line 41: `previous/next nav: False` (only breadcrumb and `Continue to Start` link). | Acceptable if replaced with a proper redirect; otherwise add standard navigation. |
| P1-CORE-01-F09 | `/learning-paths/` | 2 | P1 | `apps/portal/src/app/learning-paths/page.tsx` line 18; `apps/portal/src/components/learning-paths/LearningPathData.ts` lines 24-283: Page subtitle promises `Junior, Mid, Senior, Staff+ engineers, and GenAI specialists`, but `LEARNING_PATHS_DATA` omits the Mid/Intermediate path completely. | Add a Mid-level (SDE II / Intermediate) learning path bridging `Junior` and `Senior`. |
| P1-CORE-01-F10 | `/learning-paths/` | 5 | P1 | `apps/portal/src/components/learning-paths/LearningPathData.ts` lines 24-283: Paths do not cover beginner-to-intermediate-to-advanced across all sections. `Junior` has no HLD or GenAI. `Senior` has no Patterns, LLD, or GenAI items (despite mentioning GenAI RAG in line 126). `Staff+` has no GenAI items (despite mentioning agent orchestration in line 188). `GenAI Specialist` has no GenAI HLD projects. `Coding Patterns` and `Case Studies` are absent from all paths. | Align each path's items with its description and provide beginner-to-advanced coverage across Theory, Patterns, LLD, HLD, and GenAI. |
| P1-CORE-01-F11 | `/learning-paths/` | 6 | P2 | `evidence/tasks/P1-CORE-01.md` line 55: `previous/next nav: False`. | Add previous/next navigation (for example, previous `/start`, next `/theory`). |
| P1-CORE-01-F12 | `/progress/` | 6 | P1 | `evidence/tasks/P1-CORE-01.md` lines 70-73; `apps/portal/src/components/progress/ProgressDashboard.tsx` lines 138-160: Dead end with `links in main: site 1` (breadcrumb `Home` only) and `previous/next nav: False`. Section cards in `By Section` are non-clickable `div` elements. | Make each section card in `By Section` link to its section page and add a link to `/start` or `/learning-paths` when `Recent Activity` is empty. |
| P1-CORE-01-F13 | `/progress/` | 1 | P2 | `evidence/tasks/P1-CORE-01.md` line 63; `apps/portal/src/app/progress/page.tsx` lines 1-25: Missing `metadata` export, leaving `<title>System Design Prep</title>`. | Export page `metadata` with title `Progress Dashboard | System Design Prep`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/` | - | N/A (landing page) | Portal home page linking to sections; does not teach a technical lesson. |
| `/start/` | - | N/A (onboarding) | Entry guide, self-assessment quiz, and curriculum map for choosing a track. |
| `/start-here/` | - | N/A (redirect stub) | Client-side redirect stub pointing to `/start`; contains no lesson content. |
| `/learning-paths/` | - | N/A (roadmap index) | Curated role-based roadmap spanning Junior through Staff+ and GenAI; not a single-level lesson. |
| `/progress/` | - | N/A (utility dashboard) | Client-side progress tracker and JSON import/export tool; contains no lesson content. |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CORE-01-F01 | CONFIRMED | The supplied crawl excerpt and `section-summaries.ts` show internal “Auto-discovered” copy in learner-facing section cards. |
| P1-CORE-01-F02 | CONFIRMED | The home page renders a flat section-card grid without explicit beginner-to-advanced labels or a stated study order. The cards do appear in the `PORTAL_SECTIONS` order, so the finding is about the missing explicit progression. |
| P1-CORE-01-F03 | NOT REPRODUCIBLE | `/progress` has no topic links in its empty-state content, but it is not a dead end: the global section navigation and Home breadcrumb remain available. |
| P1-CORE-01-F04 | CONFIRMED | The `/start` Curriculum Map lists 00–04 then 06 and omits Coding Patterns and practice categories including Case Studies. |
| P1-CORE-01-F05 | CONFIRMED | The assessment recommendations link to section indexes and do not link to `/learning-paths`; this limits the personalized next step, although the global section navigation can reach it. |
| P1-CORE-01-F06 | CONFIRMED | The supplied crawl reports no previous/next navigation on `/start`; the route source has no such control. Its breadcrumb and global navigation do provide alternate routes. |
| P1-CORE-01-F07 | NOT REPRODUCIBLE | The route is an intentional moved-page notice with one H1, a client redirect, and a visible fallback link to `/start`; the supplied crawl reports no raw Markdown or broken content. The generic title is a polish issue, not a P1 render failure. |
| P1-CORE-01-F08 | NOT REPRODUCIBLE | The alias has a Home breadcrumb and a visible “Continue to Start” link plus a client redirect; it is not a navigation dead end. |
| P1-CORE-01-F09 | NOT REPRODUCIBLE | `LearningPathData.ts` includes a `mid` track titled “Mid-Level SDE (SDE II)”; the claimed missing Mid path is present. |
| P1-CORE-01-F10 | CONFIRMED | The overall cross-section coverage gap is reproducible: Coding Patterns and Case Studies are absent from all tracks, and no single track covers the requested progression. Correction: Senior does include GenAI items, and Staff includes Multi-Agent Orchestration; the claim that those tracks have no GenAI items is inaccurate. |
| P1-CORE-01-F11 | CONFIRMED | The supplied crawl reports no previous/next navigation on `/learning-paths`; the route source has no such control. The breadcrumb, global navigation, and milestone links provide alternate navigation. |
| P1-CORE-01-F12 | CONFIRMED | The “By Section” cards are non-clickable and the empty Recent Activity state has no topic links. The global sidebar and Home breadcrumb prevent a literal site-wide dead end, but the page has no previous/next control as requested by check 6. |
| P1-CORE-01-F13 | CONFIRMED | `/progress` has no page-specific metadata export, and the supplied crawl reports the generic `System Design Prep` title. |

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-CORE-01-B01 | `/learning-paths/` | 2 | P1 | The page subtitle promises roadmaps for “GenAI specialists,” but `LearningPathData.ts` contains only Junior, Mid-Level, Senior, and Staff tracks; there is no GenAI-specialist track. | Add the promised GenAI-specialist track or remove it from the subtitle. |

### Level-proposal disagreements

| Page | Round A proposal | Round B proposal | Note |
|---|---|---|---|
| `/` | N/A (landing page) | Beginner | The task requests a level proposal per page; the page is a no-prerequisite entry point. |
| `/start/` | N/A (onboarding) | Beginner | Onboarding and curriculum overview for first-time learners. |
| `/start-here/` | N/A (redirect stub) | Beginner | Basic moved-page notice and continuation link. |
| `/learning-paths/` | N/A (roadmap index) | Advanced | Combined page includes Staff-level architecture and assumes several topic areas. |
| `/progress/` | N/A (utility dashboard) | Beginner | Utility page has no technical prerequisites. |

## Not checked

- Client-side rendering and interactive behavior on all 5 pages (only static HTML was crawled).
- `LevelAssessment` quiz steps 2-4 and recommendation state on `/start/` (client-side React state).
- Client-side `router.replace("/start")` redirect on `/start-here/`.
- `LearningPathCard` checkbox state and `localStorage` persistence on `/learning-paths/`.
- `ProgressDashboard` Export JSON, Import JSON, and `localStorage` rendering on `/progress/`.
- Desktop visual layout, responsive grid alignment, dark mode contrast, and search dialog.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/` | 200 | 1 / 1 | 181 / 181 | matches crawl |
| `/start/` | 200 | 1 / 1 | 381 / 381 | matches crawl |
| `/start-here/` | 200 | 1 / 1 | 19 / 19 | matches crawl |

P0 rows re-checked: 0.
- none
