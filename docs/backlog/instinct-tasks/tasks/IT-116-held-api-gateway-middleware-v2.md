# IT-116: Add v2 (extended) code to api-gateway-middleware

- id: IT-116
- type: feat
- size: L
- branch: `agent-task/it-116-api-gateway-middleware-v2`
- commit message: `feat: add the v2 track to api-gateway-middleware`
- PR title: `feat: add the v2 track to api-gateway-middleware`
- step: 1 of 5 in the held-unit pack (run after IT-900, in order IT-116 to IT-120)
- depends_on: IT-900 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `02-lld-projects/api-gateway-middleware/java/v2-extended/**`
- `02-lld-projects/api-gateway-middleware/python/v2-extended/**`
- `02-lld-projects/api-gateway-middleware/java/tests/**`
- `02-lld-projects/api-gateway-middleware/python/tests/**`
- `02-lld-projects/api-gateway-middleware/README.md` (create if absent; versions table only)
- `02-lld-projects/lld-doc-coverage-matrix.md` (only the row for this unit)
- `02-lld-projects/api-gateway-middleware/PITFALLS.md`

## Goal
`02-lld-projects/api-gateway-middleware` is a held unit: it has only v1 (`v1-basic`) in Java and Python and its checker rows read `missing v2 track`. The owner approved building it (2026-12-10). Add `v2-extended` in both languages, behaving the same in both. Unit: filter chain (Chain of Responsibility) middleware: Filter, FilterChain, AuthenticationFilter, RateLimitingFilter, CircuitBreakerFilter, LoggingFilter.

## Input (everything you need is in this repository)
Live findings (re-run, trust the checker): `python3 -B scripts/check_version_tracks.py | grep -F '02-lld-projects/api-gateway-middleware'` shows `missing v2 track` for `java` and `python`.

Existing v1 code: `02-lld-projects/api-gateway-middleware/java/v1-basic/` and `02-lld-projects/api-gateway-middleware/python/v1-basic/`. Existing tests: `02-lld-projects/api-gateway-middleware/java/tests/ApiGatewayMiddlewareTest.java` and `02-lld-projects/api-gateway-middleware/python/tests/test_api_gateway_middleware.py`. Docs to read first: `02-lld-projects/api-gateway-middleware/DESIGN.md`, `APPROACH.md`, `CODE-WALKTHROUGH.md`, `FOLLOW-UPS.md`, `PITFALLS.md`.

Overlap warning: the unit `02-lld-projects/api-gateway` already has v2 and v3. Read its `v2-extended` code and make this unit's v2 do something *different*, so the two do not duplicate. The capability for this task:

> Route-scoped filter pipelines: a global filter list plus per-route filters, each filter with an explicit integer order, merged and sorted when a route is registered; one new filter-chain behaviour test per ordering rule. Also deepen PITFALLS.md to at least 420 words.

If the unit's own docs name a better trade-off, use that and say so at the top of the PR body. A v2 must not be a copy of v1 or of the other unit's v2.

Layout to copy: the unit's own v1 folders (`v1-basic`, hyphen). Name the new folder `v2-extended` in both languages.

## Steps
1. Read the docs and v1 code. Write the one capability v2 adds, per language, at the top of the PR body.
2. Create `java/v2-extended/` and `python/v2-extended/` next to v1. The folder compiles and runs alone (copy shared classes; no import from another version folder). Add a demo entry point if v1 has one.
3. Add tests in the existing `tests/` folders, named with the track number: Java `<Thing>V2Test.java` (the file name must contain `V2`; the checker maps tests to tracks by file name), Python `test_<thing>_v2.py`. At least 5 cases including one failure case, deterministic (inject the clock and any random source; never `sleep`). Use JUnit 5 and pytest as the existing tests in that unit do.
4. `02-lld-projects/api-gateway-middleware/README.md`: add or update a versions table (v1, v2, v3 with one line each; mark the version you did not build as planned).
5. `02-lld-projects/lld-doc-coverage-matrix.md`: update only this unit's row.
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

T1. `python3 -B scripts/check_version_tracks.py | grep -F '02-lld-projects/api-gateway-middleware'` -> no output.
T2. `python3 -B scripts/check_duplicate_version_tracks.py | grep -F '02-lld-projects/api-gateway-middleware'` -> no output.
T3. `python3 -B -m pytest -p no:cacheprovider 02-lld-projects/api-gateway-middleware/python/tests -q` -> all pass (if the unit's tests use unittest, run `python3 -B -m unittest discover -s 02-lld-projects/api-gateway-middleware/python/tests`).
T4. Java, one version folder at a time (never compile v1, v2 and v3 together, they reuse class names): `for v in 02-lld-projects/api-gateway-middleware/java/v2* 02-lld-projects/api-gateway-middleware/java/v3*; do javac -d /tmp/out_$(basename $v) $v/*.java || echo FAIL $v; done` -> no FAIL. Then run the new Java tests the way the unit's existing tests run: JUnit 5 tests need `junit-platform-console-standalone.jar` (find it with `find / -name 'junit-platform-console-standalone*.jar' 2>/dev/null`; if it is not on the machine do not download it, say in the PR body that the Java tests could not be run); plain `main` tests run with `java -cp /tmp/out_<ver> <fully qualified class>`. Then `python3 -B scripts/check_java_all_compile.py` -> exit 0.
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
`check_version_tracks.py` shows no `v2` finding for this unit, the new folder adds the one named capability, differs from v1 and from the other unit's v2, runs on its own, and has passing tests in both languages.

## If you cannot finish
Open no half-done PR. Report what you finished and did not under `Not done / follow-ups`. If the change would pass about 1,200 added lines, stop and report where to split.
