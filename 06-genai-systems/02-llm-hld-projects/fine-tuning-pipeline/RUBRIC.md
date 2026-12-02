# ⚖️ Scoring Rubric: LoRA Fine-Tuning Pipeline

Use this rubric to score a candidate's design for a Fine-Tune-as-a-Service platform that trains and serves LoRA adapters. Each section is scored 1 to 5 and weighted as shown.

## 1. Requirements & Scope (10%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Treats the task as "run a training script". No mention of tenants, budgets, or what happens after training. |
| **Okay (3-4)** | Lists the lifecycle (data, train, evaluate, serve) and names multi-tenancy. Scope is stated but not bounded, for example full fine-tuning is left ambiguous. |
| **Strong (5)** | Scopes to LoRA adapters on a shared base model, states what is out of scope, and ties each requirement to a measurable target such as queue wait, resume time, or spend per job. |

## 2. Data Curation & Tenant Isolation (20%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Sends uploaded data straight to trainers. A single shared bucket and key for all tenants. |
| **Okay (3-4)** | Validates schema and filters obvious PII or toxic content. Separate prefixes per tenant but a shared encryption key. |
| **Strong (5)** | Validates every chunk before it reaches a trainer, deduplicates, and checks for overlap between train and evaluation splits. Uses per-tenant keys, encrypts in transit and at rest, and explains how trainers are isolated and wiped between jobs. |

## 3. Scheduling & Checkpointing (25%)

| Level | Description |
|---|---|
| **Weak (1-2)** | First-come-first-served on dedicated GPUs. A failure restarts the job from step zero. |
| **Okay (3-4)** | Priority queues and periodic checkpoints. Does not quantify how much work a failure can lose. |
| **Strong (5)** | Fair-share scheduling across tenants with priority and budget checks at admission. Sets a checkpoint interval from a stated loss tolerance, writes checkpoints asynchronously to object storage, and resumes on a different node after preemption. Discusses spot capacity and its trade-off. |

## 4. Evaluation Gating & Adapter Registry (25%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Publishes any adapter that finishes training. |
| **Okay (3-4)** | Runs an evaluation on a held-out set and blocks adapters below a threshold. |
| **Strong (5)** | Gates on task quality plus regression checks (general capability and safety) to catch forgetting. Stores adapters as immutable, versioned artifacts with lineage to data, config, and base model version. Reports gate failures to the tenant with a reason. |

## 5. Serving, Hot-Swap & Cost Accounting (20%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Merges every adapter into its own copy of the base model and restarts the server to deploy. |
| **Okay (3-4)** | Serves several adapters on one base model. Rollback is a redeploy. |
| **Strong (5)** | Loads adapters dynamically into a shared engine so a swap needs no restart, keeps the previous version warm for instant rollback on a quality regression, and meters GPU-hours per tenant from scheduler records, not wall-clock estimates. |

## Scoring Guide

| Total (weighted) | Interpretation |
|---|---|
| 4.5 to 5.0 | Staff-level. Reasoned trade-offs and quantified targets throughout. |
| 3.5 to 4.4 | Senior. Sound architecture, some areas stay qualitative. |
| 2.5 to 3.4 | Mid-level. Gets the pipeline shape but misses isolation, gating, or failure handling. |
| Below 2.5 | Needs more preparation on ML platform fundamentals. |
