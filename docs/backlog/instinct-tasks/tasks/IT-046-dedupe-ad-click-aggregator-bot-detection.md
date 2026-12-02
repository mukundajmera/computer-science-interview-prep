# IT-046: Replace 8 repeated paragraphs in ad-click-aggregator, bot-detection, brokerage-platform, collaborative-doc-editor...

- id: IT-046
- type: docs
- size: M
- branch: `agent-task/it-046-dedupe-ad-click-aggregator-bot-detection`
- commit message: `docs: replace 8 repeated paragraphs in ad-click-aggregator, bot-detection, brokerage-platform, collaborative-doc-editor...`
- PR title: `docs: replace 8 repeated paragraphs in ad-click-aggregator, bot-detection, brokerage-platform, collaborative-doc-editor...`
- step: 46 of 116 in RUNBOOK.md
- depends_on: step 45 of RUNBOOK.md: IT-045 merged
- merge rule: open the PR and stop. A human merges it before the next step starts. Branch from current `main` after that merge.

## Allowed files
- `02-lld-projects/instagram-core/README.md`
- `02-lld-projects/library-management/FOLLOW-UPS.md`
- `02-lld-projects/library-management/PITFALLS.md`
- `02-lld-projects/library-management/RUBRIC.md`
- `02-lld-projects/linkedin-connection/FOLLOW-UPS.md`
- `02-lld-projects/linkedin-connection/PITFALLS.md`
- `02-lld-projects/linkedin-connection/RUBRIC.md`
- `02-lld-projects/live-comments/README.md`
- `02-lld-projects/lru-cache/FOLLOW-UPS.md`
- `02-lld-projects/lru-cache/PITFALLS.md`
- `02-lld-projects/lru-cache/RUBRIC.md`
- `02-lld-projects/online-auction/README.md`
- `02-lld-projects/price-tracking-service/README.md`
- `02-lld-projects/social-post-search/README.md`
- `02-lld-projects/youtube-top-k/README.md`
- `04-hld-projects/ad-click-aggregator/DESIGN.md`
- `04-hld-projects/bot-detection/DESIGN.md`
- `04-hld-projects/brokerage-platform/DESIGN.md`
- `04-hld-projects/collaborative-doc-editor/DESIGN.md`
- `04-hld-projects/content-moderation/DESIGN.md`
- `04-hld-projects/distributed-cache/DESIGN.md`
- `04-hld-projects/job-scheduler/DESIGN.md`
- `04-hld-projects/metrics-monitoring/DESIGN.md`
- `04-hld-projects/quick-commerce-delivery/DESIGN.md`
- `04-hld-projects/ride-sharing/DESIGN.md`
- `04-hld-projects/search-autocomplete/DESIGN.md`
- `04-hld-projects/ticketing-platform/DESIGN.md`
- `04-hld-projects/video-recommendations/DESIGN.md`

## Goal
The duplication checker flags a paragraph of 40 words or more that appears word for word in more than two docs. Each paragraph below is such a repeat. Make every paragraph appear in at most two docs, by rewriting or removing the extra copies.

## Input (everything you need is in this repository)
Repeated paragraphs and every doc they appear in (live output of `python3 -B scripts/check_doc_duplication.py`, with the full text; the checker lowercases text, the quote shows the original):

#### Paragraph 2208103baa (in 6 docs)
Docs: `02-lld-projects/instagram-core/README.md`, `02-lld-projects/live-comments/README.md`, `02-lld-projects/online-auction/README.md`, `02-lld-projects/price-tracking-service/README.md`, `02-lld-projects/social-post-search/README.md`, `02-lld-projects/youtube-top-k/README.md`

> 1. Read [PROBLEM] (./PROBLEM.md) first: functional requirements, non-functional requirements, core types, and the version roadmap. 2. Read [APPROACH] (./APPROACH.md) for the architectural stance: what the design optimizes for and which trade-offs it accepts. 3. Read [DESIGN] (./DESIGN.md) for the class-level structure and the contracts between components. 4. Read [CODE-WALKTHROUGH] (./CODE-WALKTHROUGH.md) last, with the code open, tracing one operation end to end. 5. Compare the same operation across v1, v2, and v3: the differences are the interview.

#### Paragraph 29a27f3aef (in 3 docs)
Docs: `02-lld-projects/library-management/FOLLOW-UPS.md`, `02-lld-projects/linkedin-connection/FOLLOW-UPS.md`, `02-lld-projects/lru-cache/FOLLOW-UPS.md`

> Follow-up context regarding Storage Costs: Prepare to discuss this in depth. Follow-up context regarding Compute Costs: Prepare to discuss this in depth. Follow-up context regarding Network Bandwidth: Prepare to discuss this in depth. Follow-up context regarding Data Compliance (GDPR): Prepare to discuss this in depth. Follow-up context regarding Security Posture: Prepare to discuss this in depth. Follow-up context regarding Incident Response: Prepare to discuss this in depth. Follow-up context regarding On-call Playbooks: Prepare to discuss this in depth. Follow-up context regarding Performance Testing: Prepare to discuss this in depth. Follow-up context regarding Chaos Engineering: Prepare to discuss this in depth. Follow-up context regarding Capacity Planning: Prepare to discuss this in depth. Follow-up context regarding Tech Debt Management: Prepare to discuss this in depth. Follow-up context regarding Team Topologies: Prepare to discuss this in depth. Follow-up context regarding Vendor Lock-in: Prepare to discuss this in depth. Follow-up context regarding Open Source Alternatives: Prepare to discuss this in depth. Follow-up context regarding Build vs Buy Decisions: Prepare to discuss this in depth. Follow-up context regarding Time to Market: Prepare to discuss this in depth. Follow-up context regarding A/B Testing Infrastructure: Prepare to discuss this in depth. Follow-up context regarding Feature Flags: Prepare to discuss this in depth. Follow-up context regarding Schema Migrations: Prepare to discuss this in depth. Follow-up context regarding Data Archival: Prepare to discuss this in depth.

#### Paragraph be07caa50a (in 3 docs)
Docs: `02-lld-projects/library-management/PITFALLS.md`, `02-lld-projects/linkedin-connection/PITFALLS.md`, `02-lld-projects/lru-cache/PITFALLS.md`

> Finally, consider the operational aspects. How will you deploy this? How do you monitor its health? What are the key SLIs (Service Level Indicators) you would track? A senior engineer not only designs the architecture but also plans for its long-term maintainability and operability in a production environment.

#### Paragraph b7bb053cd8 (in 3 docs)
Docs: `02-lld-projects/library-management/RUBRIC.md`, `02-lld-projects/linkedin-connection/RUBRIC.md`, `02-lld-projects/lru-cache/RUBRIC.md`

> This rubric is designed to provide a standardized, objective framework for evaluating candidates on the complex task of system design. However, interviewers must apply context. A junior candidate might score highly by following standard patterns well, while a staff candidate is expected to invent novel solutions to edge-case bottlenecks.

#### Paragraph 3ff58a7918 (in 3 docs)
Docs: `02-lld-projects/library-management/RUBRIC.md`, `02-lld-projects/linkedin-connection/RUBRIC.md`, `02-lld-projects/lru-cache/RUBRIC.md`

> Scoring note for Clarity of Thought: Look for this specific signal during evaluation. Scoring note for Whiteboarding Skills: Look for this specific signal during evaluation. Scoring note for Handling Ambiguity: Look for this specific signal during evaluation. Scoring note for Receptiveness to Feedback: Look for this specific signal during evaluation. Scoring note for Domain Knowledge: Look for this specific signal during evaluation. Scoring note for System Intuition: Look for this specific signal during evaluation. Scoring note for Pacing and Time Management: Look for this specific signal during evaluation. Scoring note for Breadth of Experience: Look for this specific signal during evaluation. Scoring note for Depth of Expertise: Look for this specific signal during evaluation. Scoring note for Pragmatism vs Perfectionism: Look for this specific signal during evaluation. Scoring note for Customer Empathy: Look for this specific signal during evaluation. Scoring note for Business Acumen: Look for this specific signal during evaluation. Scoring note for Security Awareness: Look for this specific signal during evaluation. Scoring note for Operational Readiness: Look for this specific signal during evaluation. Scoring note for Mentorship Potential: Look for this specific signal during evaluation. Scoring note for Technical Leadership: Look for this specific signal during evaluation. Scoring note for Decision Making Framework: Look for this specific signal during evaluation. Scoring note for Risk Assessment: Look for this specific signal during evaluation. Scoring note for Conflict Resolution (Technical): Look for this specific signal during evaluation. Scoring note for Self-Correction: Look for this specific signal during evaluation.

#### Paragraph 95645e1171 (in 3 docs)
Docs: `02-lld-projects/library-management/RUBRIC.md`, `02-lld-projects/linkedin-connection/RUBRIC.md`, `02-lld-projects/lru-cache/RUBRIC.md`

> Red Flag Warning: Candidate fails to address Scalability limits effectively. Red Flag Warning: Candidate fails to address Single points of failure effectively. Red Flag Warning: Candidate fails to address Data consistency guarantees effectively. Red Flag Warning: Candidate fails to address Security vulnerabilities effectively. Red Flag Warning: Candidate fails to address Network latency effectively. Red Flag Warning: Candidate fails to address Storage costs effectively. Red Flag Warning: Candidate fails to address Algorithmic complexity effectively. Red Flag Warning: Candidate fails to address Database bottlenecks effectively. Red Flag Warning: Candidate fails to address Message loss effectively. Red Flag Warning: Candidate fails to address Cache stampedes effectively. Red Flag Warning: Candidate fails to address Race conditions effectively. Red Flag Warning: Candidate fails to address Schema evolution effectively. Red Flag Warning: Candidate fails to address Code Maintainability effectively. Red Flag Warning: Candidate fails to address Extensibility effectively. Red Flag Warning: Candidate fails to address Deployment Strategies effectively. Red Flag Warning: Candidate fails to address Observability Practices effectively.

#### Paragraph a6f8a2ded1 (in 6 docs)
Docs: `04-hld-projects/ad-click-aggregator/DESIGN.md`, `04-hld-projects/content-moderation/DESIGN.md`, `04-hld-projects/metrics-monitoring/DESIGN.md`, `04-hld-projects/ride-sharing/DESIGN.md`, `04-hld-projects/search-autocomplete/DESIGN.md`, `04-hld-projects/video-recommendations/DESIGN.md`

> - [x] I skipped clarifying requirements - [x] I did estimates that did not influence design - [x] I added sharding/queueing without scale justification - [x] I did not mention failure handling - [x] I did not articulate trade-offs explicitly - [x] I left no time for summary

#### Paragraph 9dd98c8f37 (in 10 docs)
Docs: `04-hld-projects/bot-detection/DESIGN.md`, `04-hld-projects/brokerage-platform/DESIGN.md`, `04-hld-projects/collaborative-doc-editor/DESIGN.md`, `04-hld-projects/content-moderation/DESIGN.md`, `04-hld-projects/distributed-cache/DESIGN.md`, `04-hld-projects/job-scheduler/DESIGN.md`, `04-hld-projects/quick-commerce-delivery/DESIGN.md`, `04-hld-projects/search-autocomplete/DESIGN.md`, `04-hld-projects/ticketing-platform/DESIGN.md`, `04-hld-projects/video-recommendations/DESIGN.md`

> - [x] Requirements and constraints captured - [x] Estimates tied to decisions - [x] APIs and entities are coherent - [x] Read/write paths are explicit - [x] Deep dive completed - [x] Trade-offs stated - [x] Follow-ups addressed - [x] Strong summary delivered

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

T1. `python3 -B scripts/check_doc_duplication.py | grep -E '2208103baa|29a27f3aef|be07caa50a|b7bb053cd8|3ff58a7918|95645e1171|a6f8a2ded1|9dd98c8f37'` -> no output for any paragraph id listed above (one grep with all ids joined by `|` is enough).
T2. `python3 -B scripts/check_doc_depth.py | grep -E '02\-lld\-projects/instagram\-core/README\.md|02\-lld\-projects/library\-management/FOLLOW\-UPS\.md|02\-lld\-projects/library\-management/PITFALLS\.md|02\-lld\-projects/library\-management/RUBRIC\.md|02\-lld\-projects/linkedin\-connection/FOLLOW\-UPS\.md|02\-lld\-projects/linkedin\-connection/PITFALLS\.md|02\-lld\-projects/linkedin\-connection/RUBRIC\.md|02\-lld\-projects/live\-comments/README\.md|02\-lld\-projects/lru\-cache/FOLLOW\-UPS\.md|02\-lld\-projects/lru\-cache/PITFALLS\.md|02\-lld\-projects/lru\-cache/RUBRIC\.md|02\-lld\-projects/online\-auction/README\.md|02\-lld\-projects/price\-tracking\-service/README\.md|02\-lld\-projects/social\-post\-search/README\.md|02\-lld\-projects/youtube\-top\-k/README\.md|04\-hld\-projects/ad\-click\-aggregator/DESIGN\.md|04\-hld\-projects/bot\-detection/DESIGN\.md|04\-hld\-projects/brokerage\-platform/DESIGN\.md|04\-hld\-projects/collaborative\-doc\-editor/DESIGN\.md|04\-hld\-projects/content\-moderation/DESIGN\.md|04\-hld\-projects/distributed\-cache/DESIGN\.md|04\-hld\-projects/job\-scheduler/DESIGN\.md|04\-hld\-projects/metrics\-monitoring/DESIGN\.md|04\-hld\-projects/quick\-commerce\-delivery/DESIGN\.md|04\-hld\-projects/ride\-sharing/DESIGN\.md|04\-hld\-projects/search\-autocomplete/DESIGN\.md|04\-hld\-projects/ticketing\-platform/DESIGN\.md|04\-hld\-projects/video\-recommendations/DESIGN\.md'` -> no output.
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
pat = re.compile(r'02\-lld\-projects/instagram\-core/README\.md|02\-lld\-projects/library\-management/FOLLOW\-UPS\.md|02\-lld\-projects/library\-management/PITFALLS\.md|02\-lld\-projects/library\-management/RUBRIC\.md|02\-lld\-projects/linkedin\-connection/FOLLOW\-UPS\.md|02\-lld\-projects/linkedin\-connection/PITFALLS\.md|02\-lld\-projects/linkedin\-connection/RUBRIC\.md|02\-lld\-projects/live\-comments/README\.md|02\-lld\-projects/lru\-cache/FOLLOW\-UPS\.md|02\-lld\-projects/lru\-cache/PITFALLS\.md|02\-lld\-projects/lru\-cache/RUBRIC\.md|02\-lld\-projects/online\-auction/README\.md|02\-lld\-projects/price\-tracking\-service/README\.md|02\-lld\-projects/social\-post\-search/README\.md|02\-lld\-projects/youtube\-top\-k/README\.md|04\-hld\-projects/ad\-click\-aggregator/DESIGN\.md|04\-hld\-projects/bot\-detection/DESIGN\.md|04\-hld\-projects/brokerage\-platform/DESIGN\.md|04\-hld\-projects/collaborative\-doc\-editor/DESIGN\.md|04\-hld\-projects/content\-moderation/DESIGN\.md|04\-hld\-projects/distributed\-cache/DESIGN\.md|04\-hld\-projects/job\-scheduler/DESIGN\.md|04\-hld\-projects/metrics\-monitoring/DESIGN\.md|04\-hld\-projects/quick\-commerce\-delivery/DESIGN\.md|04\-hld\-projects/ride\-sharing/DESIGN\.md|04\-hld\-projects/search\-autocomplete/DESIGN\.md|04\-hld\-projects/ticketing\-platform/DESIGN\.md|04\-hld\-projects/video\-recommendations/DESIGN\.md')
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
