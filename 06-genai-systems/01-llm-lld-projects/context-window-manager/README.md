# Context Window Manager

Dynamic assembly of prompt context within a token budget: priority-based eviction, soft-limit summarization triggers, and attention-aware reordering.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: O(1) budget checks via maintained counters, bucketed FIFO eviction without O(N^2) membership scans, memoized compile; v1 semantics unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
