# W0 exit gate: baseline on main

Measured on main at `da9d0dd44b746e710ebdf2aeaf87ff97f2d40894` (after AT-275, #312). Repo Smoke and Portal Pages were green on that commit. Every checker below is advisory: it prints findings and exits 0, so a count here is existing debt, not a pass. The ratchet step added in AT-270 fails CI when one of the first eight counts rises above its number in `.github/workflows/repo-smoke.yml`.

## Gate result

| Gate | Result |
|---|---|
| `python3 scripts/check_repo_smoke.py` in CI on this commit | Repo Smoke green (Stable validation and Build static portal) |
| Same command in the author's sandbox | Exit 1 from one error only: `test_curriculum_check_docs.test_mermaid_missing_cli`. That test points the Mermaid command at a fake path and expects FileNotFoundError; in the author's sandbox subprocess raises PermissionError (errno 13, a PATH quirk) for the missing command instead. Exits 0 in CI. All other smoke entries print PASS |
| `python3 scripts/check_repo_smoke.py --profile fast` | Exit 0: 11 PASS, 9 REPORT (advisory entries print REPORT, not PASS) |
| `python3 -m unittest discover scripts/tests` | 532 tests, 31 skipped, 2 expected failures (the two link-checker anchor cases noted below), 1 sandbox-only error (the PermissionError case above) |

## Advisory checker counts

| Checker | Count on main | Ratcheted in CI |
|---|---|---|
| `check_unit_structure.py` | 231 units, 15 missing required documents, 115 advisory | yes, baseline 15 |
| `check_doc_headings.py` | 1261 documents, 46 with heading gaps | yes, baseline 46 |
| `check_version_tracks.py` | 391 unit-language pairs, 469 findings | yes, baseline 469 |
| `check_diagram_presence.py` | 231 units, 38 without a diagram | yes, baseline 38 |
| `check_code_fences.py` | 3379 blocks, 1019 findings | yes, baseline 1019 |
| `check_doc_duplication.py` | 2234 documents, 174 repeated paragraphs | yes, baseline 174 |
| `check_quiz_flashcard_format.py` | 41 quizzes, 28 decks, 1 finding (networking-fundamentals-quiz says 27 questions, has 28) | yes, baseline 1 |
| `check_coding_problem_report.py` | 275 problems, 276 findings (274 README-complexity, 2 id-versus-folder mismatches) | yes, baseline 276 |
| `check_doc_depth.py` | 802 documents, 279 thin | no |
| `check_terminology.py` | 2236 files, 92 findings in 43 files (WebSocket 35, OpenAI 21, ZooKeeper 11, API 11, Memcached 3, LLM 3, Cloudflare 2, WebSockets 2, JavaScript 1, PostgreSQL 1, Redis 1, YAML 1) | no, not in the fast profile |
| `check_genai_currentness.py` | `genai-currentness: ok` (a count report: 224 volatile-claim groups, 14 GenAI HLD interviews) | no |

## Content statistics (`scripts/content_stats.py`)

231 units, 1325 documents, 1,172,541 words, 502 diagrams, 907 version tracks, 787 test files.

| Section | Units | Docs | Words | Diagrams | Tracks | Tests |
|---|---|---|---|---|---|---|
| 02-lld-projects | 61 | 495 | 280876 | 91 | 358 | 263 |
| 03-hld-concepts | 64 | 141 | 191115 | 81 | 169 | 152 |
| 04-hld-projects | 53 | 433 | 390753 | 176 | 303 | 285 |
| 06-genai-systems/00-concepts | 20 | 43 | 94081 | 51 | 1 | 1 |
| 06-genai-systems/01-llm-lld-projects | 17 | 112 | 74299 | 42 | 48 | 56 |
| 06-genai-systems/02-llm-hld-projects | 16 | 101 | 141417 | 61 | 28 | 30 |
| total | 231 | 1325 | 1172541 | 502 | 907 | 787 |

## Known exceptions and open follow-ups

- No allowlist files exist yet. Every count above is unexcused debt that later waves are meant to reduce. When a wave lowers a count, lower the matching number in `.github/workflows/repo-smoke.yml` in the next hotspot-sync task.
- The ratchet compares counts, so it cannot tell one fixed finding from one new finding in the same change.
- `scripts/check_markdown_links.py` mishandles link text inside headings and combining marks in heading anchors. Two tests in `test_check_markdown_links.py` carry `expectedFailure` until that is fixed in a separate task.
- `check_terminology.py` has a deliberate false positive: "REdis" in the RESP expansion in `04-hld-projects/distributed-cache/DESIGN.md`.
- Optional review follow-ups not yet done: `content_stats.py` exit 2 on a nonexistent `--root`, OSError on broken symlinks, `Test*.java` helper over-match and `.mmd` case-insensitivity (#306); anchoring the ratchet regexes to the summary prefix (#307); `scaffold_unit.py` range-check for `--threshold` and a full-match name pattern (#311); `check_terminology.py` catch for an undecodable allowlist and skipping non-file `.md` entries (#312); `resources/templates/README.md` wording, "learner-facing documents" in the no-inbound-links note (#310).
- One CI test, `test_curriculum_check_python.test_04_wrong_version_collection`, failed once and passed on re-run. It is a candidate for a tooling fix.
