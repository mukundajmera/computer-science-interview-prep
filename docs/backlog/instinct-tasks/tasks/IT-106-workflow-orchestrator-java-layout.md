# IT-106: Move the workflow-orchestrator Java versions out of java/src so the track checker sees them

- id: IT-106
- type: refactor
- size: S
- branch: `agent-task/it-106-workflow-orchestrator-java-layout`
- commit message: `refactor: move the workflow-orchestrator Java versions out of java/src so the track checker sees them`
- PR title: `refactor: move the workflow-orchestrator Java versions out of java/src so the track checker sees them`
- step: 106 of 116 in RUNBOOK.md
- depends_on: step 105 of RUNBOOK.md: IT-105 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `04-hld-projects/distributed-workflow-orchestrator/java/**`
- `04-hld-projects/distributed-workflow-orchestrator/README.md`

## Goal
The Java code already has three versions, but they sit in `java/src/v1_basic`, `java/src/v2_extended` and `java/src/v3_optimized`. The version-tracks checker looks for version folders directly under `java/`, so it reports no Java tracks. Move them. No code changes, no new code.

## Input (everything you need is in this repository)
Current layout (all exist now): `04-hld-projects/distributed-workflow-orchestrator/java/src/v1_basic`, `04-hld-projects/distributed-workflow-orchestrator/java/src/v2_extended`, `04-hld-projects/distributed-workflow-orchestrator/java/src/v3_optimized`, and tests in `04-hld-projects/distributed-workflow-orchestrator/java/tests/v1_basic`, `v2_extended`, `v3_optimized`. Python already has `v1-basic`, `v2-extended`, `v3-optimized`. Live finding: `TRACK 04-hld-projects/distributed-workflow-orchestrator/java: no java track folders found`. Nothing references `java/src` in docs or scripts (check with `grep -rn 'java/src' 04-hld-projects/distributed-workflow-orchestrator`).

## Steps
1. `git mv 04-hld-projects/distributed-workflow-orchestrator/java/src/v1_basic 04-hld-projects/distributed-workflow-orchestrator/java/v1_basic`, and the same for `v2_extended` and `v3_optimized`. Remove the empty `java/src` folder.
2. Source files declare packages such as `package v1_basic;`; keep them unchanged. Compile each version folder with `-d` so the package folders are created under the output directory.
3. If `README.md` mentions where the Java code lives, update the path. Do not change any other file.
4. Do not edit Java code except an `import` or path line if a compile error forces it; report any such change.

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

T1. `python3 -B scripts/check_version_tracks.py | grep -F '04-hld-projects/distributed-workflow-orchestrator'` -> no output.
T2. `for v in v1_basic v2_extended v3_optimized; do javac -d /tmp/out_$v 04-hld-projects/distributed-workflow-orchestrator/java/$v/*.java || echo FAIL $v; done` -> no FAIL.
T3. `python3 -B scripts/check_java_all_compile.py` -> exit 0.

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
The three Java version folders sit directly under `java/`, still compile, and the tracks checker reports nothing for this unit.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
