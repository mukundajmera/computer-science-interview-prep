# LoRA Fine-Tuning Pipeline: Problem Statement

<!-- register -->

## 1. Problem Statement

Design a Fine-Tune-as-a-Service platform for Large Language Models (LLMs), focusing specifically on Parameter-Efficient Fine-Tuning (PEFT) using Low-Rank Adaptation (LoRA). The platform must handle data curation, job scheduling, distributed checkpointing, evaluation gating, adapter registry, hot-swapping, and robust tenant isolation with precise GPU-hour costing.

### Detailed Constraints
The system must ensure that data curation constraints are strictly adhered to. This involves validating the input datasets, ensuring that toxic or PII-laden data is filtered out before it hits the trainer nodes. In multi-tenant environments, each dataset must be encrypted at rest and in transit, using isolated encryption keys.
- Constraint 1: Data validation for every ingested chunk.
- Constraint 2: LoRA rank configuration and alpha scaling parameter checks.
- Constraint 3: Scheduler queues and priority levels.

## Functional Requirements

1. **Data curation**: Validate every ingested dataset chunk and filter toxic or personal data before it reaches a trainer.
2. **Job submission**: Check the LoRA rank, the alpha scale and the tenant's cost budget before a job is accepted.
3. **Scheduling**: Queue jobs by priority and allocate GPUs fairly across tenants.
4. **Checkpointing**: Save periodic snapshots so a failed job resumes instead of restarting.
5. **Evaluation gates**: Run an evaluation after training and reject adapters that fail it, with a notice to the tenant.
6. **Adapter registry**: Store each passing adapter as a versioned artifact.
7. **Hot-swap and rollback**: Serve many adapters on one base model, switch versions without a restart, and restore the prior version on a quality regression.
8. **Isolation and costing**: Keep each tenant's data and keys separate, and report GPU-hours per tenant.

### Example Scenarios

1. **Rejected at the gate:** a tenant's adapter finishes training but scores below the evaluation threshold; the pipeline refuses registration, notifies the tenant, and serving continues on the prior version.
2. **Resume after failure:** a trainer node dies mid-job; the scheduler requeues the job and it resumes from the last checkpoint rather than restarting, so the tenant loses at most one checkpoint interval of GPU time.
3. **Hot rollback:** a newly swapped adapter regresses answer quality in production; the platform switches traffic back to the previous version without restarting the base model.

## Out of Scope

- Full fine-tuning and pre-training of the base model. This platform trains LoRA adapters only.
- Building the base inference engine. The design assumes a batched multi-adapter engine such as vLLM.
- Labeling tools and data collection. Tenants bring their own datasets.
- Payment collection. The platform produces GPU-hour cost data only.
