# IT-047: Replace 6 repeated paragraphs in 01-llm-lld-projects, ecommerce-backend, file-storage, lld-amazon-locker.md...

- id: IT-047
- type: docs
- size: M
- branch: `agent-task/it-047-dedupe-01-llm-lld-projects-ecommerce-bac`
- commit message: `docs: replace 6 repeated paragraphs in 01-llm-lld-projects, ecommerce-backend, file-storage, lld-amazon-locker.md...`
- PR title: `docs: replace 6 repeated paragraphs in 01-llm-lld-projects, ecommerce-backend, file-storage, lld-amazon-locker.md...`
- step: 47 of 116 in RUNBOOK.md
- depends_on: step 46 of RUNBOOK.md: IT-046 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `04-hld-projects/ecommerce-backend/FOLLOW-UPS.md`
- `04-hld-projects/file-storage/FOLLOW-UPS.md`
- `04-hld-projects/notification-service/FOLLOW-UPS.md`
- `04-hld-projects/url-shortener/FOLLOW-UPS.md`
- `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/APPROACH.md`
- `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/DESIGN.md`
- `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/PROBLEM.md`
- `solutions/lld-amazon-locker.md`
- `solutions/lld-connect-four.md`
- `solutions/lld-logging-framework.md`
- `solutions/lld-meeting-room-scheduler.md`
- `solutions/lld-multi-policy-cache.md`
- `solutions/lld-online-auction.md`
- `solutions/lld-social-post-search.md`
- `solutions/lld-stack-overflow.md`
- `solutions/lld-text-editor.md`
- `solutions/lld-unix-vfs.md`

## Goal
The duplication checker flags a paragraph of 40 words or more that appears word for word in more than two docs. Each paragraph below is such a repeat. Make every paragraph appear in at most two docs, by rewriting or removing the extra copies.

## Input (everything you need is in this repository)
Repeated paragraphs and every doc they appear in (live output of `python3 -B scripts/check_doc_duplication.py`, with the full text; the checker lowercases text, the quote shows the original):

#### Paragraph a019563db6 (in 4 docs)
Docs: `04-hld-projects/ecommerce-backend/FOLLOW-UPS.md`, `04-hld-projects/file-storage/FOLLOW-UPS.md`, `04-hld-projects/notification-service/FOLLOW-UPS.md`, `04-hld-projects/url-shortener/FOLLOW-UPS.md`

> - **Channel matrix:** Polling for low-frequency updates, long polling for compatibility fallback, SSE for one-way server push, WebSocket for bidirectional high-frequency flows. - **Fallback policy:** Keep a deterministic downgrade path (`websocket -> sse -> long polling`) for restrictive networks. - **Ordering + replay:** Assign monotonic event IDs and replay missed ranges after reconnect. - **Connection management:** Maintain user-to-connection mapping with heartbeat and idle timeouts.

#### Paragraph b96c93076d (in 4 docs)
Docs: `04-hld-projects/ecommerce-backend/FOLLOW-UPS.md`, `04-hld-projects/file-storage/FOLLOW-UPS.md`, `04-hld-projects/notification-service/FOLLOW-UPS.md`, `04-hld-projects/url-shortener/FOLLOW-UPS.md`

> - **Start optimistic:** Version-check + bounded retry for low conflict workloads. - **Escalate selectively:** Move hot keys to pessimistic lock or serialized queue lanes. - **Distributed coordination:** Use distributed lock only when cross-node exclusivity is truly required. - **Safety controls:** Add idempotency keys, retry jitter, lock timeout, and deadlock avoidance rules.

#### Paragraph 25a930497d (in 4 docs)
Docs: `04-hld-projects/ecommerce-backend/FOLLOW-UPS.md`, `04-hld-projects/file-storage/FOLLOW-UPS.md`, `04-hld-projects/notification-service/FOLLOW-UPS.md`, `04-hld-projects/url-shortener/FOLLOW-UPS.md`

> - **State machine first:** Define explicit lifecycle states and transition guards. - **Saga style:** Commit each step independently with compensating actions for rollback. - **Durability:** Persist workflow checkpoints before advancing to the next step. - **Idempotency:** Require stable idempotency keys for all side-effecting steps. - **Versioning:** Keep old workflow definitions alive for in-flight instances during upgrades.

#### Paragraph 011c9cca3a (in 3 docs)
Docs: `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/APPROACH.md`, `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/DESIGN.md`, `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/PROBLEM.md`

> - `__init__(self, k: int = 4)` - `generate_draft_tokens(self, vocab_size: int = 32000) -> Tuple[List[int], List[float]]` - `calculate_acceptance_probability(self, p_target: float, p_draft: float) -> float` - `verify_step(self, draft_tokens: List[int], p_draft: List[float], p_target: List[float], resample_token_id: int, fallback_token_id: int) -> Tuple[List[int], int]` - `get_speedup_ratio(self) -> float`

#### Paragraph e91742523e (in 3 docs)
Docs: `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/APPROACH.md`, `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/DESIGN.md`, `06-genai-systems/01-llm-lld-projects/speculative-decoding-cache/PROBLEM.md`

> From the test suite (`test_partial_rejection_and_resample`), here is a boundary case showing partial rejection: - **Given:** $K=3$. Draft tokens `[10, 20, 30]`. - **Probabilities:** $P_{draft} = [0.5, 0.8, 0.5]$ and $P_{target} = [0.5, 0.2, 0.5]$. - **Execution Trace:** - Token `10`: $P_{target} / P_{draft} = 0.5 / 0.5 = 1.0$. Always accepted. - Token `20`: $P_{target} / P_{draft} = 0.2 / 0.8 = 0.25$. - If the random uniform sample $> 0.25$, Token `20` is **rejected**. - **Result:** Evaluation halts immediately for the 3rd token. It appends the accepted token `10` and immediately appends a fallback `resample_token_id` (e.g., `99`) in place of `20`. The final accepted list is `[10, 99]`, and the sequence's KV cache length increases by 2. Target evaluations increment by 1.

#### Paragraph 41aa17d8c4 (in 10 docs)
Docs: `solutions/lld-amazon-locker.md`, `solutions/lld-connect-four.md`, `solutions/lld-logging-framework.md`, `solutions/lld-meeting-room-scheduler.md`, `solutions/lld-multi-policy-cache.md`, `solutions/lld-online-auction.md`, `solutions/lld-social-post-search.md`, `solutions/lld-stack-overflow.md`, `solutions/lld-text-editor.md`, `solutions/lld-unix-vfs.md`

> Please refer to the link above for the complete breakdown, including: - 45-minute pacing and interview narrative. - Entity modeling, data structure rationales, and design pattern justifications. - Concurrency defenses, including concurrent barrier-start contention strategies. - Failure handling, idempotency, and edge cases. - Reference contracts matching Java and Python implementations. - Version-specific feature deltas (v1, v2, v3).

Checker source: `scripts/check_doc_duplication.py`.

## Steps
1. For each paragraph, decide which one or two docs it really belongs in (where it is on topic). Keep it there unchanged, unless it is filler (generic sentences that would fit any system, for example 'Follow-up context regarding ... Prepare to discuss this in depth' or 'Scoring note ... Red Flag Warning ...' lists): filler is deleted from every doc, keepers included, and each doc is backfilled to its word floor with original content. To make this deterministic for real content: the keepers are the first two docs in each paragraph's `Docs:` list, except that `04-hld-projects/DESIGN-TEMPLATE.md` is never edited: if it is in a list it is one keeper and is left alone, and only the first other doc in the list is the second keeper. Template checklists (for example the 'Requirements and constraints captured' checklist) come from `04-hld-projects/DESIGN-TEMPLATE.md`: keep them in the keepers, and in every other doc rewrite the checklist so each line names this unit's own requirement, estimate or decision instead of the generic label.
2. In every other doc, either delete the paragraph (if it is boilerplate, a template checklist or generic filler and the doc still reads well) or rewrite it into text that is specific to that doc's unit: its own components, numbers, trade-offs and failure cases. A light rewording of the same sentences does not count; the checker compares the whole paragraph, but a reviewer will also reject reworded filler.
3. After the edit, a doc must still meet its word floor (400 words for PROBLEM, PITFALLS, FOLLOW-UPS, RUBRIC, DESIGN and INTERVIEW-QA). If you removed text and the doc is now short, write original content to replace it.
4. Do not edit a doc that is not in the list above. Template files are not in the list on purpose.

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

T1. `python3 -B scripts/check_doc_duplication.py | grep -E 'a019563db6|b96c93076d|25a930497d|011c9cca3a|e91742523e|41aa17d8c4'` -> no output for any paragraph id listed above (one grep with all ids joined by `|` is enough).
T2. `python3 -B scripts/check_doc_depth.py | grep -E '04\-hld\-projects/ecommerce\-backend/FOLLOW\-UPS\.md|04\-hld\-projects/file\-storage/FOLLOW\-UPS\.md|04\-hld\-projects/notification\-service/FOLLOW\-UPS\.md|04\-hld\-projects/url\-shortener/FOLLOW\-UPS\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/APPROACH\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/DESIGN\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/PROBLEM\.md|solutions/lld\-amazon\-locker\.md|solutions/lld\-connect\-four\.md|solutions/lld\-logging\-framework\.md|solutions/lld\-meeting\-room\-scheduler\.md|solutions/lld\-multi\-policy\-cache\.md|solutions/lld\-online\-auction\.md|solutions/lld\-social\-post\-search\.md|solutions/lld\-stack\-overflow\.md|solutions/lld\-text\-editor\.md|solutions/lld\-unix\-vfs\.md'` -> no output.
T3. Robust check (the checker prints only three docs per paragraph): run this and expect no output.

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
pat = re.compile(r'04\-hld\-projects/ecommerce\-backend/FOLLOW\-UPS\.md|04\-hld\-projects/file\-storage/FOLLOW\-UPS\.md|04\-hld\-projects/notification\-service/FOLLOW\-UPS\.md|04\-hld\-projects/url\-shortener/FOLLOW\-UPS\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/APPROACH\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/DESIGN\.md|06\-genai\-systems/01\-llm\-lld\-projects/speculative\-decoding\-cache/PROBLEM\.md|solutions/lld\-amazon\-locker\.md|solutions/lld\-connect\-four\.md|solutions/lld\-logging\-framework\.md|solutions/lld\-meeting\-room\-scheduler\.md|solutions/lld\-multi\-policy\-cache\.md|solutions/lld\-online\-auction\.md|solutions/lld\-social\-post\-search\.md|solutions/lld\-stack\-overflow\.md|solutions/lld\-text\-editor\.md|solutions/lld\-unix\-vfs\.md')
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
None of the listed paragraphs is in more than two docs, and no listed doc fell under its word floor.


## If you cannot finish
Open no half-done PR. Report which input rows you finished, which you did not, and why, under `Not done / follow-ups` in the PR body. A task is split in two rather than rushed: if your change would pass about 1,500 added or modified lines (pure deletions do not count), stop and report which part to split.
