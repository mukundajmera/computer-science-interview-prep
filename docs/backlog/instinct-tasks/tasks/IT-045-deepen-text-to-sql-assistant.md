# IT-045: Deepen 5 thin docs in text-to-sql-assistant

- id: IT-045
- type: docs
- size: M
- branch: `agent-task/it-045-deepen-text-to-sql-assistant`
- commit message: `docs: deepen 5 thin docs in text-to-sql-assistant`
- PR title: `docs: deepen 5 thin docs in text-to-sql-assistant`
- step: 45 of 116 in RUNBOOK.md
- depends_on: step 44 of RUNBOOK.md: IT-044 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/DESIGN.md`
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/INTERVIEW-QA.md`
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PITFALLS.md`
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PROBLEM.md`
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/RUBRIC.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant`
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/DESIGN.md`: 338 words now, floor 400, so add at least 62 words (aim for 122 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/INTERVIEW-QA.md`: 100 words now, floor 400, so add at least 300 words (aim for 360 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PITFALLS.md`: 68 words now, floor 400, so add at least 332 words (aim for 392 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PROBLEM.md`: 237 words now, floor 400, so add at least 163 words (aim for 223 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/RUBRIC.md`: 53 words now, floor 400, so add at least 347 words (aim for 407 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/README.md`, `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python`.

Checker source: `scripts/check_doc_depth.py`.

## Steps
1. Read the unit first. Write only what is true for this unit's design and code.
2. Add content under the doc's existing headings and add headings where a topic is missing. Do not pad: no repeated sentences, no lists of generic advice, no restating the heading.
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

T1. `python3 -B scripts/check_doc_depth.py | grep -E '06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/DESIGN\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/INTERVIEW\-QA\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/PITFALLS\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/RUBRIC\.md'` -> no output.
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
pat = re.compile(r'06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/DESIGN\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/INTERVIEW\-QA\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/PITFALLS\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/text\-to\-sql\-assistant/RUBRIC\.md')
for para, docs in seen.items():
    if len(docs) > 2 and any(pat.search(x) for x in docs): print(sorted(docs)[:6], para[:80])
PY
```

Common checks (run these as well as the task checks above):

C1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
C2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
C3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
C4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
C5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
C6. `git diff --stat main...HEAD` -> only the allowed files.

## Done when
Every listed doc is at or above its floor and passes the checks, with original content only.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
