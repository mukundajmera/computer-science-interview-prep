# Speculative Decoding Cache

Speculative (assisted) decoding with draft-model token proposals verified against target-model probabilities, KV-cache rollback on rejection and per-sequence acceptance accounting.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: batched verification (one target-model evaluation for many sequences instead of one per call, same acceptance semantics) and a bounded LRU sequence table with `close_sequence`; v2 results unchanged for identical inputs |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
