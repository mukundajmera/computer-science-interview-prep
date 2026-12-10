# Instinct handoff (2026-12-10): nothing left to run from the 116-task pack

Verified on `main` after the PR that adds this file. The checkers the 116 tasks were written against now read:

| Checker | Live result | Pack target |
|---|---|---|
| `check_doc_headings.py` | 0 with gaps | 0 |
| `check_doc_depth.py` | 1 thin (`02-lld-projects/api-gateway-middleware/PITFALLS.md`, held) | 1 |
| `check_doc_duplication.py` | 0 repeated paragraphs | 0 |
| `check_version_tracks.py` | 8 findings (4 each for the two held units) | 8 |
| `check_unit_structure.py`, `check_diagram_presence.py`, `check_code_fences.py`, `check_quiz_flashcard_format.py`, `check_coding_problem_report.py` | 0 | 0 |
| CI ceiling for version tracks in `repo-smoke.yml` | 8 | 8 (the IT-900 goal) |

So IT-001 to IT-115 and IT-900 are done in effect. Do not paste the task files into Instinct: their finding lists describe a `main` that no longer exists, and running them would only add padding.

## What is still open

1. `02-lld-projects/api-gateway-middleware` and `02-lld-projects/circuit-breaker-engine` miss v2 and v3 tracks (8 findings), and `api-gateway-middleware/PITFALLS.md` has 303 words (floor 400). Held for an owner decision: they overlap the finished `api-gateway` and `circuit-breaker` units. If you want them built, say so and a new task pack is written from live checker output.
2. Nothing else. The older `gemini-prompts` backlog (AT-081 and later) is a separate list and was not re-verified here.

## If a future pack is needed

Rules that worked (from RUNBOOK.md): one task at a time, one PR each, a human merges before the next, every list re-read from live checker output, checker output wins over any list in a task file. The original 116 task files stay in `tasks/` as a record.
