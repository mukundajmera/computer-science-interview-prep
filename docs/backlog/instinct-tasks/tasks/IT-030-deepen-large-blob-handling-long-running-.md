# IT-030: Deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper

- id: IT-030
- type: docs
- size: M
- branch: `agent-task/it-030-deepen-large-blob-handling-long-running-`
- commit message: `docs: deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper`
- PR title: `docs: deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper`
- step: 30 of 116 in RUNBOOK.md
- depends_on: step 29 of RUNBOOK.md: IT-029 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `03-hld-concepts/large-blob-handling/INTERVIEW-QA.md`
- `03-hld-concepts/long-running-tasks/INTERVIEW-QA.md`
- `03-hld-concepts/nosql-databases/INTERVIEW-QA.md`
- `03-hld-concepts/relational-databases/INTERVIEW-QA.md`
- `03-hld-concepts/service-discovery/INTERVIEW-QA.md`
- `03-hld-concepts/sql-vs-nosql/INTERVIEW-QA.md`
- `03-hld-concepts/workflow-orchestration/INTERVIEW-QA.md`
- `03-hld-concepts/zookeeper/INTERVIEW-QA.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `03-hld-concepts/large-blob-handling`
- `03-hld-concepts/large-blob-handling/INTERVIEW-QA.md`: 276 words now, floor 400, so add at least 124 words (aim for 184 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/large-blob-handling/THEORY.md`, `03-hld-concepts/large-blob-handling/java`, `03-hld-concepts/large-blob-handling/python`.

### `03-hld-concepts/long-running-tasks`
- `03-hld-concepts/long-running-tasks/INTERVIEW-QA.md`: 258 words now, floor 400, so add at least 142 words (aim for 202 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/long-running-tasks/THEORY.md`, `03-hld-concepts/long-running-tasks/java`, `03-hld-concepts/long-running-tasks/python`.

### `03-hld-concepts/nosql-databases`
- `03-hld-concepts/nosql-databases/INTERVIEW-QA.md`: 158 words now, floor 400, so add at least 242 words (aim for 302 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/nosql-databases/README.md`, `03-hld-concepts/nosql-databases/THEORY.md`, `03-hld-concepts/nosql-databases/java`, `03-hld-concepts/nosql-databases/python`.

### `03-hld-concepts/relational-databases`
- `03-hld-concepts/relational-databases/INTERVIEW-QA.md`: 338 words now, floor 400, so add at least 62 words (aim for 122 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/relational-databases/README.md`, `03-hld-concepts/relational-databases/THEORY.md`, `03-hld-concepts/relational-databases/java`, `03-hld-concepts/relational-databases/python`.

### `03-hld-concepts/service-discovery`
- `03-hld-concepts/service-discovery/INTERVIEW-QA.md`: 385 words now, floor 400, so add at least 15 words (aim for 75 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/service-discovery/THEORY.md`, `03-hld-concepts/service-discovery/java`, `03-hld-concepts/service-discovery/python`.

### `03-hld-concepts/sql-vs-nosql`
- `03-hld-concepts/sql-vs-nosql/INTERVIEW-QA.md`: 179 words now, floor 400, so add at least 221 words (aim for 281 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/sql-vs-nosql/THEORY.md`, `03-hld-concepts/sql-vs-nosql/java`, `03-hld-concepts/sql-vs-nosql/python`.

### `03-hld-concepts/workflow-orchestration`
- `03-hld-concepts/workflow-orchestration/INTERVIEW-QA.md`: 296 words now, floor 400, so add at least 104 words (aim for 164 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/workflow-orchestration/THEORY.md`, `03-hld-concepts/workflow-orchestration/java`, `03-hld-concepts/workflow-orchestration/python`.

### `03-hld-concepts/zookeeper`
- `03-hld-concepts/zookeeper/INTERVIEW-QA.md`: 318 words now, floor 400, so add at least 82 words (aim for 142 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `03-hld-concepts/zookeeper/THEORY.md`, `03-hld-concepts/zookeeper/java`, `03-hld-concepts/zookeeper/python`.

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

T1. `python3 -B scripts/check_doc_depth.py | grep -E '03\-hld\-concepts/large\-blob\-handling/INTERVIEW\-QA\.md|03\-hld\-concepts/long\-running\-tasks/INTERVIEW\-QA\.md|03\-hld\-concepts/nosql\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/relational\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/service\-discovery/INTERVIEW\-QA\.md|03\-hld\-concepts/sql\-vs\-nosql/INTERVIEW\-QA\.md|03\-hld\-concepts/workflow\-orchestration/INTERVIEW\-QA\.md|03\-hld\-concepts/zookeeper/INTERVIEW\-QA\.md'` -> no output.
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
pat = re.compile(r'03\-hld\-concepts/large\-blob\-handling/INTERVIEW\-QA\.md|03\-hld\-concepts/long\-running\-tasks/INTERVIEW\-QA\.md|03\-hld\-concepts/nosql\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/relational\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/service\-discovery/INTERVIEW\-QA\.md|03\-hld\-concepts/sql\-vs\-nosql/INTERVIEW\-QA\.md|03\-hld\-concepts/workflow\-orchestration/INTERVIEW\-QA\.md|03\-hld\-concepts/zookeeper/INTERVIEW\-QA\.md')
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
