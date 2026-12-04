# IT-900: Lower the CI ratchet baselines to the live counts

- id: IT-900
- type: chore
- size: S
- branch: `agent-task/it-900-lower-baselines`
- commit message: `chore: lower the CI ratchet baselines to the live counts`
- PR title: `chore: lower the CI ratchet baselines to the live counts`
- step: 116 of 116 in RUNBOOK.md
- depends_on: every other task merged (all 115 steps of RUNBOOK.md) and PRs 366, 367, 368 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `.github/workflows/repo-smoke.yml`

## Goal
Each content checker has a ceiling in the `BASELINE` list of `repo-smoke.yml`. When the live count is lower than the ceiling, CI prints 'lower the baseline'. After the other tasks merged, set every ceiling to its live count so the gains cannot be lost. This is the only task allowed to edit the workflow, and only that list.

## Input (everything you need is in this repository)
Precondition: run the eight commands below on current `main`. Three of them must already read 0: code fences (`check_code_fences.py`), quiz format (`check_quiz_flashcard_format.py`) and coding problems (`check_coding_problem_report.py`). If one does not, stop, change nothing and report which checker and which lines: PR 366 or 367 may not have merged, or an earlier step added an untagged fence or a bad heading.

- `python3 -B scripts/check_unit_structure.py | tail -1` (number before 'missing'; expected 0)
- `python3 -B scripts/check_doc_headings.py | tail -1` ('with gaps'; expected 0)
- `python3 -B scripts/check_version_tracks.py | tail -1` ('findings'; expected 8, the four missing-track findings for each of the two held units `api-gateway-middleware` and `circuit-breaker-engine`)
- `python3 -B scripts/check_diagram_presence.py | tail -1` ('without a diagram'; expected 0)
- `python3 -B scripts/check_code_fences.py | tail -1` ('findings'; must be 0)
- `python3 -B scripts/check_doc_duplication.py | tail -1` ('repeated paragraphs'; expected 0)
- `python3 -B scripts/check_quiz_flashcard_format.py | tail -1` ('findings'; must be 0)
- `python3 -B scripts/check_coding_problem_report.py | tail -1` ('findings'; must be 0)

File to edit: `.github/workflows/repo-smoke.yml`, the `BASELINE = [` list (each row is `("script", r"regex", number)`). The thin-doc count (`check_doc_depth.py`) has no ceiling in this list; do not add one.

## Steps
1. Run the eight commands on current `main`.
2. Replace each `number` in the list with the live count. Never raise a number. If a live count is higher than the 'expected' value above, stop and report which checker and which finding line; do not set the ceiling to a higher number than it has now.
3. Change nothing else in the workflow.

**Rules that apply to every task (read before you start).**
- Work only in the allowed files. Do not edit `.github/workflows/` (only task IT-900 may), `scripts/`, `resources/templates/`, `04-hld-projects/DESIGN-TEMPLATE.md`, any `AGENTS.md`, or any file not listed. Task IT-900 lowers the CI baselines after everything else is merged.
- Content must be original prose or code you write. No text copied from paid courses, books, blogs or other sites. No invented benchmark numbers, no fake sources or URLs. Worked numbers must be simple arithmetic you show.
- Java is 11+ with no external libraries. Python is 3.8+ with the standard library only (no `list[int]`, no `X | Y` types, no `match`, no walrus-heavy code). Tests copy the style of the tests already in the same unit: Java tests copy the framework of an existing test file in the same `tests/` folder (JUnit 5 in most units, plain `main` tests in design-pattern units). If `junit-platform-console-standalone.jar` is not on the machine, write JUnit tests so they compile against that API and say in the PR body that they were compiled but not run. Load each version under a unique module name (`<module>_v2`, `<module>_v3`) with `importlib`, as the existing v1 test does; never reuse the v1 name or a plain import, which silently tests v1.
- Keep Java and Python behaviour the same wherever a unit has both.
- Follow the heading and emoji style of the neighbouring docs. Keep every existing link working. Do not rename or delete folders.
- Before editing a unit, read its `README.md`, `DESIGN.md` (or `THEORY.md`) and the code in its `java/` and `python/` folders so what you write is accurate for this unit.
- Never leave `__pycache__`, `.class` or `.pytest_cache` files in the tree (a CI check fails on them). Run Python with `python3 -B` and compile Java with `javac -d /tmp/out`.
- Do not run `git add -A` blindly; check `git status --short` and stage only allowed files.

## Acceptance checks (run from the repo root, paste real output into the PR body)

Task checks:

T1. `python3 -B scripts/check_repo_smoke.py` -> every line PASS.
T2. For every row, the live count equals the number in the file.

Common checks (run these as well as the task checks above):

C1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
C2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> no output, or `readability-style: ok`.
C3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
C4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok`. In `06-genai-systems/` Markdown never write these terms unless the line ends with `As of YYYY-MM-DD`: context window, context-window, OpenAI, Anthropic, Claude, Gemini, GPT-3.5, GPT-4 (any variant), Pinecone, Weaviate, moderation API, safety API, toxicity API, price, pricing, cost per, credit(s). Say "token budget" or "the model's input limit" instead. The ledger file `resources/GENAI-CURRENTNESS-LEDGER.md` is not in any allowed list: never edit it.
C5. `python3 -B scripts/check_repo_smoke.py` -> exit code 0 and no line starts with `FAIL` or `BLOCKED` (other lines such as `summary:` are fine).
C6. `git diff --stat main...HEAD` -> only the allowed files.
C7. `python3 -B scripts/check_doc_headings.py | tail -1` -> `0 with gaps` (a new or renamed `##` heading can reopen gaps, so add new topics as `###` under an existing `##`).
C8. Regression guard: run `python3 -B scripts/check_code_fences.py | tail -1`, `check_quiz_flashcard_format.py | tail -1` and `check_coding_problem_report.py | tail -1` -> each reads `0 findings`. Run `check_unit_structure.py`, `check_diagram_presence.py`, `check_doc_headings.py`, `check_version_tracks.py` and `check_doc_duplication.py` (`| tail -1`) and compare with the same commands on local `main` before you started: no count may rise. Tag every new code fence with a language. If a count rose, the cause is your change: fix it.
C9. `python3 -B scripts/check_hld_project_readiness.py` -> exit 0 (CI runs it; matters when you edit under `04-hld-projects/` or `06-genai-systems/02-llm-hld-projects/`).

## Done when
Every baseline equals its live count and the workflow is otherwise unchanged.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
