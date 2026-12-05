# Text-to-SQL Analytics Assistant

Natural-language analytics over a data warehouse: schema retrieval, semantic-layer mapping, guarded SQL generation, row-level security, sandboxed execution, self-correction, and caching.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory service with a deterministic fake generator behind an interface and SQLite as the warehouse stand-in; no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 plus row-level security that fails closed: the tenant is a bound parameter, an existing WHERE is wrapped in parentheses and the predicate goes before ORDER BY, GROUP BY and LIMIT; comments, placeholders, backtick or bracket quoting, UNION, subqueries and CTEs are refused. A small scanner, not a SQL parser, and not a security boundary for adversarial SQL |
| v3-optimized | `python/v3-optimized/` | Done: v1 plus a cache keyed on the tenant and a case and whitespace normalized question, bounded with least-recently-used eviction and hit and miss counts; not combined with v2 row-level security |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [INTERVIEW-QA.md](INTERVIEW-QA.md).
