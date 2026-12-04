# P1-RESOURCES-05 Resources pages 5 of 6

Phase: 1 (audit). Type: section pages. Output: findings only. Do NOT change the site, the portal code or any content in this task.
Owner CLI (round A): see `../ASSIGNMENTS.md`. Verifier (round B): the other CLI. Orchestrator spot check (round C): Claude.

## Pages
| Page | Title | Level now | Words | Source-site links | Site links |
|---|---|---|---:|---:|---:|
| `/resources/templates/coding-pattern-pack-template/` | Coding Pattern Pack Template | - | 122 | 0 | 3 |
| `/resources/templates/curriculum-evidence-contract/` | Curriculum Evidence Contract | - | 526 | 0 | 3 |
| `/resources/templates/distributed-systems-architecture-rubric/` | Distributed Systems Architecture Rubric | - | 451 | 0 | 3 |
| `/resources/templates/genai-concept-template/` | Genai Concept Template | - | 135 | 0 | 3 |
| `/resources/templates/genai-hld-project-template/` | Genai Hld Project Template | - | 95 | 0 | 3 |
| `/resources/templates/genai-lld-project-template/` | Genai Lld Project Template | - | 90 | 0 | 3 |
| `/resources/templates/hld-concept-template/` | Hld Concept Template | - | 126 | 0 | 3 |
| `/resources/templates/hld-project-pack-template/` | Hld Project Pack Template | - | 150 | 0 | 3 |
| `/resources/templates/hld-template/` | Hld Template | - | 454 | 0 | 3 |
| `/resources/templates/lld-project-pack-template/` | Lld Project Pack Template | - | 143 | 0 | 3 |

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
Write `docs/backlog/site-audit/findings/P1-RESOURCES-05.md` with this layout:
- Header: task id, who ran round A, who ran round B, date.
- Table `Findings`: `ID | Page | Check (1-7) | Severity | Evidence | Recommended fix`. Severity P0 = broken or unreadable, P1 = wrong or missing, P2 = polish. ID format `P1-RESOURCES-05-F01`.
- Table `Level proposals`: `Page | Level now | Proposed level | Reason`.
- Section `Round B`: for each round A finding mark CONFIRMED or NOT REPRODUCIBLE, and list anything round A missed as new findings (IDs `P1-RESOURCES-05-B01`...).
- Section `Not checked`: anything you could not reach and why. Never write that something was checked if it was not.

## Verification rounds (a page is done only after both)
- Round A: the owner CLI fills the findings file.
- Round B: the other CLI repeats checks 1 to 7 on every page without reading round A first, then compares and fills the `Round B` section.
- Round C: Claude re-checks a sample of at least 3 pages per task and every P0.

## Rules
- Docs only. Touch only the findings file named above.
- Branch `site-audit/p1-resources-05`, one PR, commit `docs: site audit findings P1-RESOURCES-05`. Do not merge: Claude merges after round C.
- Run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py` before pushing; both must pass.
