# Site audit 2026-12-05: Phase 1 summary, Phase 2 results and fix plan

The live portal at https://mukundajmera.github.io/computer-science-interview-prep/ was audited page by page. This file ranks what Phase 1 found and proposes a fix plan. No fix has been applied. The owner approves the plan first, after Phase 2 (Instinct AI) re-checks the findings.

## How the audit ran
| Step | What was done |
|---|---|
| Rendered crawl | Playwright Chromium on the owner's Linux laptop loaded all 784 pages listed in the 97 Phase 1 tasks. It waited for diagrams to render, then measured the page at 1280 px and at 390 px. All 784 pages returned HTTP 200 with no console errors. |
| Link check | 552 distinct links that point outside the crawled pages were checked once each (HEAD, then GET), at most 2 requests per second per host. |
| Page audits | Each of the 97 tasks in `docs/backlog/site-audit/phase1/` was run by a CLI agent with the crawl evidence and the repository source. AGY CLI (Gemini) ran 13 tasks before its 5-hour quota ran out. Codex CLI ran the other 84 with the same prompt. Each report names its runner in its header. |
| Spot check | Claude re-checked both P0 findings against the live HTML. Both are confirmed. |

Evidence is in `evidence/`: one JSON file per task, `SITE.json` for every page, and `links.csv` for every broken or blocked link. `FINDINGS-INDEX.csv` lists all 1,017 findings ranked by severity, with the report that holds each one.

Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

## Counts by section
| Section | Reports | P0 | P1 | P2 | Total |
|---|---:|---:|---:|---:|---:|
| `case-studies/` | 3 | 0 | 37 | 22 | 59 |
| `coding/` | 4 | 0 | 62 | 31 | 93 |
| `core/` | 1 | 0 | 7 | 13 | 20 |
| `cross-cutting/` | 7 | 0 | 43 | 23 | 66 |
| `flashcards/` | 3 | 0 | 30 | 10 | 40 |
| `genai/` | 7 | 2 | 91 | 27 | 120 |
| `hld/` | 7 | 0 | 63 | 26 | 89 |
| `hld-concepts/` | 9 | 0 | 69 | 13 | 82 |
| `interview/` | 8 | 0 | 68 | 6 | 74 |
| `lld/` | 8 | 0 | 67 | 5 | 72 |
| `patterns/` | 4 | 0 | 12 | 11 | 23 |
| `quizzes/` | 5 | 0 | 26 | 6 | 32 |
| `resources/` | 6 | 0 | 33 | 8 | 41 |
| `reveal/` | 13 | 0 | 74 | 16 | 90 |
| `theory/` | 12 | 0 | 102 | 14 | 116 |
| **All** | **97** | **2** | **784** | **231** | **1,017** |

## Site-wide facts from the crawl
| Measure | Pages (of 784) |
|---|---:|
| More than one `h1` on the page | 430 |
| No previous and no next link | 407 |
| Generic `<title>` "System Design Prep" | 402 |
| No level badge at all | 382 |
| Fewer than 150 words in the main area | 206 |
| At least one link to the GitHub repository (548 links in all) | 253 |
| An element wider than a 390 px screen | 55 |
| Says "coming soon" (`/case-studies/diagrams/`, `/coding/`, `/hld/`) | 3 |
| Mermaid diagram left as raw text after waiting | 2 |
| Broken or blocked links (22 dead, 17 blocked, 1 timeout) | 11 |

## Findings ranked by severity
Themes are grouped by keyword from each finding's evidence and fix, so counts are approximate. Every finding keeps its own row in `FINDINGS-INDEX.csv`.

| Rank | Theme | P0 | P1 | P2 | Main cause | Example IDs |
|---:|---|---:|---:|---:|---|---|
| 1 | Math and LaTeX not rendered; corrupted escape characters | 2 | 9 | 1 | The Markdown pipeline (`apps/portal/src/content/loader.ts`) has no `remark-math` or `rehype-katex`. `06-genai-systems/00-concepts/inference-serving/README.md` contains literal control characters where `\times`, `\frac`, `\text` and `\approx` were meant. | P1-GENAI-01-F35, P1-GENAI-02-F02 |
| 2 | Lists and previous/next follow alphabetical folder order | 0 | 160 | 38 | `loader.ts` sorts directories; `PrevNext.tsx` follows registry order. | P1-CASESTUDIES-01-F04, P1-CASESTUDIES-02-F13 |
| 3 | Level hard-coded per section and wrong for many pages | 0 | 167 | 13 | `apps/portal/src/content/registry.ts` sets one difficulty per section. 382 pages show no level. | P1-CASESTUDIES-01-F03, P1-LLD-03 level table |
| 4 | Several `h1` headings on one article | 0 | 159 | 74 | `ContentArticlePage.tsx` renders the title as `h1`, and each Markdown file's `#` heading becomes another `h1`. LLD and HLD pages stack one per tab (up to 9). | P1-CASESTUDIES-02-F01, P1-LLD-03-F01 |
| 5 | Missing previous/next or back navigation | 0 | 105 | 10 | `PrevNext` covers only registry sections. Interview, reveal, flashcard, quiz, resource and hub pages have none. | P1-CASESTUDIES-01-F17 |
| 6 | Code, tests, model answers or diagrams sent to GitHub | 0 | 91 | 4 | LLD, HLD, pattern and GenAI routes render Markdown tabs only. Java/Python v1 to v3 code, tests, `STRONG-ANSWER.md` and linked `.mmd` diagrams are not shown. | P1-X04-F03 to F07, P1-CASESTUDIES-02-F04 |
| 7 | Dead, blocked or wrong external links | 0 | 17 | 12 | Old engineering-blog URLs (LinkedIn, Spotify, Uber, InfoQ, AWS). 403s may be bot blocking and need a browser check. | P1-CASESTUDIES-02-F08, F09 |
| 8 | Thin, stub, placeholder or empty content | 0 | 9 | 22 | Hub pages near 200 words; asset folders such as `case-studies/diagrams/` published as lessons. | P1-CASESTUDIES-01-F14 |
| 9 | Diagrams or raw Markdown shown as text | 0 | 6 | 4 | Quiz section headings and study-plan templates render as raw `##` lines. | P1-GENAI-06-F10 |
| 10 | Tone, filler, boilerplate or contradictions | 0 | 8 | 3 | Generic padding sections and dates or databases that disagree inside one page. | P1-CASESTUDIES-02-F14, F15 |
| 11 | Content wider than a phone screen | 0 | 3 | 5 | Long URLs and wide code or tables at 390 px. | P1-CASESTUDIES-02-F03 |
| 12 | Generic or wrongly cased titles | 0 | 1 | 11 | `slugToTitle` gives "Linkedin", "Chatgpt", "Solid"; 402 pages use the generic title. | P1-CASESTUDIES-01-F01, P1-CASESTUDIES-02-F02 |
| 13 | Other | 0 | 49 | 34 | Mixed: duplicate routes (`/start` and `/start-here`), missing cross-links, metadata. | See index |

## Fix plan (not applied)
Ordered so that each step removes the most findings for the least change. Steps 1 to 5 are portal code changes; steps 6 to 8 are content changes.

1. **Render math and fix the corrupted equations (P0).** Add `remark-math` and `rehype-katex` to the Markdown pipeline in `apps/portal/src/content/loader.ts`. Repair the control characters in `06-genai-systems/00-concepts/inference-serving/README.md`, then re-check every page that contains `$` math.
2. **One `h1` per page.** Demote Markdown headings by one level inside `ContentArticlePage` and the LLD and HLD tab views, or drop the Markdown `#` heading when the page already prints a title. This clears about 230 findings at once.
3. **Per-unit level and a learning order.** Move difficulty and order into per-unit metadata (front matter or one map keyed by unit). Sort every list, sidebar and previous/next chain by that order instead of by folder name. Show the level badge on every lesson and list. Use the level proposals in each report as the first draft, and settle disagreements after Phase 2.
4. **Navigation on every page.** Extend `PrevNext` and the back-to-section link to interview, reveal, flashcard, quiz, resource and hub pages.
5. **Show code and answers on the page.** Add tabs for the Java and Python v1 to v3 code, tests and `STRONG-ANSWER.md` on LLD, HLD, pattern and GenAI pages, and render linked `.mmd` files as diagrams. Keep the GitHub link as a secondary "view source" link.
6. **Titles and metadata.** Give each route its own `<title>` and description. Add casing overrides for names such as LinkedIn, ChatGPT, SOLID and TAO, or take the title from the Markdown heading.
7. **Links.** Replace the 22 dead links listed in `evidence/links.csv`. Open the 17 blocked links in a real browser before changing them.
8. **Thin and stub pages.** Remove asset folders from the registry (`case-studies/diagrams/`), replace the "coming soon" pages, and either expand pages under 150 words or merge them into their parent page. Then fix the tone and contradiction findings page by page.

After the fixes, run the crawl again (`evidence/` shows the measures to compare) and close each finding ID in its report.

## Phase 2 results (Instinct AI, 6 Dec 2026)

All 97 Phase 2 reports are on `main` (PRs #575 to #672, merged 6 Dec 2026 between 02:27 and 12:38 IST). Each sits next to its Phase 1 report as `<section>/P2-<task>.md`. Phase 2 changed no portal code or content. Verdicts are counted from each report's Finding check table.

| Section | Reports | Confirmed | Confirmed on cause only | Not supported | Cannot tell | New findings |
|---|---:|---:|---:|---:|---:|---:|
| `case-studies/` | 3 | 51 | 4 | 1 | 3 | 3 |
| `coding/` | 4 | 93 | 0 | 0 | 0 | 1 |
| `core/` | 1 | 18 | 2 | 0 | 0 | 2 |
| `cross-cutting/` | 7 | 64 | 0 | 0 | 2 | 3 |
| `flashcards/` | 3 | 38 | 2 | 0 | 0 | 0 |
| `genai/` | 7 | 117 | 0 | 1 | 3 | 3 |
| `hld/` | 7 | 85 | 0 | 0 | 4 | 5 |
| `hld-concepts/` | 9 | 79 | 0 | 0 | 3 | 1 |
| `interview/` | 8 | 74 | 0 | 0 | 0 | 0 |
| `lld/` | 8 | 70 | 0 | 0 | 2 | 6 |
| `patterns/` | 4 | 23 | 0 | 0 | 0 | 0 |
| `quizzes/` | 5 | 32 | 0 | 0 | 0 | 0 |
| `resources/` | 6 | 40 | 0 | 0 | 1 | 1 |
| `reveal/` | 13 | 90 | 0 | 0 | 0 | 0 |
| `theory/` | 12 | 115 | 0 | 0 | 1 | 1 |
| **All** | **97** | **989** | **8** | **2** | **19** | **26** |

The Phase 2 tables hold 1018 Phase 1 finding rows. `FINDINGS-INDEX.csv` and the Phase 1 counts above list 1,017: `P1-GENAI-03-F23` is in `genai/P1-GENAI-03.md` and `P2-GENAI-03.md` but not in the index file. Phase 2 did not edit the index.

**Not supported (2):** `P1-CASESTUDIES-02-F10`, `P1-GENAI-03-F11`. In both, the cited fact held in part and the report explains the difference.

**Cannot tell (19):** `P1-CASESTUDIES-01-F07`, `P1-CASESTUDIES-03-F05`, `P1-CASESTUDIES-03-F07`, `P1-X06-F02`, `P1-X06-F03`, `P1-GENAI-06-F10`, `P1-GENAI-06-F11`, `P1-GENAI-06-F12`, `P1-HLDCONCEPTS-04-F17`, `P1-HLDCONCEPTS-05-F04`, `P1-HLDCONCEPTS-06-F04`, `P1-HLD-03-F18`, `P1-HLD-03-F19`, `P1-HLD-05-F08`, `P1-HLD-06-F09`, `P1-LLD-05-F19`, `P1-LLD-06-F02`, `P1-RESOURCES-04-F08`, `P1-THEORY-09-F09`. These are mobile-viewport overflow, diagram render timing and similar checks that need a real browser or a timed run. They are neither cleared nor failed.

**New Phase 2 findings:** 26 across the sections above, listed in each report's New findings table.

**Still open for the owner:** the fix plan above is not applied; `flashcards/AGENTS.md` line 7 (question-only rule) conflicts with the flashcard fixes and needs an owner decision; PRs #540, #541 and #542 (Phase 1 findings for resources-01, patterns-01 and quizzes-01) are open and were left alone.

**Reviewer notes carried forward:** crawl-only checks (mobile overflow, Mermaid timing, 403 external links in a real browser) were not reproduced; Level comparison rows are mostly "No contradiction found" with Phase 2 levels not re-derived.

## Not checked
- Real phone devices, dark theme, colour contrast and slow networks. The crawl used desktop Chromium at two widths.
- Screenshots. None were taken, to keep the repository small.
- Blocked (403 or 429) external links in a real browser.
- Round B by a second CLI on the same task. Phase 2 (Instinct AI) replaced it; its own limits are in the results section above.
