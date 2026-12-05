# LLM Evaluation & Benchmark Platform

Versioned golden test sets with tenant privacy, LLM-as-a-Judge with bias mitigation, RAG triad evaluators, an ELO tournament leaderboard, and CI/CD quality gates.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory platform with a deterministic fake judge behind an interface; no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 platform plus a judge calibrator that accepts a judge only when its pass/fail calls agree with human labels at or above a threshold (default 0.8); a small labelled set is a gate, not proof; fake judge only |
| v3-optimized | `python/v3-optimized/` | Done: v1 platform plus a metered judge that charges a flat fee per call, refuses calls past a budget and feeds the cost to the quality gate; not combined with v2 calibration; fake judge only |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md), [COMPARISON.md](COMPARISON.md), [STRONG-ANSWER.md](STRONG-ANSWER.md).
