# Instinct tasks: closing the remaining content gaps

This folder holds 121 self-contained task files for an AI coding agent (Instinct AI): 116 that closed the content gaps listed below, and 5 (IT-116 to IT-120) that built the two held units afterwards. All of them are complete on `main` as of 2026-12-12. Each task closes a named set of findings from the repository's own checkers. A task file lists its exact input, the files it may edit, the steps, the commands that prove it is done, and the rules to follow. Nothing depends on chat history or on files outside this repository.

Start with [RUNBOOK.md](./RUNBOOK.md) (the order and the rules). [INDEX.md](./INDEX.md) is the same list with sizes. Open one task file at a time.

## What was open, and where it stands (checked on `main` at 26f42ae)

The gaps this folder was written against, the count on `main` when the tasks were written, and the count today:

| Gap | Count when the tasks were written | Checker | Today |
|---|---:|---|---:|
| Docs missing standard headings | 22 files | `scripts/check_doc_headings.py` | 0 with gaps |
| Thin docs under the 400-word floor | 266 docs | `scripts/check_doc_depth.py` | 0 thin |
| Repeated paragraphs in more than two docs | 174 | `scripts/check_doc_duplication.py` | 0 repeated |
| Version-track findings | 469 (338 missing tests, 131 missing tracks) | `scripts/check_version_tracks.py` | 0 findings |
| CI baselines | 8 ceilings | `.github/workflows/repo-smoke.yml` | every ceiling 0 |

The PRs this folder depended on (366 for code fences and quiz format, 367 for coding-problem headings, 368 for the folder itself) merged before step 1, as the runbook planned. IT-900 then lowered each ceiling to the live count.

The two held units were built afterwards, as IT-116 to IT-120, merged as #774, #775, #777, #778 and #779. Their 8 missing-track findings are gone, which is why the version-tracks ceiling is 0 rather than 8.

The 111 `ADVISE` lines from `check_unit_structure.py` are recommendations (CAPACITY.md, CODE-WALKTHROUGH.md), not gaps. They are out of scope.

## How to work a task

1. Make sure your checkout is current `main`. Create the branch named in the task.
2. Read the whole task file. Read the folder it points at before you write anything.
3. Do the steps. Stay inside the allowed files.
4. Run every acceptance check in the task. Paste the real command output into the PR body. If a check fails, fix it; do not edit the checker or the baseline to make it pass.
5. Open the pull request and stop. A human merges. Do not enable auto-merge.
6. In the PR body, add a `Not done / follow-ups` section. Write `none` if there is nothing.

## Run order

See [RUNBOOK.md](./RUNBOOK.md). Strictly sequential: one open PR at a time, each merged before the next step starts, every step branched from an up-to-date local `main`.

## Definition of done for every task

- The task's own acceptance checks pass.
- `python3 -B scripts/check_repo_smoke.py` exits 0 with no `FAIL` or `BLOCKED` line.
- No file outside the allowed list changed (`git diff --stat main...HEAD`).
- No generated files left behind (`__pycache__`, `.class`, `.pytest_cache`). The tracked-artifact check fails on them.
- All new text and code is original, accurate for the unit, and free of invented numbers or sources.

## Quality bar for content

Reviewers reject a change that only moves the checker's number. A doc that is long but says nothing, or that restates its headings, or that swaps a few words in a repeated paragraph, is a failure even when the checker passes. Good content for this repository is specific to the unit: its components, its numbers worked out in a line or two, the trade-off it chose, and how it fails.

## Where the findings come from

Every list in a task is the live output of a checker run on `main`. If `main` moved, re-run the command in the task's acceptance section and trust that output over the list in the file. The checkers are standard-library Python 3 scripts in `scripts/`; each one has a docstring that explains the rule it applies.
