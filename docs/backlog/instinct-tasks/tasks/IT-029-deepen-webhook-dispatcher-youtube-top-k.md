# IT-029: Deepen 8 thin docs in webhook-dispatcher, youtube-top-k, cassandra, contention-control, flink

- id: IT-029
- type: docs
- size: M
- branch: `agent-task/it-029-deepen-webhook-dispatcher-youtube-top-k`
- commit message: `docs: deepen 8 thin docs in webhook-dispatcher, youtube-top-k, cassandra, contention-control, flink`
- PR title: `docs: deepen 8 thin docs in webhook-dispatcher, youtube-top-k, cassandra, contention-control, flink`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `02-lld-projects/webhook-dispatcher/DESIGN.md`
- `02-lld-projects/youtube-top-k/FOLLOW-UPS.md`
- `02-lld-projects/youtube-top-k/PITFALLS.md`
- `02-lld-projects/youtube-top-k/PROBLEM.md`
- `02-lld-projects/youtube-top-k/RUBRIC.md`
- `03-hld-concepts/cassandra/INTERVIEW-QA.md`
- `03-hld-concepts/contention-control/INTERVIEW-QA.md`
- `03-hld-concepts/flink/INTERVIEW-QA.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `02-lld-projects/webhook-dispatcher`
- `02-lld-projects/webhook-dispatcher/DESIGN.md`: 287 words now, floor 400, so add at least 113 words (aim for 173 more). Cover: components and responsibilities, data flow, data model, scaling and failure handling, trade-offs, small worked numbers.
- Read first: `02-lld-projects/webhook-dispatcher/README.md`, and the other docs and the code in this folder.

### `02-lld-projects/youtube-top-k`
- `02-lld-projects/youtube-top-k/FOLLOW-UPS.md`: 133 words now, floor 400, so add at least 267 words (aim for 327 more). Cover: follow-up questions an interviewer asks next, each with a short strong-answer outline and the trade-off to name.
- `02-lld-projects/youtube-top-k/PITFALLS.md`: 141 words now, floor 400, so add at least 259 words (aim for 319 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `02-lld-projects/youtube-top-k/PROBLEM.md`: 106 words now, floor 400, so add at least 294 words (aim for 354 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- `02-lld-projects/youtube-top-k/RUBRIC.md`: 180 words now, floor 400, so add at least 220 words (aim for 280 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion.
- Read first: `02-lld-projects/youtube-top-k/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/cassandra`
- `03-hld-concepts/cassandra/INTERVIEW-QA.md`: 264 words now, floor 400, so add at least 136 words (aim for 196 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/cassandra/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/contention-control`
- `03-hld-concepts/contention-control/INTERVIEW-QA.md`: 300 words now, floor 400, so add at least 100 words (aim for 160 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/contention-control/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/flink`
- `03-hld-concepts/flink/INTERVIEW-QA.md`: 306 words now, floor 400, so add at least 94 words (aim for 154 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/flink/README.md`, and the other docs and the code in this folder.

Checker source: `scripts/check_doc_depth.py`. Style reference: any doc of the same type in a unit that is not listed as thin, for example the same file name in `02-lld-projects/ad-click-aggregator` or a sibling unit you find with `ls`.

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
1. `python3 -B scripts/check_doc_depth.py | grep -E '02\-lld\-projects/webhook\-dispatcher/DESIGN\.md|02\-lld\-projects/youtube\-top\-k/FOLLOW\-UPS\.md|02\-lld\-projects/youtube\-top\-k/PITFALLS\.md|02\-lld\-projects/youtube\-top\-k/PROBLEM\.md|02\-lld\-projects/youtube\-top\-k/RUBRIC\.md|03\-hld\-concepts/cassandra/INTERVIEW\-QA\.md|03\-hld\-concepts/contention\-control/INTERVIEW\-QA\.md|03\-hld\-concepts/flink/INTERVIEW\-QA\.md'` -> no output.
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
