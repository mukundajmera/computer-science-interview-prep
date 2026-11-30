# W0: Tooling and checkers (tooling)

22 tasks, first ID AT-255, last ID AT-276 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-255: Fix Python test runner glob so it skips helper folders

- id: AT-255
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: none
- branch: `agent-task/at-255-fix-python-test-runner-glob-so-it-skips-helper-fol`
- allowed files: `scripts/run_python_tests.py, scripts/tests/`
- goal: The runner reports 2 false failures for 02-lld-projects/test_helpers and evaluation-harness/python/v1-basic. Make discovery skip helper-only folders and handle a missing tests folder, add a unit test for each case. Before implementing, inspect open PR #288 (the same runner-glob fix). If it lands, verify its regression coverage and close this task as satisfied; do not create a duplicate fix.
- checks: python3 scripts/run_python_tests.py exits 0 on a clean main; new tests in scripts/tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Fix Python test runner glob so it skips helper folders`

### AT-256: Add a document-depth report with per-file exceptions

- id: AT-256
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-255
- branch: `agent-task/at-256-add-a-document-depth-report-with-per-file-exceptio`
- allowed files: `scripts/check_doc_depth.py, scripts/tests/test_check_doc_depth.py`
- goal: Report, but do not equate length with quality, any tracked unit doc under its section floor (400 words for PROBLEM/PITFALLS/FOLLOW-UPS/RUBRIC/DESIGN/INTERVIEW-QA; allowlist file lists known exceptions). Read-only, stdlib only.
- checks: Checker reports current thin docs and preserves explicit exceptions; regression tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a document-depth report with per-file exceptions`

### AT-257: Add a unit-structure checker (required docs per section)

- id: AT-257
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-256
- branch: `agent-task/at-257-add-a-unit-structure-checker-required-docs-per-sec`
- allowed files: `scripts/check_unit_structure.py, scripts/tests/test_check_unit_structure.py`
- goal: Encode the required document set per section (LLD, HLD, HLD concept, GenAI concept, GenAI LLD, GenAI HLD) with an allowlist for grandfathered gaps; print one line per gap.
- checks: Runs on main with allowlist, exit 0; tests cover a missing and a present case
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a unit-structure checker (required docs per section)`

### AT-258: Add a heading-consistency checker for unit docs

- id: AT-258
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-255, AT-257
- branch: `agent-task/at-258-add-a-heading-consistency-checker-for-unit-docs`
- allowed files: `scripts/check_doc_headings.py, scripts/tests/test_check_doc_headings.py`
- goal: For each doc type, compare the level-2 headings against the section template and report units that miss required headings.
- checks: Runs on main in report mode; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a heading-consistency checker for unit docs`

### AT-259: Add a version-track checker (v1/v2/v3 present and tested)

- id: AT-259
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-255, AT-258
- branch: `agent-task/at-259-add-a-version-track-checker-v1-v2-v3-present-and-t`
- allowed files: `scripts/check_version_tracks.py, scripts/tests/test_check_version_tracks.py`
- goal: Match any v2* or v3* folder name (not only v2-extended), report units missing a track or tests per track, honor a GenAI no-Java rule.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a version-track checker (v1/v2/v3 present and tested)`

### AT-260: Add a diagram-presence checker (each unit has at least one Mermaid diagram)

- id: AT-260
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-255, AT-259
- branch: `agent-task/at-260-add-a-diagram-presence-checker-each-unit-has-at-le`
- allowed files: `scripts/check_diagram_presence.py, scripts/tests/test_check_diagram_presence.py`
- goal: Count .mmd files and fenced mermaid blocks per unit and report units with none; allowlist for pending units.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a diagram-presence checker (each unit has at least one Mermaid dia`

### AT-261: Extend Mermaid validation with an opt-in full render mode

- id: AT-261
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-260
- branch: `agent-task/at-261-extend-mermaid-validation-with-an-opt-in-full-rend`
- allowed files: `scripts/check_mermaid_sources.py, scripts/tests/`
- goal: Reuse the existing source validator; add --render-all to render tracked .mmd files and fenced Mermaid blocks into /tmp. Absence of mmdc is BLOCKED, never a pass. Do not add a new dependency.
- checks: With mmdc installed every diagram renders; without it report BLOCKED; regression tests cover both paths
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Extend Mermaid validation with an opt-in full render mode`

### AT-262: Add a code-fence language tag checker

- id: AT-262
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-261
- branch: `agent-task/at-262-add-a-code-fence-language-tag-checker`
- allowed files: `scripts/check_code_fences.py, scripts/tests/`
- goal: Report fenced code blocks without a language tag and tags that do not match content (java in python files etc.).
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a code-fence language tag checker`

### AT-263: Add a repeated-boilerplate detector across unit docs

- id: AT-263
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-262
- branch: `agent-task/at-263-add-a-repeated-boilerplate-detector-across-unit-do`
- allowed files: `scripts/check_doc_duplication.py, scripts/tests/`
- goal: Flag paragraphs of 40+ words that appear verbatim in more than two docs, to keep prose original per unit.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a repeated-boilerplate detector across unit docs`

### AT-264: Add a flashcard and quiz format checker

- id: AT-264
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-263
- branch: `agent-task/at-264-add-a-flashcard-and-quiz-format-checker`
- allowed files: `scripts/check_quiz_flashcard_format.py, scripts/tests/`
- goal: Validate every quiz has numbered questions with an answers file entry and every flashcard deck follows the deck format.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a flashcard and quiz format checker`

### AT-265: Add a coding-problem artifact completeness report

- id: AT-265
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-264
- branch: `agent-task/at-265-add-a-coding-problem-artifact-completeness-report`
- allowed files: `scripts/check_coding_problem_report.py, scripts/tests/`
- goal: Report per problem: solutions count, both languages, cases count, README complexity section, patterns tag.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a coding-problem artifact completeness report`

### AT-266: Extend anchor link tests for punctuation and duplicate headings

- id: AT-266
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-255, all AT-261..AT-265
- branch: `agent-task/at-266-extend-anchor-link-tests-for-punctuation-and-dupli`
- allowed files: `scripts/tests/test_check_markdown_links.py`
- goal: The existing markdown link checker already validates anchors. Add regression cases for Unicode headings, duplicate headings and percent-encoded fragments; fix only demonstrated discrepancies.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Extend anchor link tests for punctuation and duplicate headings`

### AT-267: Extend GenAI currentness reporting with stale and unverified claim counts

- id: AT-267
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-266
- branch: `agent-task/at-267-extend-genai-currentness-reporting-with-stale-and`
- allowed files: `scripts/check_genai_currentness.py, scripts/tests/`
- goal: Extend the existing ledger checker rather than invent a second freshness field. Distinguish source-verified entries from inherited dates and report review_due totals without changing dates automatically.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Extend GenAI currentness reporting with stale and unverified claim cou`

### AT-268: Extend the existing smoke runner with a fast checker profile

- id: AT-268
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-267
- branch: `agent-task/at-268-extend-the-existing-smoke-runner-with-a-fast-check`
- allowed files: `scripts/check_repo_smoke.py, scripts/tests/`
- goal: Reuse the existing named-check orchestrator. Add the new checker entries and a documented fast profile, with a regression proving helper or self-discovery cannot recurse.
- checks: python3 scripts/check_repo_smoke.py exits 0
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Extend the existing smoke runner with a fast checker profile`

### AT-269: Add a content-stats generator that prints counts to stdout

- id: AT-269
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-268
- branch: `agent-task/at-269-add-a-content-stats-generator-that-prints-counts-t`
- allowed files: `scripts/content_stats.py, scripts/tests/`
- goal: Print units, docs, words, diagrams, tracks, tests per section so READMEs can cite real numbers. Output only, never writes tracked files.
- checks: Runs; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a content-stats generator that prints counts to stdout`

### AT-270: Wire new checker regressions into the existing smoke CI job

- id: AT-270
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-269
- branch: `agent-task/at-270-wire-new-checker-regressions-into-the-existing-smo`
- allowed files: `.github/workflows/repo-smoke.yml`
- goal: Use explicit baseline files for existing debt and fail on newly introduced errors. Report-only scans must not be presented as green enforcement.
- checks: Workflow lint passes (actionlint or yaml parse); CI run green
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Wire new checker regressions into the existing smoke CI job`

### AT-271: Add PR template and agent-task PR checklist

- id: AT-271
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-270
- branch: `agent-task/at-271-add-pr-template-and-agent-task-pr-checklist`
- allowed files: `.github/PULL_REQUEST_TEMPLATE.md`
- goal: Template mirroring the backlog PR body.
- checks: File renders; link check passes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add PR template and agent-task PR checklist`

### AT-272: Add CODEOWNERS-free contribution lanes doc (which folders can change in parallel)

- id: AT-272
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-271
- branch: `agent-task/at-272-add-codeowners-free-contribution-lanes-doc-which-f`
- allowed files: `.github/CONTRIBUTING.md`
- goal: Document the lane map used by this backlog so parallel work does not collide.
- checks: Link check passes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add CODEOWNERS-free contribution lanes doc (which folders can change i`

### AT-273: Add a templates audit for the 20 files in resources/templates

- id: AT-273
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: AT-272
- branch: `agent-task/at-273-add-a-templates-audit-for-the-20-files-in-resource`
- allowed files: `resources/templates/README.md`
- goal: State which template applies to which unit type and fix stale names.
- checks: Link check passes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a templates audit for the 20 files in resources/templates`

### AT-274: Add a scaffolding script for new units (docs skeleton per section)

- id: AT-274
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-269, AT-273
- branch: `agent-task/at-274-add-a-scaffolding-script-for-new-units-docs-skelet`
- allowed files: `scripts/scaffold_unit.py, scripts/tests/`
- goal: Generate the required file set with section-correct headings and complete example placeholders, dry-run by default.
- checks: Dry run output reviewed; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a scaffolding script for new units (docs skeleton per section)`

### AT-275: Add a spell and terminology list check for common technical terms

- id: AT-275
- status: PLANNED
- type: tool | wave: W0 | size: M
- depends_on: all AT-255..AT-269, AT-274
- branch: `agent-task/at-275-add-a-spell-and-terminology-list-check-for-common`
- allowed files: `scripts/check_terminology.py, scripts/tests/`
- goal: A small stdlib terms list (Kubernetes, PostgreSQL, gRPC, OAuth...) to enforce consistent spelling.
- checks: Runs on main; tests pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Add a spell and terminology list check for common technical terms`

### AT-276: W0 exit gate: run every checker on main and record the baseline

- id: AT-276
- status: PLANNED
- type: tool | wave: W0 | size: S
- depends_on: all AT-255..AT-275
- branch: `agent-task/at-276-w0-exit-gate-run-every-checker-on-main-and-record`
- allowed files: `docs/backlog/world-class/BASELINE.md`
- goal: Run all new checkers on main, record counts and known exceptions in a baseline note. Later waves depend on this.
- checks: python3 scripts/check_repo_smoke.py exits 0
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: W0 exit gate: run every checker on main and record the baseline`
