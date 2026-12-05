# P2-CORE-01 Findings

- Task ID: P2-CORE-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/core/P1-CORE-01.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit b027d25f). No external links were flagged in this task, so none were fetched. No interactive browser, dark-mode or viewport measurement was used.

## Finding check

Verdict tally: 18 CONFIRMED, 2 CONFIRMED on cause only (F04, F19), 0 NOT SUPPORTED, 0 CANNOT TELL. 20 findings in all. "On cause only" means the source shows the classes Phase 1 names, but no dark-mode contrast was measured in a browser. Counts that come from the Phase 1 crawl (`words_in_main`, `link_counts`, `title_tag`) are not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CORE-01-F01 | CONFIRMED | `section-summaries.ts` has 9 descriptions that begin "Auto-discovered" (theory, patterns, coding, lld, hld-concepts, hld, case-studies, quizzes, resources). The fallback at the end of the function sets `summary: "Auto-discovered"` for sections with no map entry: `/start`, `/learning-paths`, `/flashcards`, `/progress`. `SectionCard.tsx` prints both strings. |
| P1-CORE-01-F02 | CONFIRMED | `app/page.tsx` maps all 15 `PORTAL_SECTIONS` entries (`lib/sections.ts`) into one `grid` with no grouping or stage labels. |
| P1-CORE-01-F03 | CONFIRMED | `app/page.tsx` sends the "Continue Learning" button to `/progress`. `ProgressDashboard.tsx` line 159 shows `No topics completed yet.` with no link when `entries` is empty. |
| P1-CORE-01-F04 | CONFIRMED on cause | `app/page.tsx` uses `text-gray-600` and `bg-white text-gray-700`; `SectionCard.tsx` uses `bg-gray-100 text-gray-600` and `text-gray-500`. None has a `dark:` variant. `globals.css` sets `.dark` `--background: #030712` and `--foreground: #f3f4f6`. Rendered contrast was not measured. |
| P1-CORE-01-F05 | CONFIRMED | The Curriculum Map array in `app/start/page.tsx` has ids 00, 01, 02, 03, 04, 06 and no 05; it has no Coding, Case Studies, Quizzes or Flashcards entry. Line 36 tells Juniors to focus on "coding". |
| P1-CORE-01-F06 | CONFIRMED | `level-assessment.tsx` recommendation links are `/theory`, `/patterns`, `/lld`, `/hld-concepts`, `/hld`, `/genai`. No `/learning-paths` or `/coding` link. |
| P1-CORE-01-F07 | CONFIRMED | `app/start/page.tsx` has no previous/next component or link; Phase 1's crawl shows `prev_next_links: []`. |
| P1-CORE-01-F08 | CONFIRMED | `app/start/page.tsx` line 121 reads "Compare your design against the STRONG-ANSWER guides". `level-assessment.tsx` line 33 has the option text "What are those?" and line 131 has "You are testing at a {result} level!". Whether the casual tone is a defect is an editorial call. |
| P1-CORE-01-F09 | CONFIRMED | `study-track-selector.tsx` renders `<h3>Quick Links to Study Plans</h3>`; `app/start/page.tsx` places `<h4>` step headings directly inside the `<h2>How to Practice: Interview Mode</h2>` section. |
| P1-CORE-01-F10 | CONFIRMED | `app/start-here/page.tsx` is a `"use client"` component that calls `router.replace("/start")` and renders a short "This page has moved" stub with a link. It has no meta refresh. See N01 for a limit on the suggested fix. The 19-word count is from Phase 1 and was not recounted. |
| P1-CORE-01-F11 | CONFIRMED | `LearningPathData.ts` defines tracks with ids `junior`, `senior`, `staff` and `genai` only (24 milestone links: junior 10, senior 6, staff 5, genai 3). `app/learning-paths/page.tsx` line 18 promises "Junior, Mid, Senior, Staff+ engineers, and GenAI specialists". `content/learning-paths-data.ts` is the file with a `mid` track (line 119, and a `"junior" \| "mid" \| "senior" \| "staff"` id type on line 10); a search of `apps/portal/src` finds no import of it. |
| P1-CORE-01-F12 | CONFIRMED | Descriptions on lines 126 and 188 mention GenAI RAG systems and autonomous agent orchestration. The only `/genai` links (lines 256, 263, 275) sit in the `genai` track, so Senior and Staff+ have none. The genai track has no `/genai/hld` link. Across all four tracks the link roots are only `/theory`, `/patterns`, `/lld`, `/hld-concepts`, `/hld` and `/genai`: no coding, case-studies, quizzes, flashcards or interview links. |
| P1-CORE-01-F13 | CONFIRMED | `LearningPathData.ts` lines 44-49: "Fundamental Data Structures" links `/theory/data-structures` and describes arrays, linked lists, stacks, queues, hash tables, binary trees. `00-theory/data-structures/` holds 6 files: `advanced-hash-tables.md`, `b-trees-and-b-plus-trees.md`, `big-data-structures.md`, `inverted-indexes-and-roaring-bitmaps.md`, `ring-buffers-and-gorilla-compression.md`, `spatial-and-multidimensional-indexing.md`. File names only; the files were not read for beginner content. |
| P1-CORE-01-F14 | CONFIRMED | `LearningPathCard.tsx` line 8 sets `STORAGE_KEY = learning_path_progress_${path.id}` and reads and writes `localStorage` directly. `lib/progress-schema.ts` line 1 uses a different key, `sdp-progress`. |
| P1-CORE-01-F15 | CONFIRMED | `LearningPathCard.tsx` renders only an `~{item.estimatedHours}h` pill per milestone; no difficulty badge appears in the file. |
| P1-CORE-01-F16 | CONFIRMED | `app/learning-paths/page.tsx` has no previous/next link; Phase 1's crawl shows `prev_next_links: []`. |
| P1-CORE-01-F17 | CONFIRMED | `ProgressDashboard.tsx`: "By Section" entries render as `<div className="rounded-lg border p-4">`, "Recent Activity" rows are `<li>` with plain `<p>` text and a Remove button, and the empty state is plain text. The only `href` in the file is the download helper. The breadcrumb Home link comes from the page shell. |
| P1-CORE-01-F18 | CONFIRMED | `app/progress/page.tsx` has no `metadata` export (grep finds none), so the layout default (`SITE_TITLE`, `app/layout.tsx` line 22) applies. |
| P1-CORE-01-F19 | CONFIRMED on cause | The Recent Activity `<li>` has `bg-white` and no text colour class; the Legacy section uses `bg-amber-50`. Under `.dark` the inherited `--foreground` is `#f3f4f6`. Rendered contrast was not measured. |
| P1-CORE-01-F20 | CONFIRMED | `app/progress/page.tsx` builds `registryMap` from 10 registry arrays (theory, patterns, lld, hld-concepts, hld, 3 genai, coding, case studies). `ProgressDashboard.tsx` filters sections to `total > 0`, so any section with no registry items drops out silently. See N02. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-CORE-01-N01 | `/start-here/` | 1 (RENDERS) | P2 | `app/start-here/page.tsx` begins with `"use client"`. A client component cannot export `metadata`, so the `robots` and title part of the F10 fix needs a separate server `layout.tsx` for that route or removal of the route. | When fixing F10, put the metadata in a server layout for `/start-here`, or delete the route. |
| P2-CORE-01-N02 | `/progress/` | 2 (COMPLETE) | P2 | F20 names four dropped sections. By the same filter, `Start Here`, `Resources` and `Progress Tracker` also have no registry items, so 7 of the 15 `PORTAL_SECTIONS` entries never show under "By Section". | Include the full list in the note or link that F20 asks for. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CORE-01-F01 | `/` | P2 | `apps/portal/src/content/section-summaries.ts` |
| P1-CORE-01-F02 | `/` | P1 | `apps/portal/src/app/page.tsx` |
| P1-CORE-01-F03 | `/` | P2 | `apps/portal/src/app/page.tsx` |
| P1-CORE-01-F04 | `/` | P2 | `app/page.tsx`, `SectionCard.tsx` |
| P1-CORE-01-F05 to F09 | `/start/` | P1 (F05), P2 (F06 to F09) | `app/start/page.tsx`, `level-assessment.tsx`, `study-track-selector.tsx` |
| P1-CORE-01-F10, N01 | `/start-here/` | P2 | `app/start-here/` |
| P1-CORE-01-F11 to F13 | `/learning-paths/` | P1 | `LearningPathData.ts`, `content/learning-paths-data.ts` |
| P1-CORE-01-F14 | `/learning-paths/` | P1 | `LearningPathCard.tsx`, `lib/progress-schema.ts` |
| P1-CORE-01-F15, F16 | `/learning-paths/` | P2 | `LearningPathCard.tsx`, `app/learning-paths/page.tsx` |
| P1-CORE-01-F17 | `/progress/` | P1 | `ProgressDashboard.tsx` |
| P1-CORE-01-F18 to F20, N02 | `/progress/` | P2 | `app/progress/page.tsx`, `ProgressDashboard.tsx` |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/` | none shown | N/A (landing page) | N/A | Yes |
| `/start/` | none shown | Beginner | Beginner (onboarding, no site prerequisites) | Yes |
| `/start-here/` | none shown | N/A (redirect) | N/A | Yes |
| `/learning-paths/` | none shown | Advanced (tracks span Beginner to Advanced) | No single badge. Phase 1 applies the "pick the higher level" rule; the page also holds Beginner milestones, so a level badge per track and milestone (F15) fits better than one page badge. | Partly |
| `/progress/` | none shown | N/A (utility) | N/A | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): link counts, titles and word counts come from the Phase 1 crawl, not re-measured.
- Dark-mode contrast for F04 and F19, and keyboard or screen-reader behaviour of the quiz and milestone checkboxes.
- Content of the `00-theory/data-structures/` files beyond their names.
- The "Changes since 2026-12-04" section of the Phase 1 report was not re-audited against the earlier report.
