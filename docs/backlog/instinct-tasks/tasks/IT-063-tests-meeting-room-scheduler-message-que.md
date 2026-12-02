# IT-063: Add tests for the v2 and v3 tracks of meeting-room-scheduler, message-queue, movie-ticket-booking, notification-service

- id: IT-063
- type: test
- size: M
- branch: `agent-task/it-063-tests-meeting-room-scheduler-message-que`
- commit message: `test: add tests for the v2 and v3 tracks of meeting-room-scheduler, message-queue, movie-ticket-booking, notification-service`
- PR title: `test: add tests for the v2 and v3 tracks of meeting-room-scheduler, message-queue, movie-ticket-booking, notification-service`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `02-lld-projects/meeting-room-scheduler/java/tests/**`
- `02-lld-projects/meeting-room-scheduler/python/tests/**`
- `02-lld-projects/message-queue/java/tests/**`
- `02-lld-projects/message-queue/python/tests/**`
- `02-lld-projects/movie-ticket-booking/java/tests/**`
- `02-lld-projects/movie-ticket-booking/python/tests/**`
- `02-lld-projects/notification-service/java/tests/**`
- `02-lld-projects/notification-service/python/tests/**`

## Goal
The version-tracks checker counts a track as tested when the language's `tests/` folder has a file or folder whose name carries the track number (for example `test_x_v2.py`, `TestV2Foo.java` or a `v2/` folder), or a non-empty folder named like the track. Tests without a version marker count for v1 only. The tracks below have no such tests. Write real tests for the behaviour that v2 and v3 add.

## Input (everything you need is in this repository)
Tracks without tests (live output of `python3 -B scripts/check_version_tracks.py`):

- `02-lld-projects/meeting-room-scheduler/java`: no tests for v2, v3
- `02-lld-projects/meeting-room-scheduler/python`: no tests for v2, v3
- `02-lld-projects/message-queue/python`: no tests for v2
- `02-lld-projects/movie-ticket-booking/java`: no tests for v2, v3
- `02-lld-projects/movie-ticket-booking/python`: no tests for v2, v3
- `02-lld-projects/notification-service/python`: no tests for v2, v3
Current tests to copy the style from: the `tests/` folder next to each track folder. Checker source: `scripts/check_version_tracks.py` (function that looks for tests).

## Steps
1. For each listed track, open the track's source and the v1 tests. List what the track adds or changes compared with the previous version.
2. Write tests that exercise exactly that behaviour: at least 3 test cases per track, each with a meaningful assertion (state, return value or raised error), including one edge or failure case.
3. Name each test file or folder so the checker sees the track number: Python `test_<thing>_v2.py`, Java `<Thing>V2Test.java`, or a `v2/` folder under `tests/`.
4. Java tests are plain `main` tests in the same style as the existing ones (no JUnit, no external jars). Python tests use `unittest` and the same `sys.path` setup as the existing tests.
5. If a track has no behaviour change versus the previous one (an exact copy), do not invent tests: report it under follow-ups with the folder names.
6. Do not change production code. If a test finds a real bug, report it under follow-ups and write the test so it passes on current behaviour.

**Rules that apply to every task (read before you start).**
- Work only in the allowed files. Do not edit `.github/workflows/` (only task IT-900 may), `scripts/`, `resources/templates/`, `04-hld-projects/DESIGN-TEMPLATE.md`, any `AGENTS.md`, or any file not listed. Task IT-900 lowers the CI baselines after everything else is merged.
- Content must be original prose or code you write. No text copied from paid courses, books, blogs or other sites. No invented benchmark numbers, no fake sources or URLs. Worked numbers must be simple arithmetic you show.
- Java is 11+ with no external libraries. Python is 3.8+ with the standard library only (no `list[int]`, no `X | Y` types, no `match`, no walrus-heavy code). Tests are plain `main`-method tests in Java and `unittest`/`pytest` style in Python, like the tests already in the same unit.
- Keep Java and Python behaviour the same wherever a unit has both.
- Follow the heading and emoji style of the neighbouring docs. Keep every existing link working. Do not rename or delete folders.
- Before editing a unit, read its `README.md`, `DESIGN.md` (or `THEORY.md`) and the code in its `java/` and `python/` folders so what you write is accurate for this unit.
- Never leave `__pycache__`, `.class` or `.pytest_cache` files in the tree (a CI check fails on them). Run Python with `python3 -B` and compile Java with `javac -d /tmp/out`.
- Do not run `git add -A` blindly; check `git status --short` and stage only allowed files.

## Acceptance checks (run from the repo root, paste real output into the PR body)

Task checks:

T1. `python3 -B scripts/check_version_tracks.py | grep -E '02\-lld\-projects/meeting\-room\-scheduler|02\-lld\-projects/message\-queue|02\-lld\-projects/movie\-ticket\-booking|02\-lld\-projects/notification\-service'` -> no `TESTS` line for the listed units (except any you reported as exact copies).
T2. Python: `python3 -B -m unittest discover -s <unit>/python/tests` for each unit -> all pass. (Set `PYTHONDONTWRITEBYTECODE=1`.)
T3. Java, one version folder at a time (version folders can reuse class names, so never compile v1, v2 and v3 together): find the test class with `grep -l 'static void main' <unit>/java/tests/*.java`, then for each new test: `javac -d /tmp/out_<ver> <unit>/java/<version folder>/*.java <unit>/java/tests/<File>.java && java -cp /tmp/out_<ver> <ClassName>` -> the test's success line (usually `All tests passed.`), no exception.
T4. `python3 -B scripts/run_python_tests.py` -> no failed folder. `python3 -B scripts/check_java_all_compile.py` -> exit 0.

Common checks (run these as well as the task checks above):

C1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
C2. `git diff --name-only origin/main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
C3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
C4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
C5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
C6. `git diff --stat origin/main...HEAD` -> only the allowed files.

## Done when
Every listed track has tests that fail if the track's behaviour breaks, and all tests pass.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 changed lines, stop and report which part to split.
