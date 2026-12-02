# 🚨 Common Pitfalls: LoRA Fine-Tuning Pipeline

Candidates designing a Fine-Tune-as-a-Service platform tend to treat training as the whole problem. The failures below come from the surrounding system.

## 1. Training on Unvalidated Tenant Data

**The Pitfall:** Uploaded files go straight to the trainer.
**Why it fails:** Malformed rows crash a long job late. Personal data and toxic text end up baked into an adapter that is then served to other users. Duplicated rows and overlap between train and evaluation splits inflate evaluation scores.
**The Fix:** Validate every chunk at ingest, filter personal and unsafe content, deduplicate, and verify the train and evaluation splits do not overlap before a job is admitted.

## 2. Checkpointing Only at the End

**The Pitfall:** A job saves its adapter once, when training completes.
**Why it fails:** A multi-hour job on preemptible GPUs will be interrupted. Without intermediate checkpoints every interruption costs the full run, and GPU-hours are billed for work that is thrown away.
**The Fix:** Checkpoint every N steps, with N chosen from the amount of work you accept losing. Resume from the latest checkpoint on any node.

## 3. Blocking the Trainer on Checkpoint Writes

**The Pitfall:** Writing a checkpoint synchronously to remote storage.
**Why it fails:** The GPU idles during the write. For small LoRA state this is minor, but optimizer state and sharded checkpoints are much larger, and frequent writes can cut utilization noticeably.
**The Fix:** Snapshot to local fast storage, then upload asynchronously. Keep only the most recent few checkpoints and delete the rest.

## 4. An Evaluation Gate That Only Measures the Target Task

**The Pitfall:** Accepting an adapter because it improves the tenant's task metric.
**Why it fails:** Fine-tuning can degrade general ability or remove safety behavior. An adapter that wins on the tenant's task can still be unsafe or broadly worse.
**The Fix:** Gate on the task metric plus a fixed regression suite for general capability and safety. Fail closed, and tell the tenant which check failed.

## 5. Merging Every Adapter into a Full Model Copy

**The Pitfall:** Producing and deploying a full set of merged weights per tenant.
**Why it fails:** Each tenant then needs its own copy of the base model in GPU memory. Capacity scales with tenants instead of with traffic, and a deploy means a restart.
**The Fix:** Keep the base model shared and load small adapters dynamically, so one engine serves many tenants and a swap takes effect without a restart.

## 6. Rollback as a Redeploy

**The Pitfall:** Treating a bad adapter as an incident that needs a new release.
**Why it fails:** Recovery time is measured in minutes while users are affected.
**The Fix:** Version adapters immutably, keep the previous version loaded, and switch the active pointer back when a quality signal regresses.

## 7. Costing by Wall-Clock Time

**The Pitfall:** Billing a tenant for the elapsed time of a job.
**Why it fails:** Queue wait, failed attempts, and idle GPUs get charged inconsistently, which causes disputes and hides real cost.
**The Fix:** Meter GPU-hours from scheduler allocation records per job and per tenant, including retries, and enforce budgets at admission rather than after the fact.

## 8. One Shared Key and Bucket for All Tenants

**The Pitfall:** Isolation by naming convention only.
**Why it fails:** A single bug or misconfigured policy exposes every tenant's data.
**The Fix:** Use per-tenant encryption keys and access policies, mount data only on the nodes running that tenant's job, and wipe local storage between jobs.
