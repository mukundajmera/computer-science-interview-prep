# Text-to-SQL Analytics Assistant

Natural-language analytics over a data warehouse: schema retrieval, semantic-layer mapping, guarded SQL generation, row-level security, sandboxed execution, self-correction, and caching.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory service with a deterministic fake generator behind an interface and SQLite as the warehouse stand-in; no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [INTERVIEW-QA.md](INTERVIEW-QA.md).
