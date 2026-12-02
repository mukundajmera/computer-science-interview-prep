# IT-900: Lower the CI ratchet baselines to the live counts

- id: IT-900
- type: chore
- size: S
- branch: `agent-task/it-900-lower-baselines`
- commit message: `chore: lower the CI ratchet baselines to the live counts`
- PR title: `chore: lower the CI ratchet baselines to the live counts`
- depends_on: all other IT tasks merged
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `.github/workflows/repo-smoke.yml`

## Goal
Each content checker has a ceiling in the `BASELINE` list of `repo-smoke.yml`. When the live count is lower than the ceiling, CI prints 'lower the baseline'. After the other tasks merged, set every ceiling to its live count so the gains cannot be lost.

## Input (everything you need is in this repository)
Run each checker on current `main` and read the count:

- `python3 -B scripts/check_unit_structure.py | tail -1` (number before 'missing')
- `python3 -B scripts/check_doc_headings.py | tail -1` ('with gaps')
- `python3 -B scripts/check_version_tracks.py | tail -1` ('findings')
- `python3 -B scripts/check_diagram_presence.py | tail -1` ('without a diagram')
- `python3 -B scripts/check_code_fences.py | tail -1` ('findings')
- `python3 -B scripts/check_doc_duplication.py | tail -1` ('repeated paragraphs')
- `python3 -B scripts/check_quiz_flashcard_format.py | tail -1` ('findings')
- `python3 -B scripts/check_coding_problem_report.py | tail -1` ('findings')

File to edit: `.github/workflows/repo-smoke.yml`, the `BASELINE = [` list (each row is `("script", r"regex", number)`).

## Steps
1. Run the eight commands on current `main`.
2. Replace each `number` in the list with the live count. Never raise a number; if a live count is higher than its ceiling, stop and report which checker and which new finding.
3. Change nothing else in the workflow.

**Rules that apply to every task (read before you start).**
- Work only in the allowed files. Do not edit `.github/workflows/`, `scripts/`, `resources/templates/`, `04-hld-projects/DESIGN-TEMPLATE.md`, any `AGENTS.md`, or any file not listed. A separate final task lowers the CI baselines.
- Content must be original prose or code you write. No text copied from paid courses, books, blogs or other sites. No invented benchmark numbers, no fake sources or URLs. Worked numbers must be simple arithmetic you show.
- Java is 11+ with no external libraries. Python is 3.8+ with the standard library only (no `list[int]`, no `X | Y` types, no `match`, no walrus-heavy code). Tests are plain `main`-method tests in Java and `unittest`/`pytest` style in Python, like the tests already in the same unit.
- Keep Java and Python behaviour the same wherever a unit has both.
- Follow the heading and emoji style of the neighbouring docs. Keep every existing link working. Do not rename or delete folders.
- Before editing a unit, read its `README.md`, `DESIGN.md` (or `THEORY.md`) and the code in its `java/` and `python/` folders so what you write is accurate for this unit.
- Never leave `__pycache__`, `.class` or `.pytest_cache` files in the tree (a CI check fails on them). Run Python with `python3 -B` and compile Java with `javac -d /tmp/out`.
- Do not run `git add -A` blindly; check `git status --short` and stage only allowed files.

## Acceptance checks (run from the repo root, paste real output into the PR body)
1. `python3 -B scripts/check_repo_smoke.py` -> every line PASS.
2. For every row the live count equals the number in the file.
1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
6. `git diff --stat main...HEAD` -> only the allowed files.

## Done when
Every baseline equals its live count and the workflow is otherwise unchanged.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 changed lines, stop and report which part to split.
