# IT-014: Deepen 8 thin docs in job-scheduler, key-value-store-lsm, library-management, linkedin-connection

- id: IT-014
- type: docs
- size: M
- branch: `agent-task/it-014-deepen-job-scheduler-key-value-store-lsm`
- commit message: `docs: deepen 8 thin docs in job-scheduler, key-value-store-lsm, library-management, linkedin-connection`
- PR title: `docs: deepen 8 thin docs in job-scheduler, key-value-store-lsm, library-management, linkedin-connection`
- step: 14 of 116 in RUNBOOK.md
- depends_on: step 13 of RUNBOOK.md: IT-013 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `02-lld-projects/job-scheduler/FOLLOW-UPS.md`
- `02-lld-projects/job-scheduler/PITFALLS.md`
- `02-lld-projects/job-scheduler/PROBLEM.md`
- `02-lld-projects/job-scheduler/RUBRIC.md`
- `02-lld-projects/key-value-store-lsm/DESIGN.md`
- `02-lld-projects/key-value-store-lsm/PROBLEM.md`
- `02-lld-projects/library-management/PROBLEM.md`
- `02-lld-projects/linkedin-connection/PROBLEM.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `02-lld-projects/job-scheduler`
- `02-lld-projects/job-scheduler/FOLLOW-UPS.md`: 138 words now, floor 400, so add at least 262 words (aim for 322 more). Cover: follow-up questions an interviewer asks next, each with a short strong-answer outline and the trade-off to name. Style reference (same doc type, not thin): the unit's other docs.
- `02-lld-projects/job-scheduler/PITFALLS.md`: 155 words now, floor 400, so add at least 245 words (aim for 305 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix. Style reference (same doc type, not thin): the unit's other docs.
- `02-lld-projects/job-scheduler/PROBLEM.md`: 341 words now, floor 400, so add at least 59 words (aim for 119 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- `02-lld-projects/job-scheduler/RUBRIC.md`: 165 words now, floor 400, so add at least 235 words (aim for 295 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `02-lld-projects/job-scheduler/PROBLEM.md`, `02-lld-projects/job-scheduler/APPROACH.md`, `02-lld-projects/job-scheduler/DESIGN.md`, `02-lld-projects/job-scheduler/CODE-WALKTHROUGH.md`, `02-lld-projects/job-scheduler/STRONG-ANSWER.md`, `02-lld-projects/job-scheduler/java`, `02-lld-projects/job-scheduler/python`.

### `02-lld-projects/key-value-store-lsm`
- `02-lld-projects/key-value-store-lsm/DESIGN.md`: 231 words now, floor 400, so add at least 169 words (aim for 229 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers. Style reference (same doc type, not thin): the unit's other docs.
- `02-lld-projects/key-value-store-lsm/PROBLEM.md`: 293 words now, floor 400, so add at least 107 words (aim for 167 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `02-lld-projects/key-value-store-lsm/PROBLEM.md`, `02-lld-projects/key-value-store-lsm/APPROACH.md`, `02-lld-projects/key-value-store-lsm/DESIGN.md`, `02-lld-projects/key-value-store-lsm/CODE-WALKTHROUGH.md`, `02-lld-projects/key-value-store-lsm/STRONG-ANSWER.md`, `02-lld-projects/key-value-store-lsm/java`, `02-lld-projects/key-value-store-lsm/python`.

### `02-lld-projects/library-management`
- `02-lld-projects/library-management/PROBLEM.md`: 391 words now, floor 400, so add at least 9 words (aim for 69 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `02-lld-projects/library-management/PROBLEM.md`, `02-lld-projects/library-management/APPROACH.md`, `02-lld-projects/library-management/DESIGN.md`, `02-lld-projects/library-management/CODE-WALKTHROUGH.md`, `02-lld-projects/library-management/STRONG-ANSWER.md`, `02-lld-projects/library-management/java`, `02-lld-projects/library-management/python`.

### `02-lld-projects/linkedin-connection`
- `02-lld-projects/linkedin-connection/PROBLEM.md`: 374 words now, floor 400, so add at least 26 words (aim for 86 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `02-lld-projects/linkedin-connection/PROBLEM.md`, `02-lld-projects/linkedin-connection/APPROACH.md`, `02-lld-projects/linkedin-connection/DESIGN.md`, `02-lld-projects/linkedin-connection/CODE-WALKTHROUGH.md`, `02-lld-projects/linkedin-connection/STRONG-ANSWER.md`, `02-lld-projects/linkedin-connection/java`, `02-lld-projects/linkedin-connection/python`.

Checker source: `scripts/check_doc_depth.py`.

## Steps
1. Read the unit first. Write only what is true for this unit's design and code.
2. Add content under the doc's existing headings and add new topics only as `###` subheadings under an existing `##` heading; never add, rename or remove a `##` heading. Do not pad: no repeated sentences, no lists of generic advice, no restating the heading.
3. Include at least one concrete example or small worked number per doc where the doc type allows it.
4. Count words the way the checker does (it ignores fenced code): re-run the checker after each doc.
5. Do not copy a paragraph from another doc. `check_doc_duplication` flags a paragraph of 40 words or more that appears in more than two docs.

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

T1. `python3 -B scripts/check_doc_depth.py | grep -E '02\-lld\-projects/job\-scheduler/FOLLOW\-UPS\.md|02\-lld\-projects/job\-scheduler/PITFALLS\.md|02\-lld\-projects/job\-scheduler/PROBLEM\.md|02\-lld\-projects/job\-scheduler/RUBRIC\.md|02\-lld\-projects/key\-value\-store\-lsm/DESIGN\.md|02\-lld\-projects/key\-value\-store\-lsm/PROBLEM\.md|02\-lld\-projects/library\-management/PROBLEM\.md|02\-lld\-projects/linkedin\-connection/PROBLEM\.md'` -> no output.
T2. Run this and expect no output (it lists any repeated paragraph that touches your files):

```bash
python3 -B - <<'PY'
import re, sys
sys.dont_write_bytecode = True
sys.path.insert(0, 'scripts')
from pathlib import Path
import check_doc_duplication as d
root = Path('.').resolve(); seen = {}
for p in d.markdown_files(root):
    rel = p.relative_to(root).as_posix()
    for para in d.paragraphs(p.read_text(encoding='utf-8')):
        if len(para.split()) >= 40: seen.setdefault(para, set()).add(rel)
pat = re.compile(r'02\-lld\-projects/job\-scheduler/FOLLOW\-UPS\.md|02\-lld\-projects/job\-scheduler/PITFALLS\.md|02\-lld\-projects/job\-scheduler/PROBLEM\.md|02\-lld\-projects/job\-scheduler/RUBRIC\.md|02\-lld\-projects/key\-value\-store\-lsm/DESIGN\.md|02\-lld\-projects/key\-value\-store\-lsm/PROBLEM\.md|02\-lld\-projects/library\-management/PROBLEM\.md|02\-lld\-projects/linkedin\-connection/PROBLEM\.md')
for para, docs in seen.items():
    if len(docs) > 2 and any(pat.search(x) for x in docs): print(sorted(docs)[:6], para[:80])
PY
```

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
Every listed doc is at or above its floor and passes the checks, with original content only.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
