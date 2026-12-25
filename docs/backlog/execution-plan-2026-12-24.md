# Execution plan - 2026-12-24

## Read this first (phone version)

**What the site is missing.** The site builds and passes CI, but a browser shows what CI does not. Before today four things made it unusable for some readers: inline code was invisible in dark mode, the phone menu showed 1 of 15 links, 12 of 41 quizzes had no answer buttons, and 8 answer keys graded right answers wrong. Those four (the P0s) are fixed and live as of this plan (PRs 902, 903, 904, checked on the published site in Chromium; the first two were also run in Firefox). The rest of the 54 gaps in [website-gaps-2026-12-20.md](website-gaps-2026-12-20.md) are still open: no way to reset progress, bad stored values that crash pages, flashcards that show filler answers, links inside revealed solutions that 404, and a planner with no Mid path. A fresh scan found 3 more small gaps, all dark-mode contrast or labels (WG-055 to WG-057 below).

**What to do first, and why.** One batch of three tasks at a time, one task per lane, because the lanes share quota and tasks that touch one file must never overlap. Order is dependencies first, then severity: WG-006 and WG-026 come before WG-005 (reset), WG-004 came before WG-003. Learner-visible breakage goes before polish. Each task is checked by me (lint, tests, build, export check, and a browser run for behaviour) before it merges.

**What to drop or defer.** Defer WG-052 (page weight), WG-035 (freshness check) and WG-050 (placeholder code versions, 2 days of content) until the fixes above are in. WG-014 is 1-2 days and gets split before any lane sees it. The older audit plan ([remaining-work-plan-2026-12-19.md](remaining-work-plan-2026-12-19.md), RW-001 to RW-081) starts after wave 2 below, and part of it is no longer needed (see the section after the table). The lane runner that adds JUnit tests is paused while these fixes use the same AGY and Codex quota; pause file `~/.lane-runner/PAUSE`, remove it when the fixes are done.

**Not tested.** WebKit is not installed on the machine used here, so Safari is untested. No gap was added without a reproduction.

## What the scan added

Scanned on the built site at 1280 px in light and dark: contrast of text, form labels, tab order, skip link, focus rings and image alt on 9 representative pages (home, a theory page, an LLD page, an HLD page, flashcards, progress, learning paths, quizzes, resources). Found working: skip link, focus outline, `lang`, one `main`, no images without alt. The older register's own findings were not repeated.

| ID | Sev | Gap (reproduced) |
|---|---|---|
| WG-055 | P2 | Blue link colours have no dark-mode variant (article links 3.9:1, progress section links 3.0:1) |
| WG-056 | P3 | Merged #932 |
| WG-057 | P3 | Merged #933 |

Reproduction: dark scheme, article links measure 3.90:1 and the progress-page section links 3.00:1; light scheme variable names in code measure 3.49:1 and dark comments 3.05:1; `/flashcards/` has one input with only a placeholder. Not yet reproduced and so not added: technical correctness of page content and beginner-to-advanced coverage were sampled only through the register; a content-accuracy pass needs its own task after the code fixes.

## Task table, in run order

Lanes: AGY = `agy --print ... --mode accept-edits` (shell denied, I run checks); Copilot = `copilot -p ... --allow-tool write`; Luna = `codex exec -m gpt-6-luna -s workspace-write`. Fallback is the lane used after one failed retry. Tasks in the same row batch (three at a time, one per lane) never touch the same file. The file-conflict groups in the register's "Task order" section still apply. Acceptance shows the first check only; the full list and the check commands are in the register section for the ID. Status gets the PR number when a task merges.

| Gap | Lane | Fallback | Files | Depends on | Acceptance check | Status |
|---|---|---|---|---|---|---|
| WG-001 | AGY | - | src/components/content/MarkdownRenderer.tsx, tests/dark-inline-code.test.mjs | none | Manual: serve the build, switch the theme button to dark, open the page above. The words public, private, prot… | Merged #902, live site checked |
| WG-002 | Copilot | - | src/components/layout/MobileNav.tsx, tests/site-mobile-contract.test.mjs | none | Manual at 360x740: the drawer fills the screen height, all section links plus Progress, Flashcards and Resourc… | Merged #903, live site checked |
| WG-003 | Luna | - | src/content/quiz-parser.ts, tests/quiz-options.test.mjs | WG-004 | npm run test passes with the new test. | Merged #904, live site checked |
| WG-004 | Luna | - | src/content/quiz-parser.ts, tests/quiz-answers.test.mjs | none | The new test passes (after WG-003). | Merged #904, live site checked |
| WG-006 | AGY | Copilot | src/lib/safe-storage.ts, tests/safe-storage.test.mjs | none | Unit test each helper with null, "x", {}, [null], broken JSON. | Merged #906 |
| WG-010 | Copilot | Luna | src/components/content/Toc.tsx | none | Manual at 1280 px: after scrolling to the middle and bottom of a long page the list is still visible and the h… | Merged #907 |
| WG-055 | Luna | AGY | components/content/MarkdownRenderer.tsx, components/progress/ProgressDashboard.tsx, 11 more files with text-blue-600/700 | none | Every link text reaches 4.5:1 in dark mode on /theory/..., /lld/parking-lot/ and /progress/ (re-run the contrast probe in this plan) | Merged #908 |
| WG-026 | AGY | Copilot | src/components/progress/use-progress.ts, tests/ | none | Press Mark Complete: header percentage changes at once. Press again: it goes back. | Merged #909 |
| WG-008 | Copilot | Luna | src/app/quizzes/quiz-results.ts, src/components/quiz/QuizRunner.tsx, tests/quiz-results.test.mjs | none | Test: for every quiz total from 20 to 74 and every score 0..total, a band is returned and the band lower bound… | Merged #910 |
| WG-020 | Luna | AGY | .github/workflows/portal-pages.yml, .github/workflows/repo-smoke.yml, out | none | CI log shows no "export check skipped" line. | Merged #911 |
| WG-005 | AGY | Copilot | src/components/progress/ProgressDashboard.tsx, src/components/progress/reset-storage.ts, src/app/flashcards/[deck]/FlashcardViewer.tsx | WG-006, WG-026 | Unit test: fill a fake Storage object with one key of each family plus sdp-theme and one unrelated key; after … | Merged #915 |
| WG-021 | Copilot | Luna | src/components/content/MarkdownRenderer.tsx, src/app/reveal/**/page.tsx, src/app/sitemap.ts | none | grep -l data-pagefind-body apps/portal/out/reveal -r | wc -l prints 0. | Merged #913 |
| WG-023 | Luna | AGY | flashcards/{ai-coding-interview,ai-coding-interviews,applied-ml-system-design,behavioral-interviews,genai-system-design,infra-technologies,salary-negotiation}.md, tests/ | none | The test passes; card counts per deck are unchanged. | Held: needs the owner decision on flashcard answers (see the register) |
| WG-011 | AGY | Copilot | src/content/heading-anchors.ts, src/app/resources/[category]/[resource]/page.tsx, src/app/reveal/quiz-answer/[quiz]/page.tsx | none | After build the test passes. | Merged #918 |
| WG-024 | Copilot | Luna | src/components/content/RevealPanel.tsx, tests/ | none | Manual: repeat both repro steps; every revealed link opens a page inside the site. | Merged #912 |
| WG-056 | Luna | AGY | app/flashcards/FlashcardCatalog.tsx | none | The input has an accessible name; Playwright getByLabel finds it | Merged #932 |
| WG-017 | AGY | Copilot | src/app/theory/page.tsx, src/app/patterns/page.tsx, src/app/resources/page.tsx | none | All three URLs return 200 and list their items. | Merged #916 |
| WG-018 | Copilot | Luna | src/components/learning-paths/LearningPathData.ts, src/components/start/level-assessment.tsx, tests/learning-paths.test.mjs | none | Test: every level returned by the assessment has a path, and every href in the path data exists in the route m… | Merged #919 |
| WG-022 | Luna | AGY | src/content/quiz-parser.ts, tests/quiz-answers.test.mjs | WG-004 | Test: every question of every quiz has a non-empty explanation, and ai-coding-interviews question 9 is B. | Merged #920 |
| WG-009 | AGY | Copilot | src/lib/progress-schema.ts, src/components/progress/use-progress.ts, src/components/progress/ProgressDashboard.tsx | WG-006 | Test: export, clear, import gives identical storage. A version 1 file without extras still imports. A file wit… | Merged #923 |
| WG-013 | Copilot | Luna | src/content/resource-links.ts, tests/resource-links.test.mjs | none | After build, grep -rho 'blob/main/[^"#]*STRONG-ANSWER.md' apps/portal/out --include=index.html | wc -l prints … | Partly merged #924: 361 of 443 GitHub links remain, rest wait for WG-014 and WG-015 |
| WG-044 | Luna | AGY | src/app/error.tsx, src/app/global-error.tsx | none | Temporarily throw in a client component: the friendly screen appears and Home works. Remove the throw. | Merged #914 |
| WG-043 | AGY | Copilot | src/app/layout.tsx, src/app/{page,start/page,learning-paths/page,flashcards/page,start-here/page}.tsx, src/app/opengraph-image.png | none | Each of the four pages has one canonical and og tags; view source of any page shows og:image. | Partly merged #922: canonical and social tags done; the share image is not (needs a designed 1200x630 image) |
| WG-045 | Copilot | Luna | src/components/layout/AppShell.tsx, tests/site-mobile-contract.test.mjs | none | Footer visible on every page at 360 and 1280 px; links work. | Merged #929 |
| WG-051 | Luna | AGY | docs | none | Decision recorded. | Merged #917 |
| WG-028 | AGY | Copilot | src/app/flashcards/[deck]/FlashcardViewer.tsx, tests/site-flashcard-viewer.test.mjs, tests/helpers/viewer-harness.mjs | none | Typing spaces in search works. Space on the card page still flips the card. | Merged #927 |
| WG-030 | Copilot | Luna | src/components/content/MermaidBlock.tsx, tests/site-mermaid.test.mjs | none | The page above is readable in both themes; toggling theme re-renders correctly. | Merged #928 |
| WG-048 | Luna | AGY | src/content/interviews.ts, tests/, tests/interview-data.test.mjs | none | Each interview card shows the same level as its hub card. | Merged #930 |
| WG-049 | AGY | Copilot | src/content/code-files.ts, tests/, tests/site-code-tabs.test.mjs | none | /hld/social-graph-engine-tao/ shows separate v1, v2, v3 tabs for Java and Python. | Merged #931 |
| WG-050 | Copilot | Luna | 02-lld-projects/job-scheduler, 02-lld-projects/payment-system, resources/study-plans/system-design-in-a-hurry.md | none | python3 -m unittest discover 02-lld-projects/<project>/python/tests passes and no published version is describ… | Merged #955 |
| WG-057 | Luna | AGY | app/globals.css or the shiki theme choice (cause to confirm) | none | Sampled code spans on /theory/oop-principles/encapsulation-abstraction/ reach 4.5:1 in both themes | Merged #933 |
| WG-014 | AGY | Copilot | src/content/registry.ts, src/content/coding-topic.ts, src/app/coding/ | WG-013 | Every problem-bank and pack Markdown file has a route and appears in an index page. (T3: split into small tasks before assigning) | Queued (later wave) |
| WG-015 | Copilot | Luna | src/content/registry.ts, src/app/hld/[project]/page.tsx, src/content/types.ts | WG-013 | Each listed file opens inside the site and is linked from its section hub. | Queued (later wave) |
| WG-016 | Luna | AGY | src/content/heading-anchors.ts, src/components/content/ContentArticlePage.tsx, src/components/content/Toc.tsx | WG-010 | At 1280 px the list shows document groups; clicking Code jumps to the code block below the header. | Merged #956 |
| WG-019 | AGY | Copilot | resources/study-plans/60-day-plan.md, resources/study-plans/90-day-plan.md, resources/README.md | WG-013 | Link check passes. | Merged #953 |
| WG-027 | Copilot | Luna | src/components/layout/AppShell.tsx, src/components/layout/MobileNav.tsx, tests/site-mobile-contract.test.mjs | WG-002 | Header is a single row (70 px or less) at 320, 640, 700, 767, 768 and 1024 px (tried: hiding the three links g… | Merged #934 |
| WG-029 | Luna | AGY | src/content/heading-anchors.ts, src/content/resource-links.ts, tests/ | WG-011 | The anchor test from WG-011 reports 0 broken anchors. | Merged #939 |
| WG-032 | AGY | Copilot | src/app/flashcards/FlashcardCatalog.tsx, tests/, tests/site-dark-mode-surfaces.test.mjs | WG-006 | Grade all cards Again: 0 %. Grade 2 of 10 Good: 20 %. | Merged #935 |
| WG-033 | Copilot | Luna | src/components/interview/InterviewStepper.tsx, src/components/progress/ProgressDashboard.tsx, src/app/interview/[type]/[project]/page.tsx | WG-006 | Type a note, reload: note and timer are back. Reset clears them. | Merged #936 |
| WG-036 | Luna | AGY | src/components/start/study-track-selector.tsx, tests/site-start-progress-structure.test.mjs | WG-018 | All 8 plans are reachable within two clicks from /start. | Merged #937 |
| WG-037 | AGY | Copilot | src/components/learning-paths/LearningPathCard.tsx, src/components/progress/ProgressDashboard.tsx, tests/site-progress-links.test.mjs | WG-026, WG-006 | Mark an article complete: the path item shows done. | Merged #947 |
| WG-040 | Copilot | Luna | src/content/registry.ts, src/content/route-manifest.ts, tests/ | WG-021 | /genai/ no longer lists them; old URLs still answer with the pointer. | Merged #938 |
| WG-041 | Luna | AGY | package.json, tests-e2e/, .github/workflows/portal-pages.yml | WG-020 | The suite fails on current main for WG-001/002/003 and passes after their fixes. | Queued (later wave) |
| WG-042 | AGY | Copilot | src/components/layout/AppShell.tsx, tests/site-search.test.mjs | WG-021 | Searching a quiz name returns the quiz page; searching a drill name returns the interview page. | Merged #951 |
| WG-053 | Copilot | Luna | src/content/static-reveal.ts, src/app/reveal/solution/[type]/[slug]/page.tsx, src/content/reveal-markdown.ts | WG-024 | The reveal shows three diagrams. | Merged #949 |
| WG-007 | Luna | AGY | src/components/quiz/QuizRunner.tsx, tests/quiz-retry.test.mjs | WG-003 | Manual: answer a quiz with 2 wrong answers, submit, press retry: exactly 2 cards, both selectable; submit: fee… | Merged #943 |
| WG-012 | AGY | Copilot | src/app/concepts/page.tsx, src/content/resource-links.ts, src/content/route-manifest.ts | WG-011, WG-029 | Clicking each of the 16 links lands on the named section. | Merged #948 |
| WG-031 | Copilot | Luna | src/components/layout/SectionNav.tsx, src/components/layout/AppShell.tsx, tests/site-mobile-contract.test.mjs | WG-027 | Active item is readable in both themes; exactly one sidebar item has aria-current. | Merged #954 |
| WG-034 | Luna | AGY | resources/study-plans/90-day-plan.md, 02-lld-projects/README.md, README.md | WG-019 | No coming-soon marker sits next to a topic that has a page. | Merged #957 |
| WG-038 | AGY | Copilot | src/app/resources/[category]/[resource]/page.tsx, src/components/content/TaskListProgress.tsx, src/components/progress/reset-storage.ts | WG-005, WG-006 | Tick two boxes, reload: still ticked. Reset clears them. | Merged #946 |
| WG-039 | Copilot | Luna | src/app/coding/page.tsx, 05-coding-problems/*/README.md, tests/site-coding-soon.test.mjs | WG-014 | The hub never presents a stub as finished. | Queued (later wave) |
| WG-046 | Luna | AGY | src/content/quiz-parser.ts, tests/quiz-options.test.mjs | WG-003 | Question 32 on both quizzes shows exactly 4 options. | Merged #944 |
| WG-047 | AGY | Copilot | src/components/interview/InterviewStepper.tsx | WG-033 | Open the last step: no Complete text until Finish is pressed. Go back and forth: each step keeps its time. | Merged #945 |
| WG-052 | Copilot | Luna | src/components/content/CodeTabs.tsx, src/components/content/ContentArticlePage.tsx, tests/site-code-tabs.test.mjs | WG-016 | The two pages are at least 30 % smaller; code tabs and diagrams still work. (T3: split into small tasks before assigning) | Queued (later wave) |
| WG-054 | Luna | AGY | src/app/flashcards/[deck]/FlashcardViewer.tsx, src/app/flashcards/[deck]/page.tsx | WG-032 | Grade all due cards: the toolbar stays. At 800x500 the page scrolls normally. | Merged #950 |
| WG-025 | AGY | Copilot | src/components/quiz/QuizRunner.tsx, src/app/quizzes/best-score-badge.tsx | WG-007 | Submit: the score is visible below the header. | Merged #952 |
| WG-035 | Copilot | Luna | scripts/check_planner_freshness.py, .github/workflows/repo-smoke.yml | WG-034 | Script reports 0 after WG-034. | Merged #958 |

## Where the older RW work fits

1. RW-001 to RW-005 (ledger and deterministic sweeps) and RW-063 (merge) touch `scripts/` and `docs/` only, so they can run beside the portal fixes once batch 3 is merged, one lane at a time.
2. RW-064 (portal-code residuals) waits for WG-011, WG-013, WG-029, WG-043 and WG-017, because those change heading ids, resource links, metadata and hub links that RW-064 would otherwise rework.
3. RW-006 to RW-062 (57 re-check slices) run after RW-001 to RW-005. The register already shows three finding themes closed (math, one `h1` per page, internal page links). Expect RW-002 to RW-004 to close those rows automatically, so the slice tasks should start from the smaller open set instead of all 1,044.
4. Likely unnecessary after the fixes (to confirm from the ledger, not assumed): rows about search coverage (WG-021, WG-042), canonical and social metadata (WG-043), stub topic pages and deprecated GenAI cards (WG-039, WG-040), planner "coming soon" marks (WG-034) and links that leave the site for GitHub (WG-013 to WG-015).
5. RW-065 to RW-079 (content residuals) and RW-081 (final sweep) run last. RW-080 stays blocked on the owner decision.

## Rules for every task

- One gap per branch and PR, except pairs that cannot pass alone (WG-003 with WG-004, done).
- No new dependencies, no deleted content, routes, localStorage keys and registry schema stay as they are; prose is original.
- I run lint, tests, build, `check:export` and the checks in the gap's register section, and a browser check for behaviour. A worker saying done is not evidence.
- After one failed retry the task moves to its fallback lane.
- A P0 or any change that breaks the published page is reverted by PR before other work.

## Worker brief template

Each worker gets this text followed by the gap section copied from the register. It is short on purpose and names the one reason behind each rule.

```text
You are fixing a bug in the Next.js learning portal under apps/portal in this git worktree (your current directory). Work only inside it.

Goal: make the gap below's acceptance section true, with the smallest diff that fixes the root cause.

Rules:
- Read AGENTS.md and apps/portal/AGENTS.md first.
- Edit only the files the gap lists, plus a new test file it names. Do not edit quiz or answer Markdown, anything under scripts/lane_runner, package.json or lockfiles.
- No new dependencies. TypeScript strict. Keep routes, localStorage keys and the registry schema unchanged.
- Existing tests pin source strings: before editing a file run grep -rln <FileName> apps/portal/tests. If you change such a contract on purpose, update that test in the same change. Never delete a test to get green.
- Do not run shell commands that install, build or serve; the reviewer runs lint, tests, build and the browser checks. You may read files and use grep.
- Do not commit or push. Leave edits in the working tree.
- When finished, print: the files you changed, and one line per acceptance item saying how your change meets it.
```

Lesson from batch 1: workers can leave tool state files in the tree, and one test pinned an old bug. Check `git status` for strays and read any test a worker edits.

## Status on 25 Dec

- 4 P0s and 19 more gaps are merged or partly merged (PR numbers in the table). Cumulative checks per batch: lint, a clean build, `check:export`, the full test suite with 0 skipped, and a Chromium run of the changed behaviour.
- The Copilot lane hit its monthly quota during batch 7. Tasks moved to AGY or Luna; Copilot can resume after its reset.
- Not yet started: the rest of waves 1 to 3 in the table, in the order shown. WG-023 is held for the owner decision on flashcard answers.
- Browser coverage: Chromium for everything, Firefox for the P0s and WG-001/002 behaviour. WebKit is not installed, so Safari is untested.
- Lessons: an export-reading test file passes silently when `out/` is missing, so build before testing (WG-020 now makes CI do that); workers sometimes rewrite shared files (a first WG-009 attempt rewrote `use-progress.ts`) and sometimes pin old behaviour in tests, so read every test a worker edits.

## Status on 25 Dec, evening

Merged since the last status: WG-007, 012, 016, 019, 025, 027, 028, 029, 030, 031, 032, 033, 034, 035, 036, 037, 038, 040, 042, 045, 046, 047, 048, 049, 050, 053, 054, 056 and 057 (PRs 927 to 958). WG-014 and WG-015 were split: 014a (80 numbered pack pages, PR 960), 014b (277 problem-bank pages, PR 962), 015a (HLD walkthrough and capacity documents, PR 959) and 015b (seven guide pages, PR 961); WG-039 is PR 963.

Still open: WG-023 (waits for the owner decision on flashcard answers), WG-041 (an end-to-end suite needs a browser-test dependency, which the rules rule out until the owner agrees), WG-052 (page weight; needs a split before any lane sees it) and the share image for WG-043. The planner script from WG-035 reports 19 stale README counts and unlisted folders for GenAI; they are a ratchet in CI and need a content pass.
