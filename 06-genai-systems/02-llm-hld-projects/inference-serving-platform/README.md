# LLM Inference Serving Platform

Multi-tenant LLM serving: API gateway quotas, model/prefix-aware routing with canary weights, continuous batching, paged KV cache with prefix sharing, and worker-failure retries.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory platform with a deterministic fake model engine behind an interface; no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 platform with request priorities; waiting requests enter free batch slots lowest priority number first, arrival order within a priority; no aging, so urgent traffic can starve low priority; fake engine only |
| v3-optimized | `python/v3-optimized/` | Done: v1 platform plus a queue-depth autoscaler that adds one worker per evaluation when requests per live worker exceed a threshold; no scale-in, no cooldown, not combined with v2 priorities; fake engine only |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [INTERVIEW-GUIDE.md](INTERVIEW-GUIDE.md).
