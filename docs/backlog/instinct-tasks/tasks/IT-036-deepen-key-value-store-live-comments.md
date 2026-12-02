# IT-036: Deepen 8 thin docs in key-value-store, live-comments, live-video-streaming-pipeline, metrics-monitoring, multi-region-active-active, nearby-friends

- id: IT-036
- type: docs
- size: M
- branch: `agent-task/it-036-deepen-key-value-store-live-comments`
- commit message: `docs: deepen 8 thin docs in key-value-store, live-comments, live-video-streaming-pipeline, metrics-monitoring, multi-region-active-active, nearby-friends`
- PR title: `docs: deepen 8 thin docs in key-value-store, live-comments, live-video-streaming-pipeline, metrics-monitoring, multi-region-active-active, nearby-friends`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

## Allowed files
- `04-hld-projects/key-value-store/PROBLEM.md`
- `04-hld-projects/live-comments/PROBLEM.md`
- `04-hld-projects/live-video-streaming-pipeline/PITFALLS.md`
- `04-hld-projects/live-video-streaming-pipeline/RUBRIC.md`
- `04-hld-projects/metrics-monitoring/PROBLEM.md`
- `04-hld-projects/multi-region-active-active/PROBLEM.md`
- `04-hld-projects/nearby-friends/PITFALLS.md`
- `04-hld-projects/nearby-friends/PROBLEM.md`

## Goal
These docs are under the word floor the repository sets for their type (400 words, fenced code not counted). They read as stubs. Deepen each one with real, specific content, never filler, so a learner gets a usable answer from it.

## Input (everything you need is in this repository)
Docs below the floor (live output of `python3 -B scripts/check_doc_depth.py` for these files):

### `04-hld-projects/key-value-store`
- `04-hld-projects/key-value-store/PROBLEM.md`: 192 words now, floor 400, so add at least 208 words (aim for 268 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/key-value-store/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/live-comments`
- `04-hld-projects/live-comments/PROBLEM.md`: 230 words now, floor 400, so add at least 170 words (aim for 230 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/live-comments/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/live-video-streaming-pipeline`
- `04-hld-projects/live-video-streaming-pipeline/PITFALLS.md`: 376 words now, floor 400, so add at least 24 words (aim for 84 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `04-hld-projects/live-video-streaming-pipeline/RUBRIC.md`: 327 words now, floor 400, so add at least 73 words (aim for 133 more). Cover: scoring criteria with what a weak, solid and strong answer looks like for each criterion.
- Read first: `04-hld-projects/live-video-streaming-pipeline/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/metrics-monitoring`
- `04-hld-projects/metrics-monitoring/PROBLEM.md`: 362 words now, floor 400, so add at least 38 words (aim for 98 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/metrics-monitoring/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/multi-region-active-active`
- `04-hld-projects/multi-region-active-active/PROBLEM.md`: 313 words now, floor 400, so add at least 87 words (aim for 147 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/multi-region-active-active/README.md`, and the other docs and the code in this folder.

### `04-hld-projects/nearby-friends`
- `04-hld-projects/nearby-friends/PITFALLS.md`: 342 words now, floor 400, so add at least 58 words (aim for 118 more). Cover: 6 to 10 concrete mistakes: what goes wrong, why a candidate makes the mistake, how to notice it, the fix.
- `04-hld-projects/nearby-friends/PROBLEM.md`: 315 words now, floor 400, so add at least 85 words (aim for 145 more). Cover: scope, users, numbered functional requirements, non-functional targets, constraints, what is out of scope, two or three concrete example scenarios.
- Read first: `04-hld-projects/nearby-friends/README.md`, and the other docs and the code in this folder.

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
1. `python3 -B scripts/check_doc_depth.py | grep -E '04\-hld\-projects/key\-value\-store/PROBLEM\.md|04\-hld\-projects/live\-comments/PROBLEM\.md|04\-hld\-projects/live\-video\-streaming\-pipeline/PITFALLS\.md|04\-hld\-projects/live\-video\-streaming\-pipeline/RUBRIC\.md|04\-hld\-projects/metrics\-monitoring/PROBLEM\.md|04\-hld\-projects/multi\-region\-active\-active/PROBLEM\.md|04\-hld\-projects/nearby\-friends/PITFALLS\.md|04\-hld\-projects/nearby\-friends/PROBLEM\.md'` -> no output.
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
