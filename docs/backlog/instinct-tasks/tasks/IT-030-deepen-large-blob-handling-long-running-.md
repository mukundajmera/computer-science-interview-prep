# IT-030: Deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper

- id: IT-030
- type: docs
- size: M
- branch: `agent-task/it-030-deepen-large-blob-handling-long-running-`
- commit message: `docs: deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper`
- PR title: `docs: deepen 8 thin docs in large-blob-handling, long-running-tasks, nosql-databases, relational-databases, service-discovery, sql-vs-nosql, workflow-orchestration, zookeeper`
- depends_on: none
- merge rule: open the PR and stop. A human merges.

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
- `03-hld-concepts/large-blob-handling/INTERVIEW-QA.md`: 276 words now, floor 400, so add at least 124 words (aim for 184 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/large-blob-handling/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/long-running-tasks`
- `03-hld-concepts/long-running-tasks/INTERVIEW-QA.md`: 258 words now, floor 400, so add at least 142 words (aim for 202 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/long-running-tasks/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/nosql-databases`
- `03-hld-concepts/nosql-databases/INTERVIEW-QA.md`: 158 words now, floor 400, so add at least 242 words (aim for 302 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/nosql-databases/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/relational-databases`
- `03-hld-concepts/relational-databases/INTERVIEW-QA.md`: 338 words now, floor 400, so add at least 62 words (aim for 122 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/relational-databases/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/service-discovery`
- `03-hld-concepts/service-discovery/INTERVIEW-QA.md`: 385 words now, floor 400, so add at least 15 words (aim for 75 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/service-discovery/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/sql-vs-nosql`
- `03-hld-concepts/sql-vs-nosql/INTERVIEW-QA.md`: 179 words now, floor 400, so add at least 221 words (aim for 281 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/sql-vs-nosql/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/workflow-orchestration`
- `03-hld-concepts/workflow-orchestration/INTERVIEW-QA.md`: 296 words now, floor 400, so add at least 104 words (aim for 164 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/workflow-orchestration/README.md`, and the other docs and the code in this folder.

### `03-hld-concepts/zookeeper`
- `03-hld-concepts/zookeeper/INTERVIEW-QA.md`: 318 words now, floor 400, so add at least 82 words (aim for 142 more). Cover: question and answer pairs, each answer 4 to 8 sentences, covering definitions, trade-offs and failure cases.
- Read first: `03-hld-concepts/zookeeper/README.md`, and the other docs and the code in this folder.

Checker source: `scripts/check_doc_depth.py`. Style reference: any doc of the same type in a unit that is not listed as thin, for example the same file name in `03-hld-concepts/ad-click-aggregator` or a sibling unit you find with `ls`.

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
1. `python3 -B scripts/check_doc_depth.py | grep -E '03\-hld\-concepts/large\-blob\-handling/INTERVIEW\-QA\.md|03\-hld\-concepts/long\-running\-tasks/INTERVIEW\-QA\.md|03\-hld\-concepts/nosql\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/relational\-databases/INTERVIEW\-QA\.md|03\-hld\-concepts/service\-discovery/INTERVIEW\-QA\.md|03\-hld\-concepts/sql\-vs\-nosql/INTERVIEW\-QA\.md|03\-hld\-concepts/workflow\-orchestration/INTERVIEW\-QA\.md|03\-hld\-concepts/zookeeper/INTERVIEW\-QA\.md'` -> no output.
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
