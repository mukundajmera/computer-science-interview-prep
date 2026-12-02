# IT-106: Add the missing v2 and v3 code tracks to distributed-workflow-orchestrator

- id: IT-106
- type: feat
- size: L
- branch: `agent-task/it-106-tracks-distributed-workflow-orchestrator`
- commit message: `feat: add the missing v2 and v3 code tracks to distributed-workflow-orchestrator`
- PR title: `feat: add the missing v2 and v3 code tracks to distributed-workflow-orchestrator`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `04-hld-projects/distributed-workflow-orchestrator/java/**`
- `04-hld-projects/distributed-workflow-orchestrator/python/**`
- `04-hld-projects/distributed-workflow-orchestrator/README.md`

## Goal
A learner should be able to read v1, then v2, then v3 and see the design improve. This unit stops at v1. Add v2 (extended) and v3 (optimized or production-shaped) in both Java and Python, with the same behaviour, each a real step forward and each with tests.

## Input (everything you need is in this repository)
Missing tracks (live output of `python3 -B scripts/check_version_tracks.py`):

- `04-hld-projects/distributed-workflow-orchestrator/java`: missing v1 (no v-folders exist; the code sits in src/, move or reorganise it into v1-basic, keeping tests working), v2, v3
Theory to implement against: `04-hld-projects/distributed-workflow-orchestrator/THEORY.md` or `04-hld-projects/distributed-workflow-orchestrator/DESIGN.md` and `04-hld-projects/distributed-workflow-orchestrator/README.md`. Existing code: `04-hld-projects/distributed-workflow-orchestrator/python/v1*` (and `java/v1*`). Layout and naming to copy: a unit that already has all three, for example `04-hld-projects/distributed-cache`.

## Steps
1. Read the theory/design doc and v1. Write down, in the PR body, what v2 adds and what v3 adds (3 to 5 bullets each), chosen from the trade-offs the doc names (for example: v2 adds concurrency safety or a second strategy; v3 adds batching, sharding, caching or failure recovery).
2. Create the `v2-*` and `v3-*` folders next to v1, named like the sibling unit. v2 and v3 must not be copies of the previous version: the `check_duplicate_version_tracks.py` warning must stay silent for this unit.
3. Each version is runnable and self-contained: a version folder compiles and runs on its own (no import from another version folder; copy shared classes). Add a demo entry point if v1 has one.
4. Add tests for v2 and v3 in the unit's existing `tests/` folders, named with the track number (`test_<thing>_v2.py`, `<Thing>V2Test.java`), at least 4 cases per version, including a failure case.
5. Update the unit README's versions table, and `03-hld-concepts/README.md` or the project README row if it lists code versions.
6. Keep to the standard library. Java 11, Python 3.8.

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
1. `python3 -B scripts/check_version_tracks.py | grep -F '04-hld-projects/distributed-workflow-orchestrator'` -> no output.
2. `python3 -B scripts/check_duplicate_version_tracks.py | grep -F 'distributed-workflow-orchestrator'` -> no WARN line.
3. `python3 -B -m unittest discover -s 04-hld-projects/distributed-workflow-orchestrator/python/tests` -> all pass (with `PYTHONDONTWRITEBYTECODE=1`).
3. Java: compile each version folder alone and run its demo and test: `javac -d /tmp/out 04-hld-projects/distributed-workflow-orchestrator/java/v2*/*.java && javac -d /tmp/out3 04-hld-projects/distributed-workflow-orchestrator/java/v3*/*.java`; then `python3 -B scripts/check_java_all_compile.py` -> exit 0.
4. `python3 -B scripts/run_python_tests.py` -> no failed folder.
5. `python3 -B scripts/check_python38_syntax.py` -> pass.
1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
6. `git diff --stat main...HEAD` -> only the allowed files.

## Done when
v2 and v3 exist for each required language, differ from the previous version, run on their own, have tests, and the unit README lists them.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 changed lines, stop and report which part to split.
