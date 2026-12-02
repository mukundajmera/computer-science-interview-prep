# IT-085: Add the missing v2 and v3 code tracks to distributed-transactions

- id: IT-085
- type: feat
- size: L
- branch: `agent-task/it-085-tracks-distributed-transactions`
- commit message: `feat: add the missing v2 and v3 code tracks to distributed-transactions`
- PR title: `feat: add the missing v2 and v3 code tracks to distributed-transactions`
- step: 85 of 116 in RUNBOOK.md
- depends_on: step 84 of RUNBOOK.md: IT-084 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `03-hld-concepts/distributed-transactions/python/**`
- `03-hld-concepts/distributed-transactions/README.md`
- `03-hld-concepts/distributed-transactions/java/**`
- `resources/executable-sample-inventory.md` (only its rows for files you add or whose test status changes)

**Inventory rule.** `scripts/check_executable_sample_inventory.py` compares `resources/executable-sample-inventory.md` with the code under `00-theory`, `03-hld-concepts` and `06-genai-systems/00-concepts`. Every `.py` or `.java` file outside `tests/` needs one row; a concept and language folder with a test file marks all its rows `tested`, otherwise `illustrative-only`. So if you add a source file there, add its row; if you add the first test file to a `tests/` folder, change that folder's rows from `illustrative-only` to `tested`; if you rename or delete a file, fix its row. Copy the format of the neighbouring rows. Run `python3 -B scripts/check_executable_sample_inventory.py` -> `executable-sample-inventory: ok`.

## Goal
A learner should be able to read v1, then v2, then v3 and see the design improve. This unit stops at v1. Add v2 (extended) and v3 (optimized or production-shaped) in both Java and Python, with the same behaviour, each a real step forward and each with tests.

**Hard scope limit.** Keep this task under about 1,200 changed lines in total. Each of v2 and v3 adds exactly ONE named capability (state it in the PR body), per language. Production code per version per language: 60 to 200 lines. Tests per version per language: 40 to 100 lines. If the unit's v1 is already larger than 200 lines, copy it and change only what the one capability needs. Do not rewrite v1.

## Input (everything you need is in this repository)
Missing tracks (live output of `python3 -B scripts/check_version_tracks.py`):

- `03-hld-concepts/distributed-transactions/java`: missing v2, v3
- `03-hld-concepts/distributed-transactions/python`: missing v2, v3

Existing v1 code (files that exist now):
- `03-hld-concepts/distributed-transactions/python/v1-simple/`: __init__.py, two_phase_commit_coordinator.py
- `03-hld-concepts/distributed-transactions/java/v1-simple/`: Demo.java, TwoPhaseCommitCoordinator.java

Docs that exist for this unit (read them): `03-hld-concepts/distributed-transactions/THEORY.md`, `03-hld-concepts/distributed-transactions/INTERVIEW-QA.md`. The trade-offs in them name what v2 and v3 should add.

Layout to copy: the unit's own v1 folders. Name the new folders `v2-extended` and `v3-optimized` (hyphen) in both languages, matching this unit's v1 separator.

## Steps
1. Read the docs above and v1. Pick the one capability v2 adds and the one v3 adds, from trade-offs the docs name (examples: v2 adds thread safety or a second strategy; v3 adds batching, sharding, a cache layer or failure recovery). Write both, per language, at the top of the PR body.
2. Create the v2 and v3 folders next to v1 with the separator v1 uses (Python: hyphen, e.g. v2-extended; Java: hyphen, e.g. v2-extended). Labels: always `extended` for v2 and `optimized` for v3. Neither may be a copy of the previous version: `scripts/check_duplicate_version_tracks.py` must stay silent for this unit.
3. Each version folder is runnable and self-contained: it compiles and runs alone (no import from another version folder; copy shared classes). Add a demo entry point if v1 has one.
4. Add tests for v2 and v3 in the unit's existing `tests/` folders, named with the track number (`test_<thing>_v2.py`; Java `<Thing>V2Test.java`), at least 4 cases per version including one failure case. Use the test framework the unit's existing tests use (pytest functions in Python; JUnit 5 or plain `main` tests in Java, as the existing Java tests in that folder do). Do not switch frameworks or add a dependency.
5. `03-hld-concepts/distributed-transactions/README.md`: if it exists, add or update a versions table (v1, v2, v3 with one line each). If it does not exist, create it: a title, a two-sentence summary taken from the docs above, and the versions table. Do not edit any other README.
6. Standard library only. Java 11, Python 3.8.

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

T1. `python3 -B scripts/check_version_tracks.py | grep -F '03-hld-concepts/distributed-transactions'` -> no output.
T2. `python3 -B scripts/check_duplicate_version_tracks.py | grep -F '03-hld-concepts/distributed-transactions'` -> no output.
T3. `python3 -B -m pytest -p no:cacheprovider 03-hld-concepts/distributed-transactions/python/tests -q` -> all pass (if the unit's tests use unittest, run `python3 -B -m unittest discover -s 03-hld-concepts/distributed-transactions/python/tests`).
T4. Java, one version folder at a time (never compile v1, v2 and v3 together, they reuse class names): `for v in 03-hld-concepts/distributed-transactions/java/v2* 03-hld-concepts/distributed-transactions/java/v3*; do javac -d /tmp/out_$(basename $v) $v/*.java || echo FAIL $v; done` -> no FAIL. Then run the new Java tests the way the unit's existing tests run: JUnit 5 tests need `junit-platform-console-standalone.jar` (find it with `find / -name 'junit-platform-console-standalone*.jar' 2>/dev/null`; if it is not on the machine do not download it, say in the PR body that the Java tests could not be run); plain `main` tests run with `java -cp /tmp/out_<ver> <fully qualified class>`. Then `python3 -B scripts/check_java_all_compile.py` -> exit 0.
T5. `git add` the new files first, then `python3 -B scripts/run_python_tests.py` (takes a few minutes, allow 10) -> no failed folder.
T6. `python3 -B scripts/check_python38_syntax.py` -> pass.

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

- Python 3.8 is not machine-checked: in every new Python file use `typing.List/Optional/Dict` or put `from __future__ import annotations` at the top; no `list[int]`, no `X | Y`, no `match`.

## Done when
v2 and v3 exist for each required language, each adds the one capability named in the PR body, differs from the previous version, runs on its own, has tests, and the unit README lists them.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,200 added or modified lines (pure deletions do not count), stop and report which part to split.
