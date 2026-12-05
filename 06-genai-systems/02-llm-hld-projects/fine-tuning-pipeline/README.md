# LoRA Fine-Tuning Pipeline

Multi-tenant LoRA fine-tuning control plane: data curation, FIFO scheduling, checkpointing, eval gates, adapter registry with hot-swap and rollback, GPU-hour costing.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake backends behind stage interfaces (training backend, eval harness); no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 pipeline that retries a trainer node loss and resumes from the step after the last checkpoint instead of restarting at step 0; fake backends only |
| v3-optimized | `python/v3-optimized/` | Done: v1 pipeline with a round-robin scheduler across tenants instead of global FIFO, so one tenant's backlog does not starve the others; not combined with v2 resume; fake backends only |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md).
