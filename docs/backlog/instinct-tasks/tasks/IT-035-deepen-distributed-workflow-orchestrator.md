# IT-035: Deepen 8 thin docs in distributed-workflow-orchestrator, ecommerce-backend, google-maps, job-scheduler, kafka-distributed-broker

- id: IT-035
- type: docs
- size: M
- branch: `agent-task/it-035-deepen-distributed-workflow-orchestrator`
- commit message: `docs: deepen 8 thin docs in distributed-workflow-orchestrator, ecommerce-backend, google-maps, job-scheduler, kafka-distributed-broker`
- PR title: `docs: deepen 8 thin docs in distributed-workflow-orchestrator, ecommerce-backend, google-maps, job-scheduler, kafka-distributed-broker`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `04-hld-projects/distributed-workflow-orchestrator/PITFALLS.md`
- `04-hld-projects/distributed-workflow-orchestrator/PROBLEM.md`
- `04-hld-projects/distributed-workflow-orchestrator/RUBRIC.md`
- `04-hld-projects/ecommerce-backend/PROBLEM.md`
- `04-hld-projects/google-maps/PITFALLS.md`
- `04-hld-projects/google-maps/PROBLEM.md`
- `04-hld-projects/job-scheduler/PROBLEM.md`
- `04-hld-projects/kafka-distributed-broker/PROBLEM.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `04-hld-projects/distributed-workflow-orchestrator`
- `04-hld-projects/distributed-workflow-orchestrator/PITFALLS.md`: 375 words now, floor 400, so add at least 25 words (aim for 85 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `04-hld-projects/distributed-workflow-orchestrator/PROBLEM.md`: 384 words now, floor 400, so add at least 16 words (aim for 76 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- `04-hld-projects/distributed-workflow-orchestrator/RUBRIC.md`: 339 words now, floor 400, so add at least 61 words (aim for 121 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion.
- Read first: `04-hld-projects/distributed-workflow-orchestrator/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/ecommerce-backend`
- `04-hld-projects/ecommerce-backend/PROBLEM.md`: 359 words now, floor 400, so add at least 41 words (aim for 101 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/ecommerce-backend/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/google-maps`
- `04-hld-projects/google-maps/PITFALLS.md`: 338 words now, floor 400, so add at least 62 words (aim for 122 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `04-hld-projects/google-maps/PROBLEM.md`: 209 words now, floor 400, so add at least 191 words (aim for 251 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/google-maps/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/job-scheduler`
- `04-hld-projects/job-scheduler/PROBLEM.md`: 325 words now, floor 400, so add at least 75 words (aim for 135 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/job-scheduler/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/kafka-distributed-broker`
- `04-hld-projects/kafka-distributed-broker/PROBLEM.md`: 238 words now, floor 400, so add at least 162 words (aim for 222 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/kafka-distributed-broker/README.md`, and the other docs and the code in this folder.

Checker source: `scripts/check_doc_depth.py`. Style reference: any doc of the same type in a unit that is not listed as thin, for example the same file name in `04-hld-projects/ad-click-aggregator` or a sibling unit you find with `ls`.

## Steps
1. Read the unit first. Write only what is true for this unit's design and code.
2. Add content under the doc's existing headings and add headings where a topic is missing. Do not pad: no repeated sentences, no lists of generic advice, no restating the heading.
3. Include at least one concrete example or small worked number per doc where the doc type allows it.
4. Count words the way the checker does (it ignores fenced code): re-run the checker after each doc.
5. Do not copy a paragraph from another doc. `check_doc_duplication` flags a paragraph of 40 words or more that appears in more than two docs.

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
1. `python3 -B scripts/check_doc_depth.py | grep -E '04\-hld\-projects/distributed\-workflow\-orchestrator/PITFALLS\.md|04\-hld\-projects/distributed\-workflow\-orchestrator/PROBLEM\.md|04\-hld\-projects/distributed\-workflow\-orchestrator/RUBRIC\.md|04\-hld\-projects/ecommerce\-backend/PROBLEM\.md|04\-hld\-projects/google\-maps/PITFALLS\.md|04\-hld\-projects/google\-maps/PROBLEM\.md|04\-hld\-projects/job\-scheduler/PROBLEM\.md|04\-hld\-projects/kafka\-distributed\-broker/PROBLEM\.md'` -> no output.
2. `python3 -B scripts/check_doc_duplication.py | tail -1` -> the repeated-paragraph count is not higher than before your change.
1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> `readability-style: ok`.
3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok` (avoid the words price, pricing, cost per and credits in GenAI docs).
5. `python3 -B scripts/check_repo_smoke.py` -> every line is PASS.
6. `git diff --stat main...HEAD` -> only the allowed files.

## Done when
Every listed doc is at or above its floor and passes the checks, with original content only.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 changed lines, stop and report which part to split.
