# IT-043: Deepen 7 thin docs in agentic-workflow-orchestrator, ai-coding-copilot, document-qa-rag, fine-tuning-pipeline, llm-inference-serving-engine

- id: IT-043
- type: docs
- size: M
- branch: `agent-task/it-043-deepen-agentic-workflow-orchestrator-ai-`
- commit message: `docs: deepen 7 thin docs in agentic-workflow-orchestrator, ai-coding-copilot, document-qa-rag, fine-tuning-pipeline, llm-inference-serving-engine`
- PR title: `docs: deepen 7 thin docs in agentic-workflow-orchestrator, ai-coding-copilot, document-qa-rag, fine-tuning-pipeline, llm-inference-serving-engine`
- step: 43 of 116 in RUNBOOK.md
- depends_on: step 42 of RUNBOOK.md: IT-042 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/RUBRIC.md`
- `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/RUBRIC.md`
- `06-genai-systems/02-llm-hld-projects/document-qa-rag/RUBRIC.md`
- `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/DESIGN.md`
- `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/PROBLEM.md`
- `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/PROBLEM.md`
- `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/RUBRIC.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator`
- `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/RUBRIC.md`: 305 words now, floor 400, so add at least 95 words (aim for 155 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/python`.

### `06-genai-systems/02-llm-hld-projects/ai-coding-copilot`
- `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/RUBRIC.md`: 336 words now, floor 400, so add at least 64 words (aim for 124 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/python`.

### `06-genai-systems/02-llm-hld-projects/document-qa-rag`
- `06-genai-systems/02-llm-hld-projects/document-qa-rag/RUBRIC.md`: 350 words now, floor 400, so add at least 50 words (aim for 110 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/document-qa-rag/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/document-qa-rag/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/document-qa-rag/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/document-qa-rag/python`.

### `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline`
- `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/DESIGN.md`: 173 words now, floor 400, so add at least 227 words (aim for 287 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/PROBLEM.md`: 331 words now, floor 400, so add at least 69 words (aim for 129 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/README.md`, `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python`.

### `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine`
- `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/PROBLEM.md`: 355 words now, floor 400, so add at least 45 words (aim for 105 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios. Style reference (same doc type, not thin): the unit's other docs.
- `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/RUBRIC.md`: 388 words now, floor 400, so add at least 12 words (aim for 72 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion. Style reference (same doc type, not thin): the unit's other docs.
- Read first (these exist): `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/PROBLEM.md`, `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/APPROACH.md`, `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/DESIGN.md`, `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/STRONG-ANSWER.md`, `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/python`.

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

T1. `python3 -B scripts/check_doc_depth.py | grep -E '06\-genai\-systems/02\-llm\-hld\-projects/agentic\-workflow\-orchestrator/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/ai\-coding\-copilot/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/document\-qa\-rag/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/fine\-tuning\-pipeline/DESIGN\.md|06\-genai\-systems/02\-llm\-hld\-projects/fine\-tuning\-pipeline/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/llm\-inference\-serving\-engine/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/llm\-inference\-serving\-engine/RUBRIC\.md'` -> no output.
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
pat = re.compile(r'06\-genai\-systems/02\-llm\-hld\-projects/agentic\-workflow\-orchestrator/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/ai\-coding\-copilot/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/document\-qa\-rag/RUBRIC\.md|06\-genai\-systems/02\-llm\-hld\-projects/fine\-tuning\-pipeline/DESIGN\.md|06\-genai\-systems/02\-llm\-hld\-projects/fine\-tuning\-pipeline/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/llm\-inference\-serving\-engine/PROBLEM\.md|06\-genai\-systems/02\-llm\-hld\-projects/llm\-inference\-serving\-engine/RUBRIC\.md')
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
