# AI Safety Guardrails

Multistage input/output content blocking for LLM applications: PII redaction, prompt-injection detection, toxicity and hallucination stubs, orchestrated as a pre/post pipeline.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done |
| v2-extended | `python/v2-extended/` | Done |
| v3-optimized | `python/v3-optimized/` | Done: bounded LRU result caching per guardrail stage with hit/evaluation/eviction telemetry; v1 pipeline semantics unchanged |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
