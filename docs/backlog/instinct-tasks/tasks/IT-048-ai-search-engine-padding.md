# IT-048: Remove 160 repeated filler paragraphs from the ai-search-engine pack

- id: IT-048
- type: docs
- size: L
- branch: `agent-task/it-048-ai-search-engine-padding`
- commit message: `docs: remove 160 repeated filler paragraphs from the ai-search-engine pack`
- PR title: `docs: remove 160 repeated filler paragraphs from the ai-search-engine pack`
- step: 48 of 116 in RUNBOOK.md
- depends_on: step 47 of RUNBOOK.md: IT-047 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `06-genai-systems/02-llm-hld-projects/ai-search-engine/APPROACH.md`
- `06-genai-systems/02-llm-hld-projects/ai-search-engine/DESIGN.md`
- `06-genai-systems/02-llm-hld-projects/ai-search-engine/PROBLEM.md`

## Goal
The three docs of `ai-search-engine` share 160 identical paragraphs of 40 or more words (machine-made padding such as 'When architecting the web retrieval module, engineers must consider multiple factors...'). Make each paragraph appear in at most two of these docs (the T1 check must print nothing). In practice remove the filler and keep only real, specific content.

## Input (everything you need is in this repository)
Live list: run this from the repo root, then read `/tmp/ase_dups.txt` (the full text of each repeated paragraph, with the docs it is in):

```bash
python3 -B - <<'PY' > /tmp/ase_dups.txt
import sys
sys.dont_write_bytecode = True
sys.path.insert(0, 'scripts')
from pathlib import Path
import check_doc_duplication as d
root = Path('.').resolve(); seen = {}
for p in d.markdown_files(root):
    rel = p.relative_to(root).as_posix()
    if 'ai-search-engine' not in rel: continue
    for para in d.paragraphs(p.read_text(encoding='utf-8')):
        if len(para.split()) >= 40: seen.setdefault(para, set()).add(rel)
for para, docs in seen.items():
    if len(docs) > 2: print(sorted(docs)); print(para); print()
PY
```

Files to edit: `06-genai-systems/02-llm-hld-projects/ai-search-engine/APPROACH.md`, `DESIGN.md` and `PROBLEM.md`. Read also `README.md`, `RUBRIC.md`, `PITFALLS.md`, `INTERVIEW-QA.md` and `python/v1-basic` in the same folder: they hold the true facts about this unit. Style reference: `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/DESIGN.md`.

## Steps
1. Generate the list and look at how the paragraphs repeat across the three docs, often in blocks.
2. Delete every repeated filler paragraph. No paragraph may remain in more than two docs: delete the repeats, or keep one only if it carries real content, and then in a single doc.
3. Where a section becomes empty or thin, write original content for it from the unit's code and README: what the web retrieval, indexing, ranking and answer-generation components do, how they fail and how to scale them. No invented benchmark numbers and no fake sources.
4. Each of the three docs must end at 400 words or more (fenced code excluded) of original text and keep its existing headings.
5. After your edit no 40-word paragraph appears in more than two of the three docs.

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

T1. `python3 -B scripts/check_doc_duplication.py | grep -F ai-search-engine` -> no output.
T2. `python3 -B scripts/check_doc_depth.py | grep -F ai-search-engine` -> no output.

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
No repeated paragraph is left in the ai-search-engine pack and the three docs are real, accurate and above the word floor.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
