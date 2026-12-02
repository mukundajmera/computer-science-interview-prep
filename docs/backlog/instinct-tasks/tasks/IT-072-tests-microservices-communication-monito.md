# IT-072: Add tests for the v2 and v3 tracks of microservices-communication, monitoring-observability, postgresql

- id: IT-072
- type: test
- size: M
- branch: `agent-task/it-072-tests-microservices-communication-monito`
- commit message: `test: add tests for the v2 and v3 tracks of microservices-communication, monitoring-observability, postgresql`
- PR title: `test: add tests for the v2 and v3 tracks of microservices-communication, monitoring-observability, postgresql`
- step: 72 of 116 in RUNBOOK.md
- depends_on: step 71 of RUNBOOK.md: IT-071 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `03-hld-concepts/microservices-communication/java/tests/**`
- `03-hld-concepts/microservices-communication/python/tests/**`
- `03-hld-concepts/monitoring-observability/java/tests/**`
- `03-hld-concepts/monitoring-observability/python/tests/**`
- `03-hld-concepts/postgresql/java/tests/**`
- `03-hld-concepts/postgresql/python/tests/**`
- `resources/executable-sample-inventory.md` (only its rows for files you add or whose test status changes)

**Inventory rule.** `scripts/check_executable_sample_inventory.py` compares `resources/executable-sample-inventory.md` with the code under `00-theory`, `03-hld-concepts` and `06-genai-systems/00-concepts`. Every `.py` or `.java` file outside `tests/` needs one row; a concept and language folder with a test file marks all its rows `tested`, otherwise `illustrative-only`. So if you add a source file there, add its row; if you add the first test file to a `tests/` folder, change that folder's rows from `illustrative-only` to `tested`; if you rename or delete a file, fix its row. Copy the format of the neighbouring rows. Run `python3 -B scripts/check_executable_sample_inventory.py` -> `executable-sample-inventory: ok`.

## Goal
The version-tracks checker counts a track as tested when the language's `tests/` folder has a file or folder whose name carries the track number (for example `test_x_v2.py`, `TestV2Foo.java` or a `v2/` folder), or a non-empty folder named like the track. Tests without a version marker count for v1 only. The tracks below have no such tests. Write real tests for the behaviour that v2 and v3 add.

## Input (everything you need is in this repository)
Tracks without tests (live output of `python3 -B scripts/check_version_tracks.py`):

- `03-hld-concepts/microservices-communication/java`: no tests for v2, v3
- `03-hld-concepts/microservices-communication/python`: no tests for v2, v3
- `03-hld-concepts/monitoring-observability/java`: no tests for v2, v3
- `03-hld-concepts/monitoring-observability/python`: no tests for v2, v3
- `03-hld-concepts/postgresql/java`: no tests for v2, v3
- `03-hld-concepts/postgresql/python`: no tests for v2, v3
Current tests to copy the style from: the `tests/` folder next to each track folder. Checker source: `scripts/check_version_tracks.py` (function that looks for tests).

## Steps
1. For each listed track, open the track's source and the v1 tests. List what the track adds or changes compared with the previous version.
2. Write tests that exercise exactly that behaviour: at least 3 test cases per track, each with a meaningful assertion (state, return value or raised error), including one edge or failure case.
3. Name each test file or folder so the checker sees the track number: Python `test_<thing>_v2.py`, Java `<Thing>V2Test.java`, or a `v2/` folder under `tests/`.
4. Match the framework the unit's existing tests already use: open one existing test file in the same `tests/` folder and copy its style. Most units use JUnit 5 (`org.junit.jupiter`) in Java and pytest functions in Python; in design-pattern units most Java tests are JUnit 5 and only a few use plain `main` (check the existing file, not this sentence). Pattern units use distinct packages (`<pattern>.v1`, `.v2`, `.v3`): for them compile all three version folders and the test together. Never switch frameworks and never add a dependency. Java classes in design-pattern units declare packages such as `package chainofresponsibility.v2;`: put the test in the matching package or import from it, and run with the fully qualified class name.
5. If a track is an exact copy of the previous one, still add marker-named tests that load that folder and pin its current behaviour (the checker only looks at names), and list the copy under follow-ups with the folder names.
5b. If a file in `tests/` already tests v2 or v3 without a marker in its name (for example `test_scaled_ride_service.py`), `git mv` it to a marker name (`test_scaled_ride_service_v2.py`, `ScaledRideServiceV2Test.java`) and fix any doc that names it, instead of writing a duplicate. Python 3.8 is not machine-checked: in every new Python file use `typing.List/Optional/Dict` or put `from __future__ import annotations` at the top; no `list[int]`, no `X | Y`, no `match`.
6. Do not change production code. If a test finds a real bug, report it under follow-ups and write the test so it passes on current behaviour.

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

T1. `python3 -B scripts/check_version_tracks.py | grep -E '03\-hld\-concepts/microservices\-communication|03\-hld\-concepts/monitoring\-observability|03\-hld\-concepts/postgresql'` -> no `TESTS` line for the listed units (except any you reported as exact copies).
T2. Python (pytest 8 or newer is available; if a unit's tests use `unittest` use `python3 -B -m unittest discover -s <dir>` instead): `python3 -B -m pytest -p no:cacheprovider <unit>/python/tests -q` for each unit -> all pass. If an existing test in that folder already fails at import (for example a `ModuleNotFoundError` for a `v2-extended` folder because of a bad `sys.path` line), fixing that path setup is allowed and must be reported.
T3. Java, one version folder at a time (version folders reuse class names, so never compile v1, v2 and v3 together). For JUnit 5 tests you need `junit-platform-console-standalone.jar`: look for it with `find / -name 'junit-platform-console-standalone*.jar' 2>/dev/null`. If it exists, compile the version folder plus the test with `-cp <jar>` and run it with `java -jar <jar> --class-path /tmp/out_<ver> --scan-class-path`. If the jar does not exist, do not download it: compile only the production folder with `javac -d /tmp/out_<ver> <unit>/java/<version folder>/*.java`, and write in the PR body that the Java tests could not be run. For plain `main` tests: `javac -d /tmp/out_<ver> <folder>/*.java <test file> && java -cp /tmp/out_<ver> <fully qualified class>`.
T4. `git add` your new test files first (the runner only sees tracked files), then `python3 -B scripts/run_python_tests.py` (it takes a few minutes; allow 10) -> no failed folder, and `python3 -B scripts/check_java_all_compile.py` -> exit 0.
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

Human step before merge: run the touched Java tests with `java -jar junit-platform-console-standalone.jar` (CI compiles only `v*` folders, never `tests/`).

## Done when
Every listed track has tests that fail if the track's behaviour breaks, and all tests pass.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
