# Instinct tasks: closing the remaining content gaps

This folder holds 116 self-contained tasks for an AI coding agent (Instinct AI). Each task closes a named set of findings from the repository's own checkers. A task file lists its exact input, the files it may edit, the steps, the commands that prove it is done, and the rules to follow. Nothing depends on chat history or on files outside this repository.

Start with [INDEX.md](./INDEX.md). Open one task file at a time.

## What is open (on `main` after PRs 319, 320, 354, 356)

| Gap | Live count | Checker | Tasks |
|---|---:|---|---|
| Docs missing standard headings | 22 files | `scripts/check_doc_headings.py` | IT-001 to IT-006 |
| Thin docs under the 400-word floor | 266 docs | `scripts/check_doc_depth.py` | the `deepen` tasks |
| Repeated paragraphs in more than two docs | 174 | `scripts/check_doc_duplication.py` | the `dedupe` tasks and the ai-search-engine task |
| Version-track findings | 469 (338 missing tests, 131 missing tracks) | `scripts/check_version_tracks.py` | the `tests` and `tracks` tasks |
| CI baselines | 8 ceilings | `.github/workflows/repo-smoke.yml` | IT-900 (last) |

Already closed in unmerged PRs: code fences (PR 366), quiz format (PR 366), coding-problem complexity (PR 367). Those PRs must merge before IT-900, which then sets their ceilings to 0 (it stops if they have not merged).

Not tasks, waiting for an owner decision: `02-lld-projects/api-gateway-middleware` and `02-lld-projects/circuit-breaker-engine` miss v2 and v3 because they overlap the finished `api-gateway` and `circuit-breaker` units. Do not build or deepen them until the owner says merge or keep. Their 8 missing-track findings are the only version-track findings left when every `tests` and `tracks` task is merged, so IT-900 expects that ceiling to be 8, not 0.

Also out of scope: the `check_duplicate_version_tracks.py` warnings for `restaurant-management` (v1 and v2 identical in Python, v2 and v3 identical in Java). They are warnings, not ceilinged findings. A tracks task only has to keep its own unit silent.

The 111 `ADVISE` lines from `check_unit_structure.py` are recommendations (CAPACITY.md, CODE-WALKTHROUGH.md), not gaps. They are out of scope.

## How to work a task

1. Make sure your checkout is current `main`. Create the branch named in the task.
2. Read the whole task file. Read the folder it points at before you write anything.
3. Do the steps. Stay inside the allowed files.
4. Run every acceptance check in the task. Paste the real command output into the PR body. If a check fails, fix it; do not edit the checker or the baseline to make it pass.
5. Open the pull request and stop. A human merges. Do not enable auto-merge.
6. In the PR body, add a `Not done / follow-ups` section. Write `none` if there is nothing.

## Run order

1. IT-001 to IT-006 (headings), independent.
2. The `deepen` tasks (thin docs), independent of each other.
3. The `dedupe` tasks and the ai-search-engine task. A `dedupe` task names in `depends_on` any `deepen` task that touches the same files; wait for those to merge, then re-run the checker and work from the live output.
4. The `tests` tasks, then the `tracks` tasks. A `tracks` task for a unit comes after any `tests` task for the same unit.
5. IT-900 last.

If two open PRs touch the same file, the later one rebases on `main` and re-runs the checker. A conflict is resolved by taking `main` and re-applying the change, never by dropping the other PR's text.

## Definition of done for every task

- The task's own acceptance checks pass.
- `python3 -B scripts/check_repo_smoke.py` prints PASS for every line.
- No file outside the allowed list changed (`git diff --stat origin/main...HEAD`).
- No generated files left behind (`__pycache__`, `.class`, `.pytest_cache`). The tracked-artifact check fails on them.
- All new text and code is original, accurate for the unit, and free of invented numbers or sources.

## Quality bar for content

Reviewers reject a change that only moves the checker's number. A doc that is long but says nothing, or that restates its headings, or that swaps a few words in a repeated paragraph, is a failure even when the checker passes. Good content for this repository is specific to the unit: its components, its numbers worked out in a line or two, the trade-off it chose, and how it fails.

## Where the findings come from

Every list in a task is the live output of a checker run on `main`. If `main` moved, re-run the command in the task's acceptance section and trust that output over the list in the file. The checkers are standard-library Python 3 scripts in `scripts/`; each one has a docstring that explains the rule it applies.
