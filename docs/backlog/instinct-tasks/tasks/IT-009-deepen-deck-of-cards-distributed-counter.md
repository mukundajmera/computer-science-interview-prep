# IT-009: Deepen 6 thin docs in deck-of-cards, distributed-counter, dynamic-config-feature-flag

- id: IT-009
- type: docs
- size: M
- branch: `agent-task/it-009-deepen-deck-of-cards-distributed-counter`
- commit message: `docs: deepen 6 thin docs in deck-of-cards, distributed-counter, dynamic-config-feature-flag`
- PR title: `docs: deepen 6 thin docs in deck-of-cards, distributed-counter, dynamic-config-feature-flag`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `02-lld-projects/deck-of-cards/DESIGN.md`
- `02-lld-projects/deck-of-cards/PITFALLS.md`
- `02-lld-projects/deck-of-cards/RUBRIC.md`
- `02-lld-projects/distributed-counter/DESIGN.md`
- `02-lld-projects/dynamic-config-feature-flag/PROBLEM.md`
- `02-lld-projects/dynamic-config-feature-flag/RUBRIC.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `02-lld-projects/deck-of-cards`
- `02-lld-projects/deck-of-cards/DESIGN.md`: 132 words now, floor 400, so add at least 268 words (aim for 328 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers.
- `02-lld-projects/deck-of-cards/PITFALLS.md`: 276 words now, floor 400, so add at least 124 words (aim for 184 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `02-lld-projects/deck-of-cards/RUBRIC.md`: 235 words now, floor 400, so add at least 165 words (aim for 225 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion.
- Read first (these exist): `02-lld-projects/deck-of-cards/PROBLEM.md`, `02-lld-projects/deck-of-cards/APPROACH.md`, `02-lld-projects/deck-of-cards/DESIGN.md`, `02-lld-projects/deck-of-cards/CODE-WALKTHROUGH.md`, `02-lld-projects/deck-of-cards/STRONG-ANSWER.md`, `02-lld-projects/deck-of-cards/java`, `02-lld-projects/deck-of-cards/python`.

### `02-lld-projects/distributed-counter`
- `02-lld-projects/distributed-counter/DESIGN.md`: 86 words now, floor 400, so add at least 314 words (aim for 374 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers.
- Read first (these exist): `02-lld-projects/distributed-counter/PROBLEM.md`, `02-lld-projects/distributed-counter/APPROACH.md`, `02-lld-projects/distributed-counter/DESIGN.md`, `02-lld-projects/distributed-counter/CODE-WALKTHROUGH.md`, `02-lld-projects/distributed-counter/STRONG-ANSWER.md`, `02-lld-projects/distributed-counter/java`, `02-lld-projects/distributed-counter/python`.

### `02-lld-projects/dynamic-config-feature-flag`
- `02-lld-projects/dynamic-config-feature-flag/PROBLEM.md`: 353 words now, floor 400, so add at least 47 words (aim for 107 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- `02-lld-projects/dynamic-config-feature-flag/RUBRIC.md`: 363 words now, floor 400, so add at least 37 words (aim for 97 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion.
- Read first (these exist): `02-lld-projects/dynamic-config-feature-flag/PROBLEM.md`, `02-lld-projects/dynamic-config-feature-flag/APPROACH.md`, `02-lld-projects/dynamic-config-feature-flag/DESIGN.md`, `02-lld-projects/dynamic-config-feature-flag/CODE-WALKTHROUGH.md`, `02-lld-projects/dynamic-config-feature-flag/STRONG-ANSWER.md`, `02-lld-projects/dynamic-config-feature-flag/java`, `02-lld-projects/dynamic-config-feature-flag/python`.

Checker source: `scripts/check_doc_depth.py`. Style reference: any doc of the same type in a unit that is not listed as thin, for example the same file name in `02-lld-projects/ad-click-aggregator` or a sibling unit you find with `ls`.

## Steps
1. Read the unit first. Write only what is true for this unit's design and code.
2. Add content under the doc's existing headings and add headings where a topic is missing. Do not pad: no repeated sentences, no lists of generic advice, no restating the heading.
3. Include at least one concrete example or small worked number per doc where the doc type allows it.
4. Count words the way the checker does (it ignores fenced code): re-run the checker after each doc.
5. Do not copy a paragraph from another doc. `check_doc_duplication` flags a paragraph of 40 words or more that appears in more than two docs.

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

T1. `python3 -B scripts/check_doc_depth.py | grep -E '02\-lld\-projects/deck\-of\-cards/DESIGN\.md|02\-lld\-projects/deck\-of\-cards/PITFALLS\.md|02\-lld\-projects/deck\-of\-cards/RUBRIC\.md|02\-lld\-projects/distributed\-counter/DESIGN\.md|02\-lld\-projects/dynamic\-config\-feature\-flag/PROBLEM\.md|02\-lld\-projects/dynamic\-config\-feature\-flag/RUBRIC\.md'` -> no output.
T2. `python3 -B scripts/check_doc_duplication.py | grep -E '02\-lld\-projects/deck\-of\-cards/DESIGN\.md|02\-lld\-projects/deck\-of\-cards/PITFALLS\.md|02\-lld\-projects/deck\-of\-cards/RUBRIC\.md|02\-lld\-projects/distributed\-counter/DESIGN\.md|02\-lld\-projects/dynamic\-config\-feature\-flag/PROBLEM\.md|02\-lld\-projects/dynamic\-config\-feature\-flag/RUBRIC\.md'` -> no output (do not create a new repeated paragraph in these files).

Common checks (run these as well as the task checks above):

C1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
C2. `git diff --name-only origin/main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
C3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
C4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
C5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
C6. `git diff --stat origin/main...HEAD` -> only the allowed files.

## Done when
Every listed doc is at or above its floor and passes the checks, with original content only.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 changed lines, stop and report which part to split.
