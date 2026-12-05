# Recommendation System with Feature Store

Two-path feature platform: streaming and batch feature computation over one shared definition (no training-serving skew), an online store, an offline log with point-in-time joins, and a retrieve-rank-rerank inference path.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory feature store and inference path with deterministic fake models behind interfaces; no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 plus freshness limits on online reads, one per category (streaming 300 seconds, batch 86400 seconds by default); a stale value is served as missing; the offline log is unchanged |
| v3-optimized | `python/v3-optimized/` | Done: v1 plus a time-sorted index on the offline log so AS OF joins are a binary search with the same results as v1 for finite timestamps; in memory only; not combined with v2 freshness |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md), [COMPARISON.md](COMPARISON.md), [STRONG-ANSWER.md](STRONG-ANSWER.md).
