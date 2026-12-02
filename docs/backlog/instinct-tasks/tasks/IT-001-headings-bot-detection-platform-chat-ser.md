# IT-001: Add the missing standard headings to bot-detection-platform, chat-service, content-moderation-platform, distributed-lock

- id: IT-001
- type: docs
- size: M
- branch: `agent-task/it-001-headings-bot-detection-platform-chat-ser`
- commit message: `docs: add the missing standard headings to bot-detection-platform, chat-service, content-moderation-platform, distributed-lock`
- PR title: `docs: add the missing standard headings to bot-detection-platform, chat-service, content-moderation-platform, distributed-lock`
- step: 1 of 116 in RUNBOOK.md
- depends_on: PRs 366, 367 and 368 merged (RUNBOOK.md step 0)
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `04-hld-projects/bot-detection-platform/DESIGN.md`
- `04-hld-projects/chat-service/DESIGN.md`
- `04-hld-projects/content-moderation-platform/DESIGN.md`
- `04-hld-projects/distributed-lock/DESIGN.md`

## Goal
The doc-headings checker expects every doc of a type to carry the level-2 headings most of its peers share. The files below miss one to three of them. Add each heading with real content, so the checker finds it and a reader finds the answer under it.

## Input (everything you need is in this repository)
Files and missing headings (this list is the live output of `python3 -B scripts/check_doc_headings.py` for these files):

### `04-hld-projects/bot-detection-platform/DESIGN.md`
Missing level-2 headings (a `## ` line whose text, ignoring numbers, emoji, punctuation and bracketed text, equals the name):
- **Back-of-Envelope Estimation** - should hold: only the estimates that change a design decision: traffic, storage per day and per year, bandwidth, with the arithmetic shown. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.
- **High-Level Architecture** - should hold: the main components, how a request flows through them, where data is stored, and which parts scale independently. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.

### `04-hld-projects/chat-service/DESIGN.md`
Missing level-2 headings (a `## ` line whose text, ignoring numbers, emoji, punctuation and bracketed text, equals the name):
- **High-Level Architecture** - should hold: the main components, how a request flows through them, where data is stored, and which parts scale independently. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.
- **Requirements and Constraints** - should hold: who the users are, the functional requirements, the non-functional targets (latency, availability, durability, consistency) and what is out of scope. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.

### `04-hld-projects/content-moderation-platform/DESIGN.md`
Missing level-2 headings (a `## ` line whose text, ignoring numbers, emoji, punctuation and bracketed text, equals the name):
- **Back-of-Envelope Estimation** - should hold: only the estimates that change a design decision: traffic, storage per day and per year, bandwidth, with the arithmetic shown. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.
- **High-Level Architecture** - should hold: the main components, how a request flows through them, where data is stored, and which parts scale independently. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.

### `04-hld-projects/distributed-lock/DESIGN.md`
Missing level-2 headings (a `## ` line whose text, ignoring numbers, emoji, punctuation and bracketed text, equals the name):
- **Deep Dives** - should hold: the two or three hardest parts of this design, the options considered, the choice made and the trade-off accepted. Reference docs that already have it: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/api-gateway/DESIGN.md`.

Template for section order and tone: `04-hld-projects/DESIGN-TEMPLATE.md`. Checker source: `scripts/check_doc_headings.py` (function `normalize`).

## Steps
1. For each file read the whole doc. If an existing section already covers the missing heading under another name (for example 'Capacity Planning' for back-of-envelope estimation), rename that heading to the standard name and keep its text.
2. If no section covers it, write one: 120 to 250 words of original, accurate content drawn from this unit's own README, code and other docs. Put it in the same position the reference docs use.
3. Keep numbered headings in order. If the doc numbers its sections (`## 3. ...`), renumber so there are no gaps or repeats.
4. Do not shorten any existing section.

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

T1. `python3 -B scripts/check_doc_headings.py | grep -E '04\-hld\-projects/bot\-detection\-platform/DESIGN\.md|04\-hld\-projects/chat\-service/DESIGN\.md|04\-hld\-projects/content\-moderation\-platform/DESIGN\.md|04\-hld\-projects/distributed\-lock/DESIGN\.md'` -> no output.

Common checks (run these as well as the task checks above):

C1. `python3 -B scripts/check_markdown_links.py` -> ends without an error.
C2. `git diff --name-only main...HEAD -- '*.md' | xargs -r python3 -B scripts/check_readability_style.py` -> no output, or `readability-style: ok`.
C3. `python3 -B scripts/check_content_inventory.py` -> `content-inventory: ok`.
C4. `python3 -B scripts/check_genai_currentness.py` -> `genai-currentness: ok`. In `06-genai-systems/` Markdown never write these terms unless the line ends with `As of YYYY-MM-DD`: context window, context-window, OpenAI, Anthropic, Claude, Gemini, GPT-3.5, GPT-4 (any variant), Pinecone, Weaviate, moderation API, safety API, toxicity API, price, pricing, cost per, credit(s). Say "token budget" or "the model's input limit" instead. The ledger file `resources/GENAI-CURRENTNESS-LEDGER.md` is not in any allowed list: never edit it.
C5. `python3 -B scripts/check_repo_smoke.py` -> exit code 0 and no line starts with `FAIL` or `BLOCKED` (other lines such as `summary:` are fine).
C6. `git diff --stat main...HEAD` -> only the allowed files.
C8. Regression guard: run `python3 -B scripts/check_code_fences.py | tail -1`, `check_quiz_flashcard_format.py | tail -1` and `check_coding_problem_report.py | tail -1` -> each reads `0 findings`. Run `check_unit_structure.py`, `check_diagram_presence.py`, `check_doc_headings.py`, `check_version_tracks.py` and `check_doc_duplication.py` (`| tail -1`) and compare with the same commands on local `main` before you started: no count may rise. Tag every new code fence with a language. If a count rose, the cause is your change: fix it.
C9. `python3 -B scripts/check_hld_project_readiness.py` -> exit 0 (CI runs it; matters when you edit under `04-hld-projects/` or `06-genai-systems/02-llm-hld-projects/`).

## Done when
Every listed file passes the headings checker and keeps at least its previous word count.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
