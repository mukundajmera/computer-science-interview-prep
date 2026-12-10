# Instinct handoff (2026-12-10)

The 116-task pack is already done on `main`. Only the held-unit pack below is left to run.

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

## What is still open: held-unit pack (5 tasks, owner approved 2026-12-10)

`api-gateway-middleware` and `circuit-breaker-engine` have only v1. They now have tasks for v2 and v3 (the checker counts v2 and v3 as the missing tracks). Run them in this order, one PR at a time, a human merges each before the next:

| Order | Task | What |
|---:|---|---|
| 1 | [IT-116](tasks/IT-116-held-api-gateway-middleware-v2.md) | api-gateway-middleware v2 (route-scoped ordered filters) and PITFALLS.md deepened past 400 words |
| 2 | [IT-117](tasks/IT-117-held-api-gateway-middleware-v3.md) | api-gateway-middleware v3 (bounded TTL response cache filter) |
| 3 | [IT-118](tasks/IT-118-held-circuit-breaker-engine-v2.md) | circuit-breaker-engine v2 (backoff with jitter, fallback chain) |
| 4 | [IT-119](tasks/IT-119-held-circuit-breaker-engine-v3.md) | circuit-breaker-engine v3 (bulkhead and named registry with listeners) |
| 5 | [IT-120](tasks/IT-120-held-lower-baseline.md) | lower the version-tracks CI ceiling from 8 to 0 |

Instruction to give Instinct for each step: update local `main` first, then open `docs/backlog/instinct-tasks/INSTINCT-HANDOFF.md` and the task file for that step, branch from `main`, do exactly what the task says in its allowed files, run every check, paste real output in the PR body, open one PR, stop.

Each task file is self-contained (allowed files, input, steps, checks). Give Instinct one task file at a time, not the whole folder. The older 116-task files in `tasks/` stay as a record; do not run them.

## If a future pack is needed

Rules that worked (from RUNBOOK.md): one task at a time, one PR each, a human merges before the next, every list re-read from live checker output, checker output wins over any list in a task file. The original 116 task files stay in `tasks/` as a record.
