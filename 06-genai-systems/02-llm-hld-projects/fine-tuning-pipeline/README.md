# LoRA Fine-Tuning Pipeline

Multi-tenant LoRA fine-tuning control plane: data curation, FIFO scheduling, checkpointing, eval gates, adapter registry with hot-swap and rollback, GPU-hour costing.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake backends behind stage interfaces (training backend, eval harness); no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md).
