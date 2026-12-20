# Website gap register - 2026-12-20

Scope: the deployed learning portal (`apps/portal`, published at https://mukundajmera.github.io/computer-science-interview-prep/). Code state scanned: `main` at `189c662a`.
This file finds and describes gaps. It does not fix any of them.

## Summary

The build is green (788 static pages, 490 of 490 tests, lint clean, export check ok, no broken internal page links), yet the site is not production ready. Green CI does not exercise behaviour in a browser.

- **Unusable for some readers:** dark mode hides inline code, the phone menu shows 1 of 15 links, 12 of 41 quizzes have no answer buttons, and two more grade every answer wrong.
- **Resets and progress:** there is no reset anywhere, a bad stored value crashes a page, export leaves data out, the header percentage is stale.
- **Study content:** 336 flashcards show a filler answer first, 113 quiz explanations never appear, and links inside revealed solutions lead to 404.
- **Scroll and navigation:** the contents list never sticks, long pages have a flat 192-item list and none on phones, several sub-levels have no index or link.
- **Content mapping:** 357 problem and pack files and several guides have no page; 443 links leave the site for GitHub.
- **Planners:** no Mid path, two long plans with no links, stale coming-soon marks, 927 checkboxes that cannot be ticked.

## How to use this file (for the worker who picks up a task)

1. Take one `WG-` section. It is meant to be enough on its own.
2. Read `AGENTS.md` and `apps/portal/AGENTS.md` first. No new dependencies without owner approval; TypeScript strict; keep route paths, `localStorage` keys and registry schema backward compatible; scripts must run on Python 3.8 with the standard library only.
3. One task per branch and PR. Commit format `<type>: <description>`.
4. Many tests in `apps/portal/tests` pin exact source strings and routes. Before editing a file, run `grep -rln <FileName> apps/portal/tests`. If your change breaks such a contract on purpose, update the test in the same PR; never delete a test to get green.
5. Run the check commands at the end of the section. Every command must exit 0. Line numbers refer to commit `189c662a`; search for the quoted code if they moved.
6. Model tiers: **T1** cheap/worker model, **T2** mid model, **T3** strong model plans first.

## Counts

| Severity | Meaning | Count |
|---|---|---|
| P0 | blocker | 4 |
| P1 | major | 20 |
| P2 | minor | 26 |
| P3 | polish | 4 |
| Total | | 54 |

## Index

| ID | Sev | Title | Area | Tier | Effort | Status |
|---|---|---|---|---|---|---|
| [WG-001](#wg-001) | P0 | Inline code is invisible in dark mode | Dark mode | T1 | 1 h | Open |
| [WG-002](#wg-002) | P0 | Mobile menu drawer is clipped to the header height | Mobile navigation | T2 | 3 h | Open |
| [WG-003](#wg-003) | P0 | 12 of 41 interactive quizzes show no answer options | Quizzes | T1 | 2 h | Open |
| [WG-004](#wg-004) | P0 | Quizzes mark correct answers wrong because the answer key is not parsed | Quizzes | T1 | 2 h | Open |
| [WG-005](#wg-005) | P1 | There is no way to reset anything | Progress and reset | T2 | 5 h | Open |
| [WG-006](#wg-006) | P1 | Bad localStorage values crash whole pages | Resilience | T1 | 3 h | Open |
| [WG-007](#wg-007) | P1 | Retry/Review missed only shows an empty quiz | Quizzes | T1 | 2 h | Open |
| [WG-008](#wg-008) | P1 | High scores can be labelled "Needs Work" or get no label | Quizzes | T1 | 2 h | Open |
| [WG-009](#wg-009) | P1 | Export/Import leaves out flashcard marks, quiz attempts and learning-path ticks | Progress and reset | T2 | 4 h | Open |
| [WG-010](#wg-010) | P1 | Article table of contents scrolls away instead of staying on screen | Scroll | T1 | 1 h | Open |
| [WG-011](#wg-011) | P1 | Headings on resource and reveal pages have no ids, so in-page links do nothing | Links | T1 | 3 h | Open |
| [WG-012](#wg-012) | P1 | CONCEPTS.md links land on the Theory hub at anchors that do not exist | Content mapping | T2 | 3 h | Open |
| [WG-013](#wg-013) | P1 | Hundreds of in-site document links leave the site for GitHub | Content mapping | T1 | 4 h | Open |
| [WG-014](#wg-014) | P1 | Coding problem bank and topic-pack sub-pages are not on the site | Content mapping | T3 | 1-2 days | Open |
| [WG-015](#wg-015) | P1 | Section guides and extra project documents are not rendered | Content mapping | T2 | 1 day | Open |
| [WG-016](#wg-016) | P1 | Long project pages have no document-level navigation | Sub-content navigation | T2 | 1 day | Open |
| [WG-017](#wg-017) | P1 | Theory area pages are not linked from the Theory hub, and GenAI sub-index URLs are 404 | Navigation | T2 | 4 h | Open |
| [WG-018](#wg-018) | P1 | Level check can recommend "Mid" but there is no Mid learning path | Planners | T2 | 4 h | Open |
| [WG-019](#wg-019) | P1 | 60-day and 90-day plans list file paths as text instead of links | Planners | T1 | 3 h | Open |
| [WG-020](#wg-020) | P1 | 54 export checks are skipped in CI because tests run before the build | CI | T1 | 1 h | Open |
| [WG-021](#wg-021) | P1 | Answer keys, solutions and draft stubs appear in search and sitemap | Search and SEO | T1 | 3 h | Open |
| [WG-022](#wg-022) | P1 | Explanation lines overwrite one correct answer and 113 explanations never show | Quizzes | T1 | 2 h | Open |
| [WG-023](#wg-023) | P1 | 336 flashcards show two answers, the first one generic filler | Flashcards | T1 | 3 h | Open |
| [WG-024](#wg-024) | P1 | Links inside revealed solutions and answers lead to 404 | Links | T1 | 2 h | Open |
| [WG-025](#wg-025) | P2 | Score is off screen after Submit and the best-score badge needs a reload | Quizzes | T1 | 2 h | Open |
| [WG-026](#wg-026) | P2 | Header progress percentage does not update until reload | Progress and reset | T1 | 2 h | Open |
| [WG-027](#wg-027) | P2 | Header wraps to two rows between 640 and about 720 px and hides anchor targets | Layout | T1 | 2 h | Open |
| [WG-028](#wg-028) | P2 | Space key cannot be typed in search while on a flashcard deck | Flashcards | T1 | 1 h | Open |
| [WG-029](#wg-029) | P2 | Heading ids differ from GitHub anchors, breaking authored links | Links | T2 | 3 h | Open |
| [WG-030](#wg-030) | P2 | Mermaid diagrams with pastel fills are unreadable in dark mode | Dark mode | T1 | 2 h | Open |
| [WG-031](#wg-031) | P2 | Sidebar shows the current section poorly and utility links have no active state | Navigation | T1 | 1 h | Open |
| [WG-032](#wg-032) | P2 | Flashcard deck percentage counts "Again" as done | Flashcards | T1 | 3 h | Open |
| [WG-033](#wg-033) | P2 | Interview notes are lost on leaving the page | Interview mode | T1 | 3 h | Open |
| [WG-034](#wg-034) | P2 | Planners and READMEs mark existing content "coming soon" and show stale counts | Planners | T1 | 2 h | Open |
| [WG-035](#wg-035) | P2 | No automated freshness check for planners and trackers | Planners | T2 | 1 day | Open |
| [WG-036](#wg-036) | P2 | Planner entry points are disconnected | Planners | T1 | 3 h | Open |
| [WG-037](#wg-037) | P2 | Learning-path progress is isolated and its checkboxes are unlabelled | Planners | T2 | 4 h | Open |
| [WG-038](#wg-038) | P2 | Checklists in study plans and resources cannot be ticked | Planners | T2 | 4 h | Open |
| [WG-039](#wg-039) | P2 | Seven coding topics have stub overviews but look like finished topics | Content | T1 | 3 h | Open |
| [WG-040](#wg-040) | P2 | Deprecated GenAI projects appear as "coming soon" cards | Content | T1 | 2 h | Open |
| [WG-041](#wg-041) | P2 | No browser test runs the hydrated site | CI | T2 | 1 day | Open |
| [WG-042](#wg-042) | P2 | Hubs, quizzes and interview drills cannot be found by search | Search and SEO | T1 | 3 h | Open |
| [WG-043](#wg-043) | P2 | Main entry pages lack canonical and social metadata; no share image | Search and SEO | T1 | 3 h | Open |
| [WG-044](#wg-044) | P2 | No error boundary | Resilience | T1 | 2 h | Open |
| [WG-045](#wg-045) | P2 | No footer: licence, source, feedback and data note are missing | Production basics | T1 | 2 h | Open |
| [WG-046](#wg-046) | P2 | Written drill prompts appear as answer buttons on two quizzes | Quizzes | T1 | 30 min | Open |
| [WG-047](#wg-047) | P2 | Interview shows Complete too early and forgets step timers | Interview mode | T1 | 3 h | Open |
| [WG-048](#wg-048) | P2 | Interview mode labels nearly every problem "advanced" | Content | T1 | 2 h | Open |
| [WG-049](#wg-049) | P2 | Code tabs merge all versions into one tab for some layouts | Content | T1 | 2 h | Open |
| [WG-050](#wg-050) | P2 | Some published code versions and one study plan are placeholders | Content | T2 | 2 days | Open |
| [WG-051](#wg-051) | P3 | robots.txt has no effect under the project path | Search and SEO | T1 | 30 min | Open |
| [WG-052](#wg-052) | P3 | The longest pages are over 1 MB of HTML | Performance | T3 | 1 day | Open |
| [WG-053](#wg-053) | P3 | Solution reveal does not draw linked diagrams | Content | T1 | 2 h | Open |
| [WG-054](#wg-054) | P3 | Deck toolbar disappears when nothing is due, and the deck page has a fixed height | Flashcards | T1 | 1 h | Open |

## Task order

Work wave by wave. Inside a wave go P0, P1, P2, P3. Tasks that edit the same file must not run in parallel:

- `resource-links.ts`: WG-012, WG-013, WG-014, WG-015, WG-029
- `route-manifest.ts`: WG-012, WG-014, WG-015, WG-017, WG-040
- `quiz-parser.ts`: WG-003, WG-004, WG-022, WG-046
- `ProgressDashboard.tsx`: WG-005, WG-009, WG-033, WG-037
- `QuizRunner.tsx`: WG-005, WG-007, WG-008, WG-025
- `AppShell.tsx`: WG-027, WG-031, WG-042, WG-045
- `reset-storage.ts`: WG-005, WG-033, WG-038
- `FlashcardViewer.tsx`: WG-005, WG-028, WG-054
- `progress-schema.ts`: WG-009, WG-033, WG-038
- `heading-anchors.ts`: WG-011, WG-016, WG-029
- `registry.ts`: WG-014, WG-015, WG-040
- `ContentArticlePage.tsx`: WG-016, WG-021, WG-052

| Wave | Tasks |
|---|---|
| 1 | WG-001 (P0), WG-002 (P0), WG-004 (P0), WG-006 (P1), WG-008 (P1), WG-010 (P1), WG-011 (P1), WG-013 (P1), WG-017 (P1), WG-018 (P1), WG-020 (P1), WG-021 (P1), WG-023 (P1), WG-024 (P1), WG-026 (P2), WG-028 (P2), WG-030 (P2), WG-043 (P2), WG-044 (P2), WG-045 (P2), WG-048 (P2), WG-049 (P2), WG-050 (P2), WG-051 (P3) |
| 2 | WG-003 (P0), WG-005 (P1), WG-009 (P1), WG-014 (P1), WG-015 (P1), WG-016 (P1), WG-019 (P1), WG-022 (P1), WG-027 (P2), WG-029 (P2), WG-032 (P2), WG-033 (P2), WG-036 (P2), WG-037 (P2), WG-040 (P2), WG-041 (P2), WG-042 (P2), WG-053 (P3) |
| 3 | WG-007 (P1), WG-012 (P1), WG-031 (P2), WG-034 (P2), WG-038 (P2), WG-039 (P2), WG-046 (P2), WG-047 (P2), WG-052 (P3), WG-054 (P3) |
| 4 | WG-025 (P2), WG-035 (P2) |

Dependency graph (an arrow means "do first"):

```mermaid
graph LR
  WG004 --> WG003
  WG006 --> WG005
  WG026 --> WG005
  WG003 --> WG007
  WG006 --> WG009
  WG011 --> WG012
  WG029 --> WG012
  WG013 --> WG014
  WG013 --> WG015
  WG010 --> WG016
  WG013 --> WG019
  WG004 --> WG022
  WG007 --> WG025
  WG002 --> WG027
  WG011 --> WG029
  WG027 --> WG031
  WG006 --> WG032
  WG006 --> WG033
  WG019 --> WG034
  WG034 --> WG035
  WG018 --> WG036
  WG026 --> WG037
  WG006 --> WG037
  WG005 --> WG038
  WG006 --> WG038
  WG014 --> WG039
  WG021 --> WG040
  WG020 --> WG041
  WG021 --> WG042
  WG003 --> WG046
  WG033 --> WG047
  WG016 --> WG052
  WG024 --> WG053
  WG032 --> WG054
```

Tasks not in the graph have no dependency.

## Already closed or already tracked

Checked against `main` at `189c662a`, not against earlier documents. These have no task here.

| Earlier finding | State | Proof |
|---|---|---|
| Math shown as raw `$$` | Closed | 85 exported pages render KaTeX; 0 pages show raw `$$` |
| More than one `h1` per page (233 findings) | Closed | 0 of 783 exported pages have an `h1` count other than 1 |
| Broken internal page links | Closed | 0 broken `<a href>` targets in the export (in-page `#` anchors are WG tasks below) |
| Duplicate element ids, images without `alt` | Closed | 0 and 0 in the export |
| Deep link lands under the header at desktop width | Closed | anchor lands at 80 px, header is 61 px |
| Search dialog at 1280 and 360 px, 404 page, Mermaid at 360 px | Working | browser run |
| `SITE-01` to `SITE-11` in `apps/portal/docs/SITE-BACKLOG.md` | Marked done there; not reopened | `SITE-12` stays deferred |
| 1,044 audit findings in `docs/audit/site-audit-2026-12-05/` | Tracked, not re-checked here | `docs/backlog/remaining-work-plan-2026-12-19.md` (RW-001 to RW-081) builds the ledger. Run that plan separately; this register does not replace it |
| Flashcard question-only rule, short interview/flashcard pages, level labels, branch protection | Owner decisions | section 7 of the remaining-work plan |

## Reported by a scanner but not confirmed

Do not treat these as tasks until someone reproduces them.

| Lead | Result of my check |
|---|---|
| Dark-mode `h5` headings unreadable | False: computed colour is light on dark |
| Display math clipped at 360 px | Not reproduced |
| First-load JavaScript is 478 to 499 KB | Misread: that is raw size; the build reports 89 to 103 kB first load |
| Reveal buttons break without a trailing slash | Only on the local server; the site builds with `trailingSlash: true` |
| Back navigation loses scroll position | Small offsets (130 to 300 px) on some samples; low confidence |
| `scroll-margin` missing on quiz question anchors and `main` | Not measured |
| Code tabs lack arrow-key support; some tap targets under 44 px outside the layout; low-contrast grey and blue text | Not measured; run an accessibility pass before filing |
| Difficulty labels disagree between `README.md`, `QUICK-START.md` and the site | Not checked file by file |
| No Content-Security-Policy, web manifest or analytics | True as far as code shows; owner choice on a static site, not filed |

## Method

| Round | Lane | What was done |
|---|---|---|
| 0 | - | Qwen CLI was requested first. Both `qwen4-max` and `qwen3.8-max` failed with "membership required: upgrade your plan", so no Qwen scan ran |
| 1 | AGY CLI (read-only plan mode), 5 parallel scans | routing and content mapping; progress and reset; scroll, mobile, accessibility, dark mode; planners; production readiness. Plus `npm ci`, build, tests, lint, export check, and a Playwright run against the served export |
| 2 | Claude, by hand | re-tested findings in the browser and by scanning all 783 exported pages; dropped or downgraded what did not reproduce |
| 3 | AGY CLI gap hunt plus Claude | 12 leads from a gap-hunt scan told what was already known. All were checked against source, the export or the browser; 10 became tasks or extended them, 2 repeated gaps already found (answer parsing, score bands) |
| 4 | AGY CLI review plus Claude | two passes over the task steps, acting as the cheap worker: 12 corrections for P0/P1 and 20 for P2/P3, mostly existing tests and route guards that a step would break. Applied to the tasks. I spot-checked several against source; not every correction was re-run |

Quota: no scan stopped for quota.

Missed by the five round 1 scans and found by running the site: the clipped mobile drawer (WG-002), the missing quiz options (WG-003) and the wrong grading (WG-004; the round 3 scan later found it independently).

**Limits.** Chromium only; no real phone, Safari or screen reader. The 1,044 old audit findings were not re-checked. Content correctness (whether explanations are technically right) was not reviewed. Gaps whose evidence is file and line only, without a browser repro, say so by citing code.

**How far the fixes were tried.** On scratch copies or live in the browser, without changing the repo: the quiz parser changes (WG-003, WG-004, WG-046, WG-022) on all 41 quizzes, the drawer (WG-002), the sticky contents list (WG-010) and the header width (WG-027). Other approaches are reasoned from the code and not yet tried.

**Self-rating: 9 / 10.** Every P0 and most P1 gaps were reproduced in a browser or by scanning the export. Points off for: no Qwen scan, Chromium only, no real device or screen reader, and many P2 approaches untried. Task steps were corrected after review but most have not been executed.

## Gaps

### WG-001

**Inline code is invisible in dark mode**

Severity P0 | Tier T1 | Effort 1 h | Area: Dark mode | Depends on: none

**Problem.** In dark mode every inline code span renders as a solid light bar. The text cannot be read on any article that uses backticks.

**Evidence and repro.**

- Browser, dark colour scheme, 1280 px: open `/theory/oop-principles/encapsulation-abstraction/`. Computed style of the first inline `main code` is `color: rgb(243,244,246)` on `background: rgb(243,244,246)`.
- `apps/portal/src/components/content/MarkdownRenderer.tsx:9` sets `prose-code:bg-gray-100` with no dark override, while `.dark` prose colours in `src/app/globals.css:39-62` turn the text light.

**Root cause.** A light background utility has no `dark:` counterpart.

**Files.** `apps/portal/src/components/content/MarkdownRenderer.tsx`, `apps/portal/tests/` (new test file `tests/dark-inline-code.test.mjs`)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `MarkdownRenderer.tsx`, add `dark:prose-code:bg-gray-800` next to `prose-code:bg-gray-100`.
2. Check that fenced blocks are unchanged: they use `.prose code[data-theme*=" "]` rules in `globals.css:137-145`. If a fenced block gains a grey box in dark mode, add `.dark .prose pre > code { background: transparent; }` to `globals.css`.
3. Add a source test: read `MarkdownRenderer.tsx` and assert the class string contains both `prose-code:bg-gray-100` and `dark:prose-code:bg-gray-800`.

**Acceptance.**

- Manual: serve the build, switch the theme button to dark, open the page above. The words `public`, `private`, `protected` are readable in the table.
- Open `/lld/parking-lot/` in dark and light: fenced code blocks look the same as before.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-002

**Mobile menu drawer is clipped to the header height**

Severity P0 | Tier T2 | Effort 3 h | Area: Mobile navigation | Depends on: none

**Problem.** On phones the menu opens as a strip as tall as the header. Only 1 of 15 links can be tapped, so there is no section navigation on mobile.

**Evidence and repro.**

- Browser 360x740: tap the menu button on `/`. `#mobile-drawer` measures 60 px tall with `scrollHeight` 854. At 700 px wide it measures 116 px.
- `src/components/layout/AppShell.tsx:26` gives `<header>` the class `backdrop-blur`; `AppShell.tsx:28` renders `<MobileNav>` inside it; `MobileNav.tsx` renders `<div className="fixed inset-0 z-40 md:hidden">`.

**Root cause.** CSS `backdrop-filter` makes the header the containing block for `position: fixed` children, so `inset-0` means "the header box", not the viewport.

**Files.** `apps/portal/src/components/layout/MobileNav.tsx`, `apps/portal/tests/site-mobile-contract.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `MobileNav.tsx` import `createPortal` from `react-dom` (already a dependency).
2. Tried in the browser: moving the drawer element to `document.body` changes its height from 60 to 740 px.
3. Render the drawer block with `{isOpen && createPortal(<div className="fixed inset-0 z-40 md:hidden">...</div>, document.body)}`. `isOpen` is only true after a click, so `document` always exists. Keep the toggle button where it is.
4. Add `role="dialog" aria-modal="true" aria-label="Site menu"` to `#mobile-drawer`.
5. Lock page scroll while open: in a `useEffect` keyed on `isOpen`, set `document.body.style.overflow = "hidden"` and restore the old value in the cleanup.
6. When the drawer closes by Escape or the close button, return focus to the toggle button (keep a `useRef` on it).
7. In `site-mobile-contract.test.mjs` assert the source contains `createPortal(` and `document.body`.

**Acceptance.**

- Manual at 360x740: the drawer fills the screen height, all section links plus Progress, Flashcards and Resources are reachable by scrolling inside the drawer, the page behind does not scroll, Escape closes it.
- DevTools console with the drawer open: `document.getElementById('mobile-drawer').getBoundingClientRect().height === window.innerHeight` is `true`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-003

**12 of 41 interactive quizzes show no answer options**

Severity P0 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: WG-004

**Problem.** Those quizzes show question text but no buttons, and Submit stays disabled. About 347 questions cannot be answered.

**Evidence and repro.**

- Browser: every question card on these pages has zero buttons: ai-coding-interview (24), binary-search (32), bit-manipulation (20), caching-strategies (20), design-patterns (50), graph-algorithms (20), intervals-sweepline (20), lld-interview-framework (25), lld-projects (52), monotonic-stack (20), sliding-window (32), two-pointers (32). Numbers are question counts. URL form: `/quizzes/<name>/`.
- `src/content/quiz-parser.ts` matches options with `^([A-Z])[\)\.]\s+(.*)`. Those files write options as `**A)** text` (988 lines), `- **A)** text` (320) or `- A) text` (80).

**Root cause.** The option regex accepts only the bare `A) text` form.

**Files.** `apps/portal/src/content/quiz-parser.ts`, `apps/portal/tests/quiz-options.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `parseQuizFile`, replace the option regex with `/^(?:[-*]\s+)?(?:\*\*)?([A-Z])[\)\.](?:\*\*)?\s+(.*)/`.
2. Strip a trailing bold marker or two trailing spaces from the captured text with `.trim()`; keep inner Markdown.
3. Do not edit the quiz Markdown files.
4. Add a test that parses every `quizzes/*-quiz.md` file (follow how existing tests import TypeScript content modules; see `tests/*quiz*.test.mjs`) and asserts: each question has at least 2 options and the answer letter from the matching file in `quizzes/answers/` is one of the options (needs WG-004).
5. Tried on a scratch copy: with this regex all 41 quizzes and 1214 questions have options (347 had none before).

**Acceptance.**

- `npm run test` passes with the new test.
- Manual: `/quizzes/binary-search/` shows 4 buttons per question; answer all 32, press Submit Quiz, a score appears.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-004

**Quizzes mark correct answers wrong because the answer key is not parsed**

Severity P0 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: none

**Problem.** On the API Gateway Rate Limiting and LLD Machine Coding quizzes every answer is graded wrong. Six more quizzes will do the same as soon as their option buttons are fixed.

**Evidence and repro.**

- Browser on `/quizzes/lld-machine-coding/`: choose the option named by the answer key for all 20 questions and submit. Stored score: 0/20.
- Running `parseAnswerKey` over every `quizzes/answers/*-answers.md`: eight keys yield no answers at all (229 questions). Two of those quizzes show buttons today (api-gateway-rate-limiting 23, lld-machine-coding 20); six show none until WG-003 (ai-coding-interview, caching-strategies, design-patterns, graph-algorithms, lld-projects, monotonic-stack).
- `src/content/quiz-parser.ts` accepts only `**Answer: B**` or `**Answer: B)**`. The files also write `**Answer: D) Token Bucket**`, `**Answer:** B) text` and `**Answer:** C`.

**Root cause.** The answer regex covers two of the five formats in use.

**Files.** `apps/portal/src/content/quiz-parser.ts`, `apps/portal/tests/quiz-answers.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `parseAnswerKey` replace the two `ansMatch` patterns with `/^\*\*Answer:?(?:\*\*)?\s*:?\s*(?:\*\*)?([A-Z])(?:[\)\.:]|\*\*|\s*$)/i`.
2. Do not edit the quiz or answer Markdown.
3. Add a test that parses every quiz with its answer file and asserts each question's answer is one of its option letters.
4. Ship this together with WG-003. On its own it fixes the two live quizzes; WG-003 on its own would leave 6 quizzes scoring everything wrong.
5. Tried on a scratch copy with the WG-003 change: all 1214 questions get a usable answer and no previously parsed answer changes.

**Acceptance.**

- The new test passes (after WG-003).
- Answering `/quizzes/lld-machine-coding/` from the key scores 20/20.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-005

**There is no way to reset anything**

Severity P1 | Tier T2 | Effort 5 h | Area: Progress and reset | Depends on: WG-006, WG-026

**Problem.** A learner cannot clear progress, flashcard schedules, quiz attempts or learning-path ticks. Only single rows can be removed on `/progress`.

**Evidence and repro.**

- `/progress/` buttons are only Export JSON, Import JSON and per-row Remove.
- Flashcard deck buttons: Review due, Shuffle, Export Anki TSV, Again, Hard, Good, Easy, Prev, Next. No reset.
- `/learning-paths/` has checkboxes and no buttons. Quiz pages have no clear-history action.

**Root cause.** No reset functions exist. State lives in several `localStorage` key families: `sdp-progress`, `flashcard-progress-<deck>`, the `reviews` field inside `sdp-progress` (SM-2 schedules, see `loadReviews`/`saveReview` in `FlashcardViewer.tsx:24-50`), `quiz-progress-<slug>`, `learning_path_progress_<id>`, `sdp-theme`.

**Files.** `apps/portal/src/components/progress/ProgressDashboard.tsx`, `apps/portal/src/components/progress/reset-storage.ts` (new), `apps/portal/src/app/flashcards/[deck]/FlashcardViewer.tsx`, `apps/portal/src/components/quiz/QuizRunner.tsx`, `apps/portal/src/components/learning-paths/LearningPathCard.tsx`, `apps/portal/tests/reset-storage.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Create `reset-storage.ts` with pure functions that take a `Storage` object: `resetAll(storage)`, `resetDeck(storage, deckId)`, `resetQuiz(storage, slug)`, `resetPath(storage, pathId)`. `resetAll` removes every key from the families above except `sdp-theme`. `resetDeck` also deletes that deck's entries from `sdp-progress.reviews.cards` (keys are built by `reviewKey(deckId, cardId)`).
2. Add a `Reset all progress` button on `/progress` next to Import. Use `window.confirm` with text that says it cannot be undone and suggests Export JSON first.
3. Add `Reset this deck` in `FlashcardViewer`, `Clear attempts` in `QuizRunner` (visible when `attempts.length > 0`) and `Reset path` in `LearningPathCard`, each with a confirm and an in-memory state reset so the screen updates without reload.
4. Wrap storage access in `try/catch`; do not change any key name.

**Acceptance.**

- Unit test: fill a fake Storage object with one key of each family plus `sdp-theme` and one unrelated key; after `resetAll` only those two remain.
- Manual: mark an article complete, grade a card, submit a quiz, tick a path item; press Reset all; all four show empty without a manual reload.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-006

**Bad localStorage values crash whole pages**

Severity P1 | Tier T1 | Effort 3 h | Area: Resilience | Depends on: none

**Problem.** If a stored value is valid JSON of the wrong shape (for example `null`), the page is replaced by "Application error: a client-side exception has occurred".

**Evidence and repro.**

- Browser: set `localStorage['quiz-progress-distributed-systems-core']='null'` and reload that quiz: application error.
- Set `localStorage['learning_path_progress_junior']='null'` and reload `/learning-paths/`: application error.
- `QuizRunner.tsx:25-31`, `LearningPathCard.tsx:13-18`, `FlashcardViewer.tsx:68-75`, `FlashcardCatalog.tsx:32-40` use `JSON.parse` results without checking the type. `loadQuizAttempts` in `src/app/quizzes/quiz-results.ts:54` already does it right.

**Root cause.** `try/catch` only covers invalid JSON, not wrong types.

**Files.** `apps/portal/src/lib/safe-storage.ts` (new), the four components listed in Evidence, `apps/portal/tests/safe-storage.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add `readArray<T>(key, isItem)` and `readRecord(key)` helpers that return `[]` or `{}` when the value is missing, unparsable, `null`, or the wrong type, and never throw (also when `localStorage` itself is blocked).
2. Use them in the four call sites. In `QuizRunner` call the existing `loadQuizAttempts(quiz.slug)` and additionally keep only attempts whose `missed` is an array.

**Acceptance.**

- Unit test each helper with `null`, `"x"`, `{}`, `[null]`, broken JSON.
- Manual: repeat both repro steps; the pages render with empty state.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-007

**Retry/Review missed only shows an empty quiz**

Severity P1 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: WG-003

**Problem.** After a quiz, pressing `Retry/Review missed only` removes every question and the score panel, and there is no button to get back.

**Evidence and repro.**

- Browser on `/quizzes/ai-coding-interviews/`: submit, press the button: 0 question cards.
- `QuizRunner.tsx:127-131` sets `showMissedOnly` and also `setSubmitted(false)`; `:77` defines `currentAttempt = submitted ? ... : null`; the list filter at `:142` uses `currentAttempt?.missed`.

**Root cause.** The missed list is read from `currentAttempt`, which becomes null at the moment it is needed. The `Show all questions` button lives inside the panel that is shown only when submitted.

**Files.** `apps/portal/src/components/quiz/QuizRunner.tsx`, `apps/portal/tests/quiz-retry.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add state `const [retryIds, setRetryIds] = useState<number[] | null>(null)` and remove `showMissedOnly`.
2. On press: `setRetryIds(currentAttempt.missed); setSubmitted(false);` and clear only the answers for those ids.
3. Filter questions with `retryIds === null || retryIds.includes(q.id)`.
4. Show a `Show all questions` button above the list whenever `retryIds !== null`; it sets `retryIds` to null.
5. A retry submission must not be saved as a full attempt. Add `const [retryResult, setRetryResult] = useState<{correct: number; total: number} | null>(null)`. In `handleSubmit`, when `retryIds !== null`, set `retryResult` and do not push to `attempts` or `localStorage`.
6. The score panel reads `attempts[attempts.length - 1]`, so without a change it would show the old full score: when `retryResult` is set, render `x of y missed now correct` instead of that panel. Clear `retryResult` when a retry starts and on `Show all questions`.
7. Update `handleSelect`, `handleSubmit` and the `disabled=` props that referenced `showMissedOnly`.

**Acceptance.**

- Manual: answer a quiz with 2 wrong answers, submit, press retry: exactly 2 cards, both selectable; submit: feedback for 2; `Show all questions` restores the full list.
- Best score on `/quizzes` is unchanged by the retry.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-008

**High scores can be labelled "Needs Work" or get no label**

Severity P1 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: none

**Problem.** Some scores match no band. The best-score badge then falls back to the last band (`Needs Work`), and the result panel shows no assessment.

**Evidence and repro.**

- `quizzes/README.md:128` writes `90%+`; the parser does `'90+'.split('-').map(Number)` which gives `NaN`, so 36 to 40 out of 40 on Distributed Systems Core match nothing.
- Integer bounds leave gaps between bands: HLD Concepts 66/74 (89.2 %), 55/74, 44/74; HLD Projects 32/54, 40/54; LLD Projects 31/52; every 32-question coding quiz at 19/32.
- `bandForScore` in `src/app/quizzes/quiz-results.ts:17` and `src/components/quiz/QuizRunner.tsx:80-90` duplicate the matching logic.

**Root cause.** Bands are matched as closed integer ranges against a fractional percentage, and the `N%+` form is not parsed.

**Files.** `apps/portal/src/app/quizzes/quiz-results.ts`, `apps/portal/src/components/quiz/QuizRunner.tsx`, `apps/portal/tests/quiz-results.test.mjs` (new) (existing or new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `bandForScore`, derive each band's lower bound with `parseFloat(band.percentage)` (works for `90-100%` and `90%+`).
2. Pick the band with the largest lower bound that is `<= percentage`; if none, the band with the smallest lower bound.
3. Delete the duplicate loop in `QuizRunner.tsx` and use `const band = currentAttempt ? bandForScore(quiz.bands, currentAttempt.score, currentAttempt.total) : null`. It can be null, so render the band label only inside `{band && (...)}` (TypeScript strict).

**Acceptance.**

- Test: for every quiz total from 20 to 74 and every score 0..total, a band is returned and the band lower bound is <= the percentage.
- 40/40 on Distributed Systems Core shows `Staff+ Level`; 66/74 on HLD Concepts shows `Good`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-009

**Export/Import leaves out flashcard marks, quiz attempts and learning-path ticks**

Severity P1 | Tier T2 | Effort 4 h | Area: Progress and reset | Depends on: WG-006

**Problem.** A learner who exports before changing device loses quiz history, deck percentages and path ticks. Article completion and SM-2 review schedules are kept.

**Evidence and repro.**

- Browser: with `flashcard-progress-x`, `quiz-progress-y` and `learning_path_progress_z` set, Export JSON produces only `{"version":1,"completed":{},"legacyCompleted":{}}`.

**Root cause.** `validateProgressFile`/`importProgress` and the export in `ProgressDashboard.tsx` handle only the `sdp-progress` schema (`src/lib/progress-schema.ts`).

**Files.** `apps/portal/src/lib/progress-schema.ts`, `apps/portal/src/components/progress/use-progress.ts`, `apps/portal/src/components/progress/ProgressDashboard.tsx`, `apps/portal/tests/` (progress export tests)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Keep `version: 1` files importable. Add an optional field `extras: Record<string,string>` holding raw values of keys that start with `flashcard-progress-`, `quiz-progress-`, `learning_path_progress_`. (`reviews` is already exported by `serializeProgressExport`, `progress-schema.ts:313`.)
2. On import accept only those prefixes, only string values that `JSON.parse`, and cap total size (for example 2 MB). Merge = imported key wins only if the key is missing locally; Replace = remove local keys of those prefixes first.
3. Show the merge/replace confirm (`ProgressDashboard.tsx:87`) when there is anything to lose: `completedCount > 0 || Object.keys(progress.reviews?.cards ?? {}).length > 0 || <any local extras key exists>`.

**Acceptance.**

- Test: export, clear, import gives identical storage. A version 1 file without `extras` still imports. A file with key `sdp-theme` or `evil` in `extras` is ignored.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-010

**Article table of contents scrolls away instead of staying on screen**

Severity P1 | Tier T1 | Effort 1 h | Area: Scroll | Depends on: none

**Problem.** The right-hand contents list is meant to be sticky but leaves the screen as soon as the reader scrolls, on every article page.

**Evidence and repro.**

- Browser 1280x800 on `/hld/url-shortener/`, scroll to y=6000: the contents box top is at -5755 px.
- `src/components/content/Toc.tsx:50` puts `lg:self-start` on the `<aside>`; the sticky child at `:51` has the same height as its parent. Parent row: `ContentArticlePage.tsx:89` `lg:flex lg:items-start`.

**Root cause.** A sticky element can only move inside its parent. The parent is only as tall as the sticky box.

**Files.** `apps/portal/src/components/content/Toc.tsx`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Change the `<aside>` class `lg:self-start` to `lg:self-stretch`. Keep the inner `sticky top-16` div. Tried in the browser: the box top after scrolling moves from -5755 px to 64 px.
2. Change `top-16` to `top-20` and `max-h-[calc(100vh-5rem)]` to `max-h-[calc(100vh-6rem)]` so it clears the 61 px header.
3. Make the active link visible inside the box: in the effect that sets `activeId`, call `element.scrollIntoView({ block: "nearest" })` on the active `<a>` (scroll only the contents box).
4. At page bottom set the last heading active (when `window.innerHeight + window.scrollY >= document.body.scrollHeight - 2`).

**Acceptance.**

- Manual at 1280 px: after scrolling to the middle and bottom of a long page the list is still visible and the highlighted item matches the section on screen.
- DevTools: `document.querySelector('aside .sticky').getBoundingClientRect().top` stays about 80 after scrolling.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-011

**Headings on resource and reveal pages have no ids, so in-page links do nothing**

Severity P1 | Tier T1 | Effort 3 h | Area: Links | Depends on: none

**Problem.** Study plans and other resource pages have tables of contents that do not jump anywhere.

**Evidence and repro.**

- Export scan: `/resources/study-plans/topic-based-plan/` has 45 headings, 0 with `id`, 11 broken in-page anchors.
- `src/app/resources/[category]/[resource]/page.tsx:66` calls `demoteHeadings(html)` instead of the outline builder used by articles.

**Root cause.** Heading ids are added only inside `buildArticleOutline` (`src/content/heading-anchors.ts`), which resource, reveal and quiz Markdown views do not use.

**Files.** `apps/portal/src/content/heading-anchors.ts`, `apps/portal/src/app/resources/[category]/[resource]/page.tsx`, `apps/portal/src/app/reveal/quiz-answer/[quiz]/page.tsx`, `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx`, `apps/portal/tests/site-anchors.test.mjs` (new), `apps/portal/tests/site-reading-layout.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In resource pages replace the `demoteHeadings(html)` call with `buildArticleOutline([{ html }])` and render the returned html (copy the call shape from `ContentArticlePage.tsx:69`). `buildArticleOutline` already demotes headings.
2. Reveal pages print no `h1` of their own, so they must not demote: add an option `{ demote: false }` (default `true`) to `buildArticleOutline` and pass it from both reveal pages.
3. `tests/site-reading-layout.test.mjs:113-121` asserts that the resource page calls `demoteHeadings(`; update that contract to accept `buildArticleOutline(`.
4. Emoji headings: authors write anchors the GitHub way (`#-design-patterns-deep-dive`, leading hyphen; `%EF%B8%8F` variants). Those are fixed by WG-029, which runs after this task.
5. Add a test over `out/resources/` and `out/reveal/` that each heading has an `id`, and that plain (non-emoji) `#x` links match one (skip with a clear message only when `out/` is absent).

**Acceptance.**

- After build the test passes.
- Manual: a plain anchor on a resource page scrolls to its heading (emoji ones follow in WG-029).

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-012

**CONCEPTS.md links land on the Theory hub at anchors that do not exist**

Severity P1 | Tier T2 | Effort 3 h | Area: Content mapping | Depends on: WG-011, WG-029

**Problem.** Study plans and cheatsheets say "CONCEPTS.md - Caching" and open `/theory/#...`, which has none of those sections. The quick-reference content itself is not on the site.

**Evidence and repro.**

- Export scan: 16 links with `href=".../theory/#..."`, for example on `/resources/study-plans/1-month-plan/` (`#choosing-a-database`, `#component-quick-reference`, `#choosing-a-caching-strategy`).
- `src/content/resource-links.ts` `rootDocRoute` maps `CONCEPTS` to `/theory`.

**Root cause.** Root document `CONCEPTS.md` has no page of its own.

**Files.** `apps/portal/src/app/concepts/page.tsx` (new), `apps/portal/src/content/resource-links.ts`, `apps/portal/src/content/route-manifest.ts`, `apps/portal/tests/resource-links.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a route `/concepts` that renders root `CONCEPTS.md` with heading ids (reuse the resource page loader and `buildArticleOutline`). Do not put it under `/resources/`: `assertSafeRoute` (`route-manifest.ts`) and `forbiddenResourcePath` (`resource-links.ts:134-144`) reject any `/resources/<x>` that is not a public category.
2. Add `concepts` to `PUBLIC_ROUTE_ROOTS` in `route-manifest.ts` and `PORTAL_ROUTE_ROOTS` in `resource-links.ts`.
3. Point `rootDocRoute("CONCEPTS")` to that route.
4. Register the route in `route-manifest.ts` so sitemap, search and breadcrumbs know it. Link it from the Resources hub.

**Acceptance.**

- Clicking each of the 16 links lands on the named section.
- Anchor test from WG-011 is extended to cross-page `#` links and passes.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-013

**Hundreds of in-site document links leave the site for GitHub**

Severity P1 | Tier T1 | Effort 4 h | Area: Content mapping | Depends on: none

**Problem.** Readers clicking a related document are sent to raw GitHub although the portal already renders many of those documents.

**Evidence and repro.**

- Export scan: 443 `github.com/.../blob/main/...` links on 137 pages. 54 are `STRONG-ANSWER.md` (52 of them LLD), 34 flashcard decks, 17 `solutions/`, 33 code files, 99 problem-bank (see WG-014), 147 other `.md`.
- `src/content/resource-links.ts:67-80`: the LLD list omits `STRONG-ANSWER` (the LLD page renders it as a tab); `GENAI_PROJECT_DOCS` lists only README, PROBLEM, DESIGN, APPROACH although GenAI pages render RUBRIC, PITFALLS, FOLLOW-UPS, COMPARISON, STRONG-ANSWER, INTERVIEW-GUIDE, INTERVIEW-QA.

**Root cause.** Hand-kept allow-lists in `resource-links.ts` drifted from what the pages render.

**Files.** `apps/portal/src/content/resource-links.ts`, `apps/portal/tests/resource-links.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add `STRONG-ANSWER` to `LLD_PROJECT_DOC_NAMES`.
2. Make `GENAI_PROJECT_DOCS` (include `CODE-WALKTHROUGH`) match the `key` lists in `app/genai/lld/[project]/page.tsx` and `app/genai/hld/[project]/page.tsx`; do the same for genai concepts (`ADVANCED-RAG`, `RAG-EVALUATION`, `INTERVIEW-QA`) and coding topic `PROBLEMS.md`.
3. Map `flashcards/README.md` to `/flashcards`, `flashcards/AGENTS.md` to null, `flashcards/<deck>.md` to `/flashcards/<deck>` when `fileExists` says the deck file exists, and `quizzes/answers/<slug>-answers.md` to `/reveal/quiz-answer/<slug>` when both the quiz and the answer file exist. Use only `fileExists`: tests transpile `resource-links.ts` alone with a stubbed loader, so it cannot import the route manifest. Add `flashcards`, `learning-paths`, `reveal`, `start` to `PORTAL_ROUTE_ROOTS`.
4. `tests/resource-links.test.mjs:257-275` expects the flashcard link to go to GitHub; update it.
5. Add a test that, for every document rendered by a page loader, `repoPathToPortalRoute` returns a route (not null).

**Acceptance.**

- After build, `grep -rho 'blob/main/[^"#]*STRONG-ANSWER.md' apps/portal/out --include=index.html | wc -l` prints 0.
- The total GitHub blob link count drops; record the new number in the PR.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-014

**Coding problem bank and topic-pack sub-pages are not on the site**

Severity P1 | Tier T3 | Effort 1-2 days | Area: Content mapping | Depends on: WG-013

**Problem.** The largest block of coding content has no page: 277 Markdown files in `05-coding-problems/problem-bank`, and the 8 numbered sub-pages in each of 10 topic packs (80 files: backtracking, bfs-dfs, binary-search, dynamic-programming, greedy, heap-priority-queue, sliding-window, trie, two-pointers, union-find).

**Evidence and repro.**

- `find 05-coding-problems/problem-bank -name '*.md' | wc -l` gives 277.
- Each pack already has a page at `/coding/<pack>/` that shows only its `README.md`; `01-*.md` to `08-*.md` have no route.
- The built site links to problem-bank files on GitHub 99 times.

**Root cause.** `registry.ts` creates one page per topic folder from `README.md` and `PROBLEMS.md` only, and skips `CODING_SUPPORT_DIRS` (`problem-bank`, `collections`).

**Files.** `apps/portal/src/content/registry.ts`, `apps/portal/src/content/coding-topic.ts`, `apps/portal/src/app/coding/` (new nested routes), `apps/portal/src/content/route-manifest.ts`, `apps/portal/src/content/resource-links.ts`, `apps/portal/tests/`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Plan first (T3): decide URL shape (suggested `/coding/practice/<topic>/<problem>` for problem-bank and `/coding/<pack>/<page>` for pack sub-pages). Keep the existing `/coding/<topic>` pages; do not create a second page for a pack README.
2. Merge duplicates in the UI: where a numbered topic and an unnumbered pack cover the same subject, link the pack from the numbered topic page as `Deep dive`.
3. Then (T1/T2) add loaders, `generateStaticParams`, index pages with prev/next, manifest and link mapping.
4. Watch the export size (`out/` is already 261 MB); GitHub Pages limit is 1 GB.

**Acceptance.**

- Every problem-bank and pack Markdown file has a route and appears in an index page.
- Build succeeds; `npm run check:export` passes; problem-bank GitHub links drop to 0.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-015

**Section guides and extra project documents are not rendered**

Severity P1 | Tier T2 | Effort 1 day | Area: Content mapping | Depends on: WG-013

**Problem.** Key study material exists in the repo but has no page: the "how to approach" and framework guides, and extra project documents.

**Evidence and repro.**

- No route renders `02-lld-projects/HOW-TO-APPROACH.md`, `02-lld-projects/INTERVIEW-QA.md`, `03-hld-concepts/TECHNOLOGY-SELECTION.md`, `04-hld-projects/DESIGN-TEMPLATE.md`, `06-genai-systems/GENAI-SD-FRAMEWORK.md`, `06-genai-systems/CLASSIC-VS-GENAI.md`, `06-genai-systems/PITFALLS.md`.
- HLD pages have no Code Walkthrough tab: 7 `CODE-WALKTHROUGH.md` and 2 `CAPACITY.md` files under `04-hld-projects` are unrendered (`app/hld/[project]/page.tsx:60-71`).

**Root cause.** Only files inside subfolders with fixed names are discovered (root `AGENTS.md`, Portal Sync).

**Files.** `apps/portal/src/content/registry.ts`, `apps/portal/src/app/hld/[project]/page.tsx`, section hub pages under src/app/{lld,hld,hld-concepts,genai}/page.tsx, a new guide route under src/app/guides, `apps/portal/src/content/types.ts`, `apps/portal/src/content/resource-links.ts`, `apps/portal/src/content/route-manifest.ts`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. HLD first (small): add `walkthrough: string | null;` and `capacity: string | null;` to `HLDProject["docs"]` in `src/content/types.ts:68-79`, fill them in the HLD registry `docs` (copy the LLD `walkthrough` line at `registry.ts:132`), show them in the HLD page `docEntries`/`depthEntries`, and add `CAPACITY` to `HLD_PROJECT_DOCS` in `resource-links.ts`.
2. Add one route `/guides/<name>` (not under `/resources/`, which the route guards reject) that renders an explicit list of guide files; add `guides` to `PUBLIC_ROUTE_ROOTS` and `PORTAL_ROUTE_ROOTS`; add a `Guides` card block at the top of each section hub.
3. Extend `resource-links.ts` so links to these files stay in the portal.

**Acceptance.**

- Each listed file opens inside the site and is linked from its section hub.
- `npm run test` and `npm run check:export` pass.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-016

**Long project pages have no document-level navigation**

Severity P1 | Tier T2 | Effort 1 day | Area: Sub-content navigation | Depends on: WG-010

**Problem.** A project page stacks Problem, Design, Approach, Code, Diagrams, Rubric and more. The contents list is one flat list of headings and is hidden below 1024 px.

**Evidence and repro.**

- Export scan on `/hld/url-shortener/`: 192 entries in the contents list, none of them `Problem`, `Design`, `Approach`, `Code` or `Diagrams`.
- `Toc.tsx:50` is `hidden lg:block`, so phones and tablets get no contents at all.

**Root cause.** `buildArticleOutline` returns headings only; document sections are not outline entries, and there is no small-screen variant.

**Files.** `apps/portal/src/content/heading-anchors.ts`, `apps/portal/src/components/content/ContentArticlePage.tsx`, `apps/portal/src/components/content/Toc.tsx`, `apps/portal/tests/site-reading-layout.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Emit a top-level outline entry for each document section (tab label), plus `Code` and `Diagrams`, with stable ids (`code`, `page-diagrams` already exist).
2. In `Toc`, group headings under their document entry; keep only the active group expanded.
3. Below `lg`, render the same data as a `<details><summary>On this page</summary>...</details>` block above the article (no new dependency).
4. Add `scroll-margin-top: 5rem` for `#code`, `#page-diagrams` and section containers in `globals.css`.
5. `tests/site-reading-layout.test.mjs` pins this contract (lines 174-184, 222-251, 290-296): every contents link must point at an `h3`/`h4` id, and exact strings such as `<Toc items={tocHeadings} />` and `hidden lg:block` are asserted. Put each new section id on a heading element, and update those assertions on purpose for grouped entries and the `<details>` block.

**Acceptance.**

- At 1280 px the list shows document groups; clicking `Code` jumps to the code block below the header.
- At 360 px `On this page` opens and every link lands with its heading visible.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-017

**Theory area pages are not linked from the Theory hub, and GenAI sub-index URLs are 404**

Severity P1 | Tier T2 | Effort 4 h | Area: Navigation | Depends on: none

**Problem.** Sub-levels of the content tree cannot be browsed: area pages exist but the hub does not link to them, and `/genai/concepts/`, `/genai/lld/`, `/genai/hld/` are missing although breadcrumbs name them.

**Evidence and repro.**

- Export scan: `/theory/` main content has 0 links to `/theory/<area>/`.
- `/genai/concepts/`, `/genai/lld/`, `/genai/hld/` return 404. On `/genai/concepts/<x>/` the breadcrumbs `GenAI` and `Concepts` both point to `/genai/`.

**Root cause.** Hub pages list leaf articles only; no index routes exist for the three GenAI groups.

**Files.** `apps/portal/src/app/theory/page.tsx`, `apps/portal/src/app/patterns/page.tsx`, `apps/portal/src/app/resources/page.tsx`, `apps/portal/src/app/genai/{concepts,lld,hld}/page.tsx` (new), `apps/portal/src/lib/breadcrumbs.ts`, `apps/portal/src/components/content/ContentSection.tsx`, `apps/portal/src/content/route-manifest.ts`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Make each area heading on the Theory hub a link to its area page. `ContentSection` takes `title?: string`, so add an optional `titleHref?: string` prop and wrap the title in a `Link` when it is set. Check the Patterns and Resources hubs the same way.
2. Add three GenAI index pages (copy the list part of `app/genai/page.tsx`).
3. Once they exist, remove the `"/genai/concepts": "/genai"` entry from `CRUMB_ALIASES` in `src/lib/breadcrumbs.ts`; update breadcrumb tests if they expect the alias.

**Acceptance.**

- All three URLs return 200 and list their items.
- Every `/theory/<area>/` is reachable from `/theory/` in one click.
- `npm run check:export` passes.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-018

**Level check can recommend "Mid" but there is no Mid learning path**

Severity P1 | Tier T2 | Effort 4 h | Area: Planners | Depends on: none

**Problem.** `/start` assesses Junior, Mid, Senior or Staff. `/learning-paths` offers Junior, Senior, Staff and GenAI only, so Mid learners hit a dead end.

**Evidence and repro.**

- `src/components/start/level-assessment.tsx:6` and `:72` produce `Mid`.
- `src/components/learning-paths/LearningPathData.ts` has ids `junior` (line 26), `senior` (121), `staff` (183), `genai` (243).

**Root cause.** The path data was never extended for Mid.

**Files.** `apps/portal/src/components/learning-paths/LearningPathData.ts`, `apps/portal/src/components/start/level-assessment.tsx`, `apps/portal/tests/learning-paths.test.mjs` (new), `apps/portal/tests/site-learning-paths-claims.test.mjs`, `apps/portal/src/app/learning-paths/page.tsx`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a `mid` path between junior and senior with the same object shape; choose items from existing routes only (theory, patterns, mid-level LLD and HLD from `unit-levels.ts`).
2. Make each level result on `/start` link to `/learning-paths/#<id>` and give each card that `id`.
3. `tests/site-learning-paths-claims.test.mjs` asserts the ids are exactly `junior, senior, staff, genai` (two tests, lines 8-36) and that the page never says `Mid`. Update those assertions to include `mid`, and mention Mid in the blurb of `src/app/learning-paths/page.tsx`.

**Acceptance.**

- Test: every level returned by the assessment has a path, and every `href` in the path data exists in the route manifest.
- Manual: answer the assessment to get Mid; the button opens the Mid path.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-019

**60-day and 90-day plans list file paths as text instead of links**

Severity P1 | Tier T1 | Effort 3 h | Area: Planners | Depends on: WG-013

**Problem.** The two longest planners cannot be followed on the site: no item is clickable.

**Evidence and repro.**

- `resources/study-plans/60-day-plan.md` has 0 Markdown links and 56 backtick paths; `90-day-plan.md` has 0 links and 28. The 1-week plan has 32 links.

**Root cause.** These files were written as path lists.

**Files.** `resources/study-plans/60-day-plan.md`, `resources/study-plans/90-day-plan.md`, `resources/README.md`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Read `resources/AGENTS.md` if present. Turn each backtick path into a relative link, `[Title](../../00-theory/...)`, only when the target exists.
2. Where the target does not exist, leave text and list it in the PR.
3. Run `python3 -B scripts/check_markdown_links.py` from the repo root.

**Acceptance.**

- Link check passes.
- On the built 60-day and 90-day pages every task item is a working link.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-020

**54 export checks are skipped in CI because tests run before the build**

Severity P1 | Tier T1 | Effort 1 h | Area: CI | Depends on: none

**Problem.** The tests that check the built site print "not built; export check skipped" and pass. Broken exports can be deployed.

**Evidence and repro.**

- `.github/workflows/portal-pages.yml` runs `test`, then `lint`, then `build`. `.github/workflows/repo-smoke.yml` also tests before building.
- With `out/` moved away, `node --test tests/*.test.mjs` exits 0 with 12 skipped tests and 54 "not built" messages.

**Root cause.** Step order, plus tests that treat a missing `out/` as success.

**Files.** `.github/workflows/portal-pages.yml`, `.github/workflows/repo-smoke.yml`, tests that guard on `out`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In both workflows move the `Run portal tests` step after the build step (keep `GITHUB_PAGES=true` for the Pages build).
2. Set `env: PORTAL_REQUIRE_EXPORT: "1"` on that step; add a tiny helper in `tests/` that throws when the variable is set and `out/` is missing, and use it in the guarded tests.
3. Check whether any workflow contract test asserts the old step order and update it.

**Acceptance.**

- CI log shows no "export check skipped" line.
- Removing `out/` and running with `PORTAL_REQUIRE_EXPORT=1` fails.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-021

**Answer keys, solutions and draft stubs appear in search and sitemap**

Severity P1 | Tier T1 | Effort 3 h | Area: Search and SEO | Depends on: none

**Problem.** Searching for a topic returns spoiler pages (`/reveal/...`), and search engines are invited to index them.

**Evidence and repro.**

- Browser search `answer key design patterns` returns `/reveal/quiz-answer/design-patterns/` first and more `/reveal/` pages; `url shortener` returns `/reveal/solution/hld/url-shortener/` second.
- Export scan: all 145 `/reveal/` pages carry `data-pagefind-body`. `src/app/sitemap.ts` maps every manifest route with no filter.

**Root cause.** `MarkdownRenderer` always marks its content searchable; the sitemap has no exclusion list.

**Files.** `apps/portal/src/components/content/MarkdownRenderer.tsx`, `apps/portal/src/app/reveal/**/page.tsx`, `apps/portal/src/app/sitemap.ts`, `apps/portal/src/content/search-index.ts`, `apps/portal/tests/site-search.test.mjs`, `apps/portal/tests/site-seo.test.mjs`, `apps/portal/src/components/content/ContentArticlePage.tsx`, `apps/portal/src/lib/page-metadata.ts`, `apps/portal/src/lib/article-metadata.ts`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a prop `searchable = true` to `MarkdownRenderer`; when false, do not set `data-pagefind-body` (note `RevealPanel` must still find the article; check its selector).
2. Pass `searchable={false}` on reveal pages. Draft pages render `ContentArticlePage`, so give that component a `searchable` prop that it forwards to `MarkdownRenderer`.
3. `pageMetadata` (`src/lib/page-metadata.ts`) and `buildArticleMetadata` (`src/lib/article-metadata.ts`) have no `robots` argument: add an optional one and pass `{ index: false, follow: true }` for reveal, draft and coming-soon pages.
4. Filter reveal, draft and coming-soon routes out of `sitemap.ts` (reuse the draft list that `search-index.ts` uses).
5. `tests/site-seo.test.mjs:438-503` samples exported pages and expects each canonical URL in the sitemap; make that loop skip `noindex` pages and assert they carry the robots meta instead.

**Acceptance.**

- `grep -l data-pagefind-body apps/portal/out/reveal -r | wc -l` prints 0.
- `sitemap.xml` contains no `/reveal/` URL.
- Reveal buttons still show answers.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-022

**Explanation lines overwrite one correct answer and 113 explanations never show**

Severity P1 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: WG-004

**Problem.** On AI Coding Interviews, question 9 is graded against the wrong letter and explanations are attached to the wrong questions. Three more quizzes show no explanations at all.

**Evidence and repro.**

- `parseAnswerKey` on `ai-coding-interviews-answers.md`: question 9 parses as `A` although the key lists `9. B`. The explanation line `9. A phased sequence reduces rework and risk.` (line 42) is read as answer `A`.
- No explanation parsed: ai-coding-interviews 23/24, distributed-storage-consensus 20/20, distributed-systems-core 40/40, infra-technologies 30/30. Their keys put the explanation on the answer line (`1. **D** - Explanation: ...`) or in a numbered list.

**Root cause.** The numbered-answer pattern `^(\d+)[.\-)]\s*\*{0,2}([A-Z])\b` also matches prose that starts with the word A, and it discards the rest of the matching line.

**Files.** `apps/portal/src/content/quiz-parser.ts`, `apps/portal/tests/quiz-answers.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `parseAnswerKey` declare `let inExplanations = false;` next to `tableHeaders`.
2. Replace the `qMatch2` line with:

```ts
const sec = line.match(/^##\s+(.*)/);
if (sec) inExplanations = /explanation/i.test(sec[1]);
const prose = inExplanations ? line.match(/^(\d+)\.\s+(.*)$/) : null;
if (prose && answers[parseInt(prose[1], 10)]?.answer && !/^\*{0,2}[A-Z](\*\*|[):]|\s+-|\s*$)/.test(prose[2])) {
  answers[parseInt(prose[1], 10)].explanation = prose[2].trim();
  currentQ = null; expText = [];
  continue;
}
const qMatch2 = line.match(/^(\d+)[.\-)]\s*\*{0,2}([A-Z])(?=\*\*|[):]|\s+-|\s*$)/i);
const inline = line.match(/^\d+[.\-)]\s*\*\*[A-Z]\*\*\s*[:\-]\s*(?:Explanation:\s*)?(.+)$/);
```
3. Inside the `else if (qMatch2)` branch, before its `continue`, add `if (inline) expText.push(inline[1]);`.
4. Tried on a scratch copy together with WG-004 and WG-003: all 1214 questions have an answer and an explanation; the only previously parsed answer that changes is ai-coding-interviews question 9, `A` to `B`.

**Acceptance.**

- Test: every question of every quiz has a non-empty explanation, and ai-coding-interviews question 9 is `B`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-023

**336 flashcards show two answers, the first one generic filler**

Severity P1 | Tier T1 | Effort 3 h | Area: Flashcards | Depends on: none

**Problem.** The card back shows a templated, partly nonsensical paragraph, then the word `Back:`, then the real answer.

**Evidence and repro.**

- Cards with two `Back:` paragraphs: ai-coding-interview 24, ai-coding-interviews 36, applied-ml-system-design 40, behavioral-interviews 60, genai-system-design 60, infra-technologies 56, salary-negotiation 60.
- Example, `flashcards/infra-technologies.md` card 1: the first paragraph says "typically optimizing for first or consistency".
- `src/content/flashcards.ts:63` takes everything from the first `Back:` to the end of the card.

**Root cause.** A generated filler paragraph was added before the real answer.

**Files.** `flashcards/{ai-coding-interview,ai-coding-interviews,applied-ml-system-design,behavioral-interviews,genai-system-design,infra-technologies,salary-negotiation}.md`, `apps/portal/tests/` (flashcard parse test)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. OWNER DECISION first: `AGENTS.md` calls flashcards question-only and the remaining-work plan lists that rule as undecided. If decks keep answers, do step 2. If not, remove both paragraphs.
2. Write a throwaway Python 3.8 script that, in each card with two `Back:` paragraphs, deletes the first one. Read a sample of each deck before and after to confirm the first one is always the filler.
3. Add a test: no parsed card back contains `Back:`.

**Acceptance.**

- The test passes; card counts per deck are unchanged.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-024

**Links inside revealed solutions and answers lead to 404**

Severity P1 | Tier T1 | Effort 2 h | Area: Links | Depends on: none

**Problem.** After pressing Reveal on an interview drill or a quiz, the links in the shown text point outside the site's base path.

**Evidence and repro.**

- Browser with the Pages base path: `/interview/coding/binary-search-pack/`, Reveal: 4 of 4 relative links resolve outside `/computer-science-interview-prep/` (for example to `/coding/binary-search/`).
- `/quizzes/hld-concepts/`, Reveal: 74 of 74 do the same.
- `src/components/content/RevealPanel.tsx:63-70` copies `innerHTML` from a `/reveal/...` page, whose `../` prefixes are computed for that deeper URL.

**Root cause.** Relative links are moved to a page at a different depth.

**Files.** `apps/portal/src/components/content/RevealPanel.tsx`, `apps/portal/tests/`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `toggleReveal`, after finding `revealContent` and before `setHtml`, resolve every relative link against the reveal page:

```ts
const base = new URL(revealHref, window.location.href);
revealContent.querySelectorAll("a[href]").forEach((a) => {
  const href = a.getAttribute("href") ?? "";
  if (href.startsWith(".")) {
    const url = new URL(href, base);
    a.setAttribute("href", url.pathname + url.search + url.hash);
  }
});
```
2. `base` needs the trailing slash the site already uses (`trailingSlash: true`); if `revealHref` lacks it, add it.

**Acceptance.**

- Manual: repeat both repro steps; every revealed link opens a page inside the site.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-025

**Score is off screen after Submit and the best-score badge needs a reload**

Severity P2 | Tier T1 | Effort 2 h | Area: Quizzes | Depends on: WG-007

**Problem.** After pressing Submit at the bottom of a long quiz nothing visible happens; the score panel is at the top.

**Evidence and repro.**

- Browser: after submit on a 24-question quiz the score heading is about 11000 px above the viewport.
- `app/quizzes/best-score-badge.tsx` reads storage only on mount.

**Root cause.** No scroll or focus move after submit; no change notification.

**Files.** `apps/portal/src/components/quiz/QuizRunner.tsx`, `apps/portal/src/app/quizzes/best-score-badge.tsx`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Put a `ref` and `tabIndex={-1}` on the score panel; in a `useEffect` on `submitted`, call `ref.current.focus({preventScroll:true}); ref.current.scrollIntoView({block:"start"})`. Add `scroll-mt-20`.
2. After saving an attempt dispatch `window.dispatchEvent(new CustomEvent("sdp-quiz-updated"))`; the badge listens for it and for `storage`.

**Acceptance.**

- Submit: the score is visible below the header.
- Return to the list with client navigation: the badge shows the new best.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-026

**Header progress percentage does not update until reload**

Severity P2 | Tier T1 | Effort 2 h | Area: Progress and reset | Depends on: none

**Problem.** Mark Complete appears to do nothing to the header badge.

**Evidence and repro.**

- Browser: badge 0 %, press Mark Complete, badge 0 %, reload, badge 1 %.
- Each `useProgress()` call keeps its own state (`use-progress.ts:36-58`); the `storage` event does not fire in the tab that wrote.

**Root cause.** No same-tab notification between hook instances.

**Files.** `apps/portal/src/components/progress/use-progress.ts`, `apps/portal/tests/`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. After `saveProgress`, dispatch `window.dispatchEvent(new CustomEvent("sdp-progress-changed"))` (dispatch outside the `setState` updater, for example with `queueMicrotask`).
2. In the existing effect also listen for that event and call `loadAndSet`; remove it in the cleanup.

**Acceptance.**

- Press Mark Complete: header percentage changes at once. Press again: it goes back.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-027

**Header wraps to two rows between 640 and about 720 px and hides anchor targets**

Severity P2 | Tier T1 | Effort 2 h | Area: Layout | Depends on: WG-002

**Problem.** On small tablets the header is twice as tall (117 to 125 px), covering the heading a link jumps to. At 320 px the search button is only 26 px wide.

**Evidence and repro.**

- Browser header height: 61 px at 360, 125 px at 640, 117 px at 700, 61 px at 767. Search button width 26 px at 320.
- `AppShell.tsx:27-44` shows three text links from `sm` (640 px) in a wrapping flex row. Sidebar offset `top-14` (56 px) is also 5 px less than the header.

**Root cause.** Too many header items for the width.

**Files.** `apps/portal/src/components/layout/AppShell.tsx`, `apps/portal/src/components/layout/MobileNav.tsx`, `apps/portal/tests/site-mobile-contract.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Change the three header links from `hidden sm:inline-flex` to `hidden md:inline-flex`. The drawer already has them.
2. Give the search wrapper `min-w-11`.
3. Change the sidebar to `top-[61px] h-[calc(100vh-61px)]`.
4. At 320 px the header items may not fit on one row: make `ProgressBadge` and the header gaps smaller below `sm`, and check 320 px and 700 px in a browser.

**Acceptance.**

- Header is a single row (70 px or less) at 320, 640, 700, 767, 768 and 1024 px (tried: hiding the three links gives 69 px at 640 and 61 px at 700). Search button is at least 44 px wide at 320 px.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-028

**Space key cannot be typed in search while on a flashcard deck**

Severity P2 | Tier T1 | Effort 1 h | Area: Flashcards | Depends on: none

**Problem.** The deck keyboard shortcuts capture keys everywhere, including the search box.

**Evidence and repro.**

- Browser on a deck page: open search, type `two pointers`, the input shows `twopointers`.
- `FlashcardViewer.tsx:137-149` adds a window `keydown` handler that calls `preventDefault()` for Space.

**Root cause.** The handler does not check the event target.

**Files.** `apps/portal/src/app/flashcards/[deck]/FlashcardViewer.tsx`, `apps/portal/tests/site-flashcard-viewer.test.mjs`, `apps/portal/tests/helpers/viewer-harness.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. At the start of the handler return when `e.defaultPrevented || e.metaKey || e.ctrlKey || e.altKey`, or when the target is a control. `e.target` is `EventTarget | null`, and the test harness runs without DOM globals and sends events with no target, so write: `const el = e.target as { closest?: (s: string) => unknown } | null | undefined; if (el?.closest?.('input, textarea, select, button, a, [contenteditable="true"], [role="dialog"]')) return;`.

**Acceptance.**

- Typing spaces in search works. Space on the card page still flips the card.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-029

**Heading ids differ from GitHub anchors, breaking authored links**

Severity P2 | Tier T2 | Effort 3 h | Area: Links | Depends on: WG-011

**Problem.** Links written for GitHub (`#3-evaluation-metrics--benchmarks`) do not match portal ids.

**Evidence and repro.**

- Export scan: broken on `/genai/concepts/safety-eval/` (2) and `/genai/hld/inference-serving-platform/` (2); emoji-leading anchors on the topic-based plan.
- `src/content/heading-anchors.ts` `slugifyHeading` collapses `--`, turns `.` into `-` and trims leading hyphens; `scripts/check_markdown_links.py` validates the GitHub rule.

**Root cause.** Two different slug algorithms.

**Files.** `apps/portal/src/content/heading-anchors.ts`, `apps/portal/src/content/resource-links.ts`, `apps/portal/tests/`, `apps/portal/tests/resource-links.test.mjs`, `apps/portal/tests/site-quiz-markdown.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Do not change existing portal ids (bookmarks).
2. When rewriting an href that has a `#fragment`, map a GitHub-style fragment to the portal id: compute both slugs for each heading of the target document and translate. A simple equivalent is to normalise the fragment with `slugifyHeading(decodeURIComponent(fragment).replace(/-+/g," "))`; for dotted numbers (`21-...` for `2.1`) use the heading-based map.
3. Apply the same to same-page fragments.
4. `rewritePortalHref` returns early on `EXTERNAL_OR_SPECIAL_HREF` (`resource-links.ts:25,392`), which matches `#`: handle same-page fragments before that line, or in a page pass after `buildArticleOutline`.
5. `resource-links.test.mjs` and `site-quiz-markdown.test.mjs` load `resource-links.ts` with stubs that export only `fileExists`: a new import there needs both stubs updated. Keep `heading-anchors.ts` free of imports (a test requires it).

**Acceptance.**

- The anchor test from WG-011 reports 0 broken anchors.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-030

**Mermaid diagrams with pastel fills are unreadable in dark mode**

Severity P2 | Tier T1 | Effort 2 h | Area: Dark mode | Depends on: none

**Problem.** Node labels are light grey on pale blue or pink.

**Evidence and repro.**

- Browser dark, `/theory/concurrency/deadlock-theory-and-coffman-conditions/`: first diagram labels are barely visible.
- 90 `style ... fill:` lines without `color:` in 28 Markdown files.

**Root cause.** Authors set only `fill`; the dark theme supplies light text.

**Files.** `apps/portal/src/components/content/MermaidBlock.tsx`, `apps/portal/tests/site-mermaid.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Fix in the renderer, not the content: when the page is dark, add `,color:#111827` to every `style`/`classDef` line that has `fill:` and no `color:`. Many of those lines end with `;`, so insert before it: `line.replace(/(\s*;?\s*)$/, ",color:#111827$1")`.
2. Pass the changed text only to `mermaid.render`; keep `item.source` and `data-mermaid-source` unchanged. Re-render on theme change is already handled by the observer. Add a unit test.

**Acceptance.**

- The page above is readable in both themes; toggling theme re-renders correctly.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-031

**Sidebar shows the current section poorly and utility links have no active state**

Severity P2 | Tier T1 | Effort 1 h | Area: Navigation | Depends on: WG-027

**Problem.** In dark mode the active item is a bright pill; screen readers get no current-page signal.

**Evidence and repro.**

- `SectionNav.tsx` active class `bg-blue-50 font-semibold text-blue-700` has no `dark:` variant and no `aria-current`; `/progress`, `/flashcards`, `/resources` header links are never marked.

**Root cause.** Missing states.

**Files.** `apps/portal/src/components/layout/SectionNav.tsx`, `apps/portal/src/components/layout/AppShell.tsx`, `apps/portal/tests/site-mobile-contract.test.mjs`, `apps/portal/tests/navigation.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add `dark:bg-blue-950 dark:text-blue-200` and `aria-current={pathname.replace(/\/+$/, "") === section.href ? "page" : active ? "true" : undefined}`.
2. Move the three header links into a small client component that uses `usePathname()` to style the active one. Every `<Link>` in `src/components/layout/` must keep `min-h-11` (a test requires it).

**Acceptance.**

- Active item is readable in both themes; exactly one sidebar item has `aria-current`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-032

**Flashcard deck percentage counts "Again" as done**

Severity P2 | Tier T1 | Effort 3 h | Area: Flashcards | Depends on: WG-006

**Problem.** A deck can read 100 % when every card was marked Again (forgotten).

**Evidence and repro.**

- `FlashcardCatalog.tsx:32-37`: `completed = Object.keys(parsed).length`, and `FlashcardViewer.tsx` stores every grade, including `Again`. Stale card ids also count, so the value can exceed 100 %.

**Root cause.** Grade values and current card ids are ignored.

**Files.** `apps/portal/src/app/flashcards/FlashcardCatalog.tsx`, `apps/portal/tests/`, `apps/portal/tests/site-dark-mode-surfaces.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Count only entries whose card id is in the current deck (`new Set(deck.cards.map(c => c.id))`; check the `deck` shape in `FlashcardCatalog.tsx`) and whose grade is not `Again`. Guard `deck.cardCount > 0`.
2. The card shows only a bar today: add `{progress}% learned` with text classes the dark-mode test accepts, for example `text-gray-600 dark:text-gray-300`.

**Acceptance.**

- Grade all cards Again: 0 %. Grade 2 of 10 Good: 20 %.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-033

**Interview notes are lost on leaving the page**

Severity P2 | Tier T1 | Effort 3 h | Area: Interview mode | Depends on: WG-006

**Problem.** Typed step notes live only in memory, and Reset clears the timer only. `/progress` says Interview Mode is tracked separately, but nothing is stored.

**Evidence and repro.**

- `components/interview/InterviewStepper.tsx:23-26` keeps `stepNotes` in `useState` with no storage.
- `ProgressDashboard.tsx:158` text `Tracked separately:`.

**Root cause.** No persistence.

**Files.** `apps/portal/src/components/interview/InterviewStepper.tsx`, `apps/portal/src/components/progress/ProgressDashboard.tsx`, `apps/portal/src/app/interview/[type]/[project]/page.tsx`, `apps/portal/src/components/progress/reset-storage.ts` (created by WG-005), `apps/portal/src/lib/progress-schema.ts`, `apps/portal/tests/site-start-progress-structure.test.mjs`, `apps/portal/tests/site-progress-links.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Save `{step, elapsedSec, notes}` under a new key `interview-session-<type>-<slug>` on change (debounced) and restore on mount using the safe helpers from WG-006.
2. Make Reset clear timer, step and notes after a confirm.
3. Correct the dashboard sentence to say what is really stored, and add the new prefix to WG-005 reset and WG-009 export.
4. `InterviewStepper` receives only `template` and `problemTitle`: pass `type` and `slug` from `src/app/interview/[type]/[project]/page.tsx`.
5. Two tests slice the dashboard HTML on the words `Tracked separately`: keep those words and the three links, and add the clarification after them.

**Acceptance.**

- Type a note, reload: note and timer are back. Reset clears them.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-034

**Planners and READMEs mark existing content "coming soon" and show stale counts**

Severity P2 | Tier T1 | Effort 2 h | Area: Planners | Depends on: WG-019

**Problem.** Learners skip material that exists.

**Evidence and repro.**

- `resources/study-plans/90-day-plan.md` lines 60, 99, 151, 206, 234, 239, 244, 251, 256 carry the coming-soon marker; the scan found most of these topics present (verify each).
- `02-lld-projects/README.md:24,29` mark API Gateway Middleware and Circuit Breaker Engine coming soon; both are full projects on the site.
- `README.md:98` says 12 case studies; the site lists 18.

**Root cause.** Hand-maintained status.

**Files.** `resources/study-plans/90-day-plan.md`, `02-lld-projects/README.md`, `README.md`, `resources/README.md`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. For each marker search the repo (`git ls-files | grep -i <topic>`). If content exists, remove the marker and link it; if not, keep the marker (root AGENTS.md).
2. Run `python3 -B scripts/check_markdown_links.py`.

**Acceptance.**

- No coming-soon marker sits next to a topic that has a page.
- Counts match the section counts in the site sidebar.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-035

**No automated freshness check for planners and trackers**

Severity P2 | Tier T2 | Effort 1 day | Area: Planners | Depends on: WG-034

**Problem.** Counts and status markers drift again after every content change.

**Evidence and repro.**

- README trackers, section READMEs, GenAI READMEs and study plans disagree with the folders (examples in WG-034).

**Root cause.** Numbers are typed by hand and no CI step compares them with the tree.

**Files.** `scripts/check_planner_freshness.py` (new), `.github/workflows/repo-smoke.yml`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Write a Python 3.8 stdlib script: count directories per section, parse the tracker tables and coming-soon rows, print each mismatch, exit 1 on new mismatches (baseline pattern as used in `repo-smoke.yml`).
2. Add unit tests next to other script tests and a workflow step.

**Acceptance.**

- Script reports 0 after WG-034.
- Adding a fake coming-soon marker next to an existing project makes it fail.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-036

**Planner entry points are disconnected**

Severity P2 | Tier T1 | Effort 3 h | Area: Planners | Depends on: WG-018

**Problem.** `/start` offers 4 of the 8 study plans and no link to learning paths or coding practice.

**Evidence and repro.**

- `src/components/start/study-track-selector.tsx:6-33` lists 1-week, 1-month, 60-day, 90-day.
- Not listed: genai-crash-track, genai-deep-dive, system-design-in-a-hurry, topic-based-plan.

**Root cause.** Hard-coded list.

**Files.** `apps/portal/src/components/start/study-track-selector.tsx`, `apps/portal/tests/site-start-progress-structure.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `study-track-selector.tsx` add the four missing plans grouped as `GenAI` and `By topic`, and a `Prefer a level-based path?` link to `/learning-paths`. Use `<h3>` under the existing `<h2>` (a test forbids `<h4>` there).
2. Do not add a block to the Resources hub: it already lists the `Study Plans` category with all 8 plans.

**Acceptance.**

- All 8 plans are reachable within two clicks from `/start`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-037

**Learning-path progress is isolated and its checkboxes are unlabelled**

Severity P2 | Tier T2 | Effort 4 h | Area: Planners | Depends on: WG-026, WG-006

**Problem.** Ticks on a path do not count in the header or `/progress`, and do not reflect articles already marked complete.

**Evidence and repro.**

- Stored under `learning_path_progress_<id>` (`LearningPathCard.tsx:8-30`); dashboard reads only `sdp-progress`.
- `LearningPathCard.tsx:110` checkbox has no associated label.

**Root cause.** Separate store with no join to content ids.

**Files.** `apps/portal/src/components/learning-paths/LearningPathCard.tsx`, `apps/portal/src/components/progress/ProgressDashboard.tsx`, `apps/portal/tests/site-progress-links.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Show a path item as done when either its stored tick or the matching content id in `sdp-progress` is set (map by `href`).
2. Add a `Learning paths` block to the dashboard with x/y per path, placed after `Recent Activity`. `tests/site-progress-links.test.mjs` compiles `ProgressDashboard.tsx` with a fixed list of stubbed imports and slices its HTML: stub any new import there and end its `Recent Activity` slice before the new block.
3. Label each checkbox with `<input id={...}>` and `<label htmlFor={...}>` around non-link text. Do not put a `<Link>` inside a `<label>`.

**Acceptance.**

- Mark an article complete: the path item shows done.
- Clicking the text toggles the box.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-038

**Checklists in study plans and resources cannot be ticked**

Severity P2 | Tier T2 | Effort 4 h | Area: Planners | Depends on: WG-005, WG-006

**Problem.** Planners read as trackers but every box is disabled.

**Evidence and repro.**

- Export scan: 927 disabled checkboxes on 61 pages.

**Root cause.** GitHub task lists render as disabled inputs.

**Files.** `apps/portal/src/app/resources/[category]/[resource]/page.tsx`, `apps/portal/src/components/content/TaskListProgress.tsx` (new), `apps/portal/src/components/progress/reset-storage.ts` (created by WG-005), `apps/portal/src/lib/progress-schema.ts`, `apps/portal/tests/reset-storage.test.mjs` (created by WG-005), `apps/portal/tests/progress-export-import.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a client component that, after mount, enables `li.task-list-item input[type=checkbox]` inside the resource article, restores state from `tasklist-<route>` in `localStorage` (index by position plus item text hash) and saves changes.
2. Add `aria-label` from the item text, a `Reset this checklist` button, and include the prefix in WG-005 and WG-009.
3. Show `Reset this checklist` only when at least one checkbox is found after mount: cheatsheets and templates have none.

**Acceptance.**

- Tick two boxes, reload: still ticked. Reset clears them.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-039

**Seven coding topics have stub overviews but look like finished topics**

Severity P2 | Tier T1 | Effort 3 h | Area: Content | Depends on: WG-014

**Problem.** Intervals, Linked List, Binary Search, Heap, DFS, Matrices and Union Find have only a stub overview. Their problem lists and code are there.

**Evidence and repro.**

- Build log: `[registry] draft pages (kept out of search): 7`. Folders `05-coding-problems/{03-intervals,05-linked-list,06-binary-search,07-heap,08-dfs,16-matrices,17-union-find}` have README files of 14 to 23 non-blank lines.

**Root cause.** Content not written; the hub does not mark them.

**Files.** `apps/portal/src/app/coding/page.tsx`, `05-coding-problems/*/README.md`, `apps/portal/tests/site-coding-soon.test.mjs`, `apps/portal/tests/site-draft-gating.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. These seven pages already show `PROBLEMS.md` and code, so they are not empty; their README is a stub. `tests/site-coding-soon.test.mjs` forbids `coming soon` text on `/coding`: label them `Overview stub` instead, and link a deep-dive pack only where one exists (`06-binary-search`, `07-heap`, `08-dfs`, `17-union-find`).
2. Long term: write the seven READMEs to the structure of a finished numbered topic (read `05-coding-problems/AGENTS.md` if present).

**Acceptance.**

- The hub never presents a stub as finished.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-040

**Deprecated GenAI projects appear as "coming soon" cards**

Severity P2 | Tier T1 | Effort 2 h | Area: Content | Depends on: WG-021

**Problem.** Two folders that say they were merged into LLM Evaluation and Benchmark Platform are still listed.

**Evidence and repro.**

- `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/README.md` and `llm-safety-eval-platform/README.md` start with `Deprecated`. Both are linked from `/genai/`.

**Root cause.** `registry.ts` treats a folder without `PROBLEM.md` as coming soon.

**Files.** `apps/portal/src/content/registry.ts`, `apps/portal/src/content/route-manifest.ts`, `apps/portal/tests/`, `apps/portal/src/app/genai/hld/[project]/page.tsx`, `apps/portal/tests/site-seo.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Skip folders whose README starts with the `Deprecated` heading in the GenAI HLD scan.
2. Route paths must stay compatible (`apps/portal/AGENTS.md`): keep the two URLs building as short pages that say deprecated and link to `llm-eval-benchmark-platform`, but remove them from lists, sitemap and search.
3. `genai/hld/[project]/page.tsx` builds its pages from `buildRegistry().genaiHLD`, so emit the two deprecated routes there explicitly as `noindex, follow` pointer pages; keep both folders in `unit-levels.ts`.
4. `tests/site-seo.test.mjs:465-504` expects every sampled page in the sitemap: exclude `noindex` pages there.

**Acceptance.**

- `/genai/` no longer lists them; old URLs still answer with the pointer.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-041

**No browser test runs the hydrated site**

Severity P2 | Tier T2 | Effort 1 day | Area: CI | Depends on: WG-020

**Problem.** WG-001, WG-002, WG-003, WG-007 and WG-010 all passed 490 green tests.

**Evidence and repro.**

- `apps/portal/package.json` has no browser test dependency; tests read source and HTML strings.

**Root cause.** No behaviour-level testing.

**Files.** `apps/portal/package.json`, `apps/portal/tests-e2e/` (new), `.github/workflows/portal-pages.yml`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. OWNER APPROVAL NEEDED first: adding `@playwright/test` is a new dev dependency.
2. Add a smoke suite run against `node scripts/serve-static.mjs`: mobile drawer height, one quiz from each option format, retry flow, sticky contents, dark inline code contrast, search opens.

**Acceptance.**

- The suite fails on current `main` for WG-001/002/003 and passes after their fixes.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-042

**Hubs, quizzes and interview drills cannot be found by search**

Severity P2 | Tier T1 | Effort 3 h | Area: Search and SEO | Depends on: WG-021

**Problem.** Search covers article bodies only.

**Evidence and repro.**

- Export scan: 180 pages lack `data-pagefind-body`, including 105 `/interview/`, 42 `/quizzes/`, 12 `/theory/` area and hub pages.

**Root cause.** Only `MarkdownRenderer` marks content.

**Files.** `apps/portal/src/components/layout/AppShell.tsx` or the individual page files, `apps/portal/tests/site-search.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add `data-pagefind-body` to the page wrapper of each quiz page, interview page, flashcard page and hub (title plus summary), and `data-pagefind-ignore` on answer content, reveal panels and `SiblingNav`.
2. Do not add it in `AppShell.tsx`: that would also index `/reveal`, `/progress`, `/start-here`, 404 and the breadcrumbs.

**Acceptance.**

- Searching a quiz name returns the quiz page; searching a drill name returns the interview page.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-043

**Main entry pages lack canonical and social metadata; no share image**

Severity P2 | Tier T1 | Effort 3 h | Area: Search and SEO | Depends on: none

**Problem.** Home, Start, Learning Paths and Flashcards have weak search and share previews.

**Evidence and repro.**

- Export scan: no `rel="canonical"` on `/`, `/start`, `/learning-paths`, `/flashcards`, `/start-here`, 404. No `og:image` on any page. `/` and `/start-here` share the title `System Design Prep`.

**Root cause.** These routes bypass the metadata helpers in `src/lib/article-metadata.ts`.

**Files.** `apps/portal/src/app/layout.tsx`, `apps/portal/src/app/{page,start/page,learning-paths/page,flashcards/page,start-here/page}.tsx`, `apps/portal/src/app/opengraph-image.png` (new), `apps/portal/tests/site-seo.test.mjs`, `apps/portal/tests/site-titles.test.mjs`, `apps/portal/tests/site-a11y-nav-cleanup.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Use `pageMetadata(href, ...)` from `src/lib/page-metadata.ts` (not `hubMetadata`; a test pins `HUB_META` to 12 hubs) for `/`, `/start`, `/learning-paths` and `/flashcards`. `/` keeps the title `SITE_TITLE`.
2. For `start-here`, export `robots: {index:false}` and canonical `/start/`. If you move the redirect into a client child component, update `tests/site-a11y-nav-cleanup.test.mjs:39-47` to read that file.
3. Add one 1200x630 `src/app/opengraph-image.png`. Next.js adds the tag from the file name: do not also set `openGraph.images`.

**Acceptance.**

- Each of the four pages has one canonical and og tags; view source of any page shows `og:image`.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-044

**No error boundary**

Severity P2 | Tier T1 | Effort 2 h | Area: Resilience | Depends on: none

**Problem.** Any client exception replaces the page with the bare Next.js error text, with no way back.

**Evidence and repro.**

- `src/app/` has no `error.tsx` or `global-error.tsx`.

**Root cause.** Files never added.

**Files.** `apps/portal/src/app/error.tsx` (new), `apps/portal/src/app/global-error.tsx` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. `error.tsx` is a client component with a short message, a `Try again` button calling `reset()`, a Home link and a `Reset local data` button (from WG-005 once it exists).
2. `global-error.tsx` renders its own `<html><body>`.

**Acceptance.**

- Temporarily throw in a client component: the friendly screen appears and Home works. Remove the throw.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-045

**No footer: licence, source, feedback and data note are missing**

Severity P2 | Tier T1 | Effort 2 h | Area: Production basics | Depends on: none

**Problem.** Readers cannot report a mistake or learn that progress is stored only in this browser.

**Evidence and repro.**

- Export scan: 0 pages contain `<footer>`.

**Root cause.** Never built.

**Files.** `apps/portal/src/components/layout/AppShell.tsx`, `apps/portal/tests/site-mobile-contract.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a small footer inside `<main>` after `{children}`: MIT licence link, repository link, `Report a problem` link to GitHub Issues, and `Progress is saved only in this browser.` linking to `/progress`.
2. Give every footer link `inline-flex min-h-11 items-center` (`tests/site-mobile-contract.test.mjs:78-92` requires it).

**Acceptance.**

- Footer visible on every page at 360 and 1280 px; links work.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-046

**Written drill prompts appear as answer buttons on two quizzes**

Severity P2 | Tier T1 | Effort 30 min | Area: Quizzes | Depends on: WG-003

**Problem.** Question 32 of the Heap and Trie quizzes shows 10 options: 4 real ones plus 6 drill prompts.

**Evidence and repro.**

- `heap-priority-queue-quiz.md` has a `## Written Drill Set` after question 32 with lines `A.` to `F.`; the parser attaches them to question 32. Same in `trie-quiz.md`.

**Root cause.** `quiz-parser.ts` stops collecting question text at a heading but still collects option lines.

**Files.** `apps/portal/src/content/quiz-parser.ts`, `apps/portal/tests/quiz-options.test.mjs` (new)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Change `if (optMatch && currentQ)` to `if (optMatch && currentQ && collecting)` in `parseQuizFile`.
2. Extend the WG-003 test: no question has repeated option letters.

**Acceptance.**

- Question 32 on both quizzes shows exactly 4 options.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-047

**Interview shows Complete too early and forgets step timers**

Severity P2 | Tier T1 | Effort 3 h | Area: Interview mode | Depends on: WG-033

**Problem.** "Interview Complete" appears as soon as the last step is opened, and going back to a step resets its timer to zero.

**Evidence and repro.**

- `src/components/interview/InterviewStepper.tsx:184-187` shows the text whenever the current step is the last.
- `goToStep` (same file) sets `elapsedSec` to 0; the timer counts `setInterval` ticks, which browsers slow down in background tabs.

**Root cause.** One shared timer and no explicit finish state.

**Files.** `apps/portal/src/components/interview/InterviewStepper.tsx`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Add a `Finish interview` button on the last step that sets a `finished` state; show the Complete text only then.
2. Keep `elapsedByStep: number[]`; compute elapsed from `Date.now()` minus the start time plus the stored value.

**Acceptance.**

- Open the last step: no Complete text until Finish is pressed. Go back and forth: each step keeps its time.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-048

**Interview mode labels nearly every problem "advanced"**

Severity P2 | Tier T1 | Effort 2 h | Area: Content | Depends on: none

**Problem.** Level labels disagree with the LLD, HLD and GenAI hubs, so beginners avoid easy drills.

**Evidence and repro.**

- `src/components/interview/interview-data.ts` has `difficulty: "advanced"` on 92 entries. `src/content/interviews.ts:85` uses the curated value or `"advanced"`.
- `src/content/unit-levels.ts:421` (`projectLevel`) and `:430` (`lessonLevel`) hold the levels the hubs use.

**Root cause.** Two sources of truth.

**Files.** `apps/portal/src/content/interviews.ts`, `apps/portal/tests/`, `apps/portal/tests/interview-data.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. For `lld`, `hld` and `genai-hld` problems take the level from `projectLevel` / `lessonLevel` as `registry.ts` does; ignore the curated field.
2. Add a test comparing interview levels with registry levels.
3. `tests/interview-data.test.mjs` transpiles `interviews.ts` alone with four rewritten imports: add `unit-levels.ts` to that test when you import it.

**Acceptance.**

- Each interview card shows the same level as its hub card.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-049

**Code tabs merge all versions into one tab for some layouts**

Severity P2 | Tier T1 | Effort 2 h | Area: Content | Depends on: none

**Problem.** Projects that keep code under `src/` or `examples/` show one tab named `src` or `examples` instead of v1, v2, v3 and tests.

**Evidence and repro.**

- `04-hld-projects/social-graph-engine-tao/java/src/` contains `v1_basic`, `v2_extended`, `v3_optimized`.
- `src/content/code-files.ts:55-56` groups by the first path segment only; `:99` prefixes examples with `examples/`.

**Root cause.** Grouping assumes versions are top-level folders.

**Files.** `apps/portal/src/content/code-files.ts`, `apps/portal/tests/`, `apps/portal/tests/site-code-tabs.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. In `groupCodeFiles`, when `parts[0]` is `src` and `parts[1]` matches `^(v\d|main|tests?)$`, group by `parts[1]` and name the file `parts.slice(2).join("/")` (keep the existing order function).
2. Do the same for `examples` only when the project has no other group: `tests/site-code-tabs.test.mjs:102-106` requires `examples/...` files to stay in the `Examples` group otherwise. Add a test with those path shapes.

**Acceptance.**

- `/hld/social-graph-engine-tao/` shows separate v1, v2, v3 tabs for Java and Python.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-050

**Some published code versions and one study plan are placeholders**

Severity P2 | Tier T2 | Effort 2 days | Area: Content | Depends on: none

**Problem.** Readers opening these version tabs see classes that only return their own name.

**Evidence and repro.**

- 28 Python files in `job-scheduler` and `payment-system` hold only `__init__` and `describe()`: job-scheduler v2 9/10, v3 5/8; payment-system v1 6/8, v2 3/8, v3 5/9. The Java folders have similar `describe()` classes.
- `resources/study-plans/system-design-in-a-hurry.md` has 10 non-blank lines.

**Root cause.** Scaffolds were never filled in.

**Files.** `02-lld-projects/job-scheduler`, `02-lld-projects/payment-system`, `resources/study-plans/system-design-in-a-hurry.md`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Read `02-lld-projects/AGENTS.md` if present. Implement the unfinished versions in Java 11+ and Python 3.8+ with parity and tests (root `AGENTS.md`). Do not hide or delete the `v2`/`v3` folders: `tests/site-code-tabs.test.mjs:176-200` and `scripts/check_version_tracks.py` require them.
2. Expand the study plan into a checklist that links to portal pages.

**Acceptance.**

- `python3 -m unittest discover 02-lld-projects/<project>/python/tests` passes and no published version is describe-only.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-051

**robots.txt has no effect under the project path**

Severity P3 | Tier T1 | Effort 30 min | Area: Search and SEO | Depends on: none

**Problem.** Crawlers read only `https://mukundajmera.github.io/robots.txt`.

**Evidence and repro.**

- The export writes `/computer-science-interview-prep/robots.txt`.

**Root cause.** GitHub project sites cannot own the origin root.

**Files.** `apps/portal/docs` (note), owner's user-site repository (optional)

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. OWNER DECISION: either submit the sitemap URL in the search console (no code) or add a `robots.txt` in the user-site repository. Record the choice in the portal docs.

**Acceptance.**

- Decision recorded.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-052

**The longest pages are over 1 MB of HTML**

Severity P3 | Tier T3 | Effort 1 day | Area: Performance | Depends on: WG-016

**Problem.** Slow to parse on phones. Script bundles are fine (89 to 103 kB first load).

**Evidence and repro.**

- `hld/url-shortener/index.html` is 1,154,045 bytes (208 KB gzip); `lld/api-gateway-middleware/index.html` 1,118,225 (180 KB gzip).

**Root cause.** All documents and all code versions are inline, and client component props repeat the code in the page payload.

**Files.** `apps/portal/src/components/content/CodeTabs.tsx`, `apps/portal/src/components/content/ContentArticlePage.tsx`, `apps/portal/tests/site-code-tabs.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Measure first. Render the code `<pre>` panels on the server and keep only tab switching in a small client component.
2. `tests/site-code-tabs.test.mjs:110-142` renders `<CodeTabs languages={...} />` and checks how `ContentArticlePage.tsx` calls it: update those assertions on purpose. Lazy-rendering Mermaid does not shrink the HTML, so it is not part of this task.

**Acceptance.**

- The two pages are at least 30 % smaller; code tabs and diagrams still work.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-053

**Solution reveal does not draw linked diagrams**

Severity P3 | Tier T1 | Effort 2 h | Area: Content | Depends on: WG-024

**Problem.** The Text-to-SQL solution links three `.mmd` diagrams that open on GitHub instead of being drawn.

**Evidence and repro.**

- The exported `/reveal/solution/genai-hld/text-to-sql-assistant/` page references `diagrams/arch.mmd`, `corr.mmd`, `exec.mmd` as links only.

**Root cause.** `src/content/static-reveal.ts` does not call `loadPageDiagrams`.

**Files.** `apps/portal/src/content/static-reveal.ts`, `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx`, `apps/portal/src/content/reveal-markdown.ts`, `apps/portal/tests/site-diagrams.test.mjs`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Load page diagrams as `app/lld/[project]/page.tsx` does and render `DiagramList` inside the `data-reveal-content` element.
2. `static-reveal.ts` returns only the HTML, so the page cannot tell which file a pointer stub resolved to: return `{ html, sourcePath }` through `reveal-markdown.ts` and pass the source folder to `loadPageDiagrams`.
3. `tests/site-diagrams.test.mjs:230-249` asserts `diagrams/arch.mmd` is shown nowhere outside reveal pages: update its `notShown` list on purpose.

**Acceptance.**

- The reveal shows three diagrams.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```

### WG-054

**Deck toolbar disappears when nothing is due, and the deck page has a fixed height**

Severity P3 | Tier T1 | Effort 1 h | Area: Flashcards | Depends on: WG-032

**Problem.** In Review due mode with no cards left, Back, Export and Shuffle vanish.

**Evidence and repro.**

- `FlashcardViewer.tsx:186-197` returns early before the toolbar.
- `app/flashcards/[deck]/page.tsx:43` uses `h-[calc(100vh-64px)]`, so content below can overlap on short screens (not measured).

**Root cause.** Early return and fixed height.

**Files.** `apps/portal/src/app/flashcards/[deck]/FlashcardViewer.tsx`, `apps/portal/src/app/flashcards/[deck]/page.tsx`

**Approach.** Read `AGENTS.md` and `apps/portal/AGENTS.md` first. Paths starting `src/` or `tests/` are inside `apps/portal/`.

1. Render the toolbar in the empty-due branch too; change `h-[...]` to `min-h-[...]`.

**Acceptance.**

- Grade all due cards: the toolbar stays. At 800x500 the page scrolls normally.

**Check commands** (from the repo root; then open http://127.0.0.1:4173/computer-science-interview-prep/):

```bash
cd apps/portal
npm ci
npm run lint
npm run test
GITHUB_PAGES=true npm run build
npm run check:export
PORT=4173 node scripts/serve-static.mjs
```
