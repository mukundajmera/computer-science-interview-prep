# LLM Inference Serving Platform

Multi-tenant LLM serving: API gateway quotas, model/prefix-aware routing with canary weights, continuous batching, paged KV cache with prefix sharing, and worker-failure retries.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory platform with a deterministic fake model engine behind an interface; no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [INTERVIEW-GUIDE.md](INTERVIEW-GUIDE.md).
