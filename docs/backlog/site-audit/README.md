# Site audit backlog

Why: the live portal (https://mukundajmera.github.io/computer-science-interview-prep/) was judged not good enough: levels are assigned by section instead of by content, there is no beginner to advanced ordering, some links are dead, some pages are thin, and lessons are split between the site and GitHub.

This folder holds the audit as tasks. Nothing here changes the live site. The live site is not changed until the owner approves the fix plan.

## Layout
| Path | What |
|---|---|
| `phase1/` | 97 audit tasks (page chunks plus 7 cross-cutting tasks `P1-X01..X07`). Run by AGY CLI and Copilot CLI on the laptop. |
| `phase2/` | Matching second-inspection tasks `P2-*`. Run by Instinct AI (repo files only, no network). |
| `findings/` | Output of both phases. One file per task. |
| `LEVEL-RUBRIC.md` | How to decide beginner, intermediate or advanced. |
| `ASSIGNMENTS.md` | Who runs round A and round B for each task. |
| `FINDINGS-BASELINE.md` | What the orchestrator already measured from the build. |

## Phase 1: page-by-page audit
1. Round A: owner CLI audits every page in the task against the 7 checks and writes `findings/<TASK>.md`.
2. Round B: the other CLI repeats the checks without reading round A, then fills the `Round B` section.
3. Round C: Claude re-checks a sample (at least 3 pages per task and every P0).
4. One PR per task, branch `site-audit/<task id>`, commit `docs: site audit findings <task id>`. Squash merged when CI is green.

## Phase 2: Instinct pass
Starts only when every phase 1 PR is merged. Instinct reads the findings and the repo source, marks each finding CONFIRMED, NOT SUPPORTED or CANNOT TELL FROM SOURCE, lists problems phase 1 missed and what still fails, and compares its level proposals with phase 1. Output `findings/P2-*.md`.

## After both phases
The orchestrator merges the findings into `findings/SUMMARY.md` and a fix plan with recommended fixes. The owner approves the plan before any portal or content change.

## Rules for every task
- Findings only. Never edit portal code or content in an audit task.
- Never write "checked" for something that was not checked. Use the `Not checked` section.
- No screenshots in the repo. Keep them on the laptop and name them in findings.
- Be polite to external hosts: 2 requests per second per host, descriptive user agent.
