# Recommendation System with Feature Store

Two-path feature platform: streaming and batch feature computation over one shared definition (no training-serving skew), an online store, an offline log with point-in-time joins, and a retrieve-rank-rerank inference path.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory feature store and inference path with deterministic fake models behind interfaces; no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md), [COMPARISON.md](COMPARISON.md), [STRONG-ANSWER.md](STRONG-ANSWER.md).
