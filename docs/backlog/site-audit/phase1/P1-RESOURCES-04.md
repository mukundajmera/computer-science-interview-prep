# P1-RESOURCES-04 Resources pages 4 of 6

Phase: 1 (audit). Type: section pages. Output: findings only. Do NOT change the site, the portal code or any content in this task.
Owner CLI (round A): see `../ASSIGNMENTS.md`. Verifier (round B): the other CLI. Orchestrator spot check (round C): Claude.

## Pages
| Page | Title | Level now | Words | Source-site links | Site links |
|---|---|---|---:|---:|---:|
| `/resources/study-plans/1-month-plan/` | 1 Month Plan | - | 2074 | 0 | 3 |
| `/resources/study-plans/1-week-plan/` | 1 Week Plan | - | 2016 | 1 | 3 |
| `/resources/study-plans/60-day-plan/` | 60 Day Plan | - | 1428 | 0 | 3 |
| `/resources/study-plans/90-day-plan/` | 90 Day Plan | - | 2115 | 0 | 3 |
| `/resources/study-plans/genai-crash-track/` | Genai Crash Track | - | 1542 | 0 | 3 |
| `/resources/study-plans/genai-deep-dive/` | Genai Deep Dive | - | 2832 | 0 | 3 |
| `/resources/study-plans/system-design-in-a-hurry/` | System Design In A Hurry | - | 69 | 1 | 3 |
| `/resources/study-plans/topic-based-plan/` | Topic Based Plan | - | 1864 | 0 | 3 |
| `/resources/templates/` | Templates | - | 73 | 0 | 21 |
| `/resources/templates/behavioral-story-template/` | Behavioral Story Template | - | 373 | 1 | 3 |

## What to do
For every page in the table, open the live page in a browser (desktop width) and answer each question. Record a finding for every NO.
1. RENDERS: the page loads, has one clear title, no raw Markdown, no raw diagram text, no broken layout, no empty sections.
2. COMPLETE: the whole lesson is readable on this page. Content is not cut off, and the page does not send the reader to another page or to GitHub for half of the material (code, docs, answers). Count what is missing.
3. LINKS: every link on the page works (site links, GitHub links, external links). Note the exact link text and target for each dead or wrong one.
4. LEVEL: the level label (beginner, intermediate, advanced) fits the content. Propose a level and one reason. Use the rubric in `../LEVEL-RUBRIC.md`.
5. ORDER: where this page sits in its list makes sense for a learner going from beginner to advanced. Say what should come before and after it.
6. NAVIGATION: the reader can go back to the section and to the previous or next page without using the browser back button.
7. TONE: reads like a serious interview-prep page, not a child's page (no filler, no toy wording, no empty cards).

## Output
Write `docs/backlog/site-audit/findings/P1-RESOURCES-04.md` with this layout:
- Header: task id, who ran round A, who ran round B, date.
- Table `Findings`: `ID | Page | Check (1-7) | Severity | Evidence | Recommended fix`. Severity P0 = broken or unreadable, P1 = wrong or missing, P2 = polish. ID format `P1-RESOURCES-04-F01`.
- Table `Level proposals`: `Page | Level now | Proposed level | Reason`.
- Section `Round B`: for each round A finding mark CONFIRMED or NOT REPRODUCIBLE, and list anything round A missed as new findings (IDs `P1-RESOURCES-04-B01`...).
- Section `Not checked`: anything you could not reach and why. Never write that something was checked if it was not.

## Verification rounds (a page is done only after both)
- Round A: the owner CLI fills the findings file.
- Round B: the other CLI repeats checks 1 to 7 on every page without reading round A first, then compares and fills the `Round B` section.
- Round C: Claude re-checks a sample of at least 3 pages per task and every P0.

## Rules
- Docs only. Touch only the findings file named above.
- Branch `site-audit/p1-resources-04`, one PR, commit `docs: site audit findings P1-RESOURCES-04`. Do not merge: Claude merges after round C.
- Run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py` before pushing; both must pass.
