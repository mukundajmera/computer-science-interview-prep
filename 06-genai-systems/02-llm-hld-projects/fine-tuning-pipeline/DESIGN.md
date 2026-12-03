# LoRA Fine-Tuning Pipeline Design

## 1. 📝 Requirements Clarification
### Functional Requirements
- Data Curation
- Scheduler
- Checkpointing
- Eval Gates
- Registry
- Adapter Hot-Swap
- Rollback
- GPU-hour costing
- Isolation

### Diagram 1: Architecture

- [Architecture Diagram](./diagrams/architecture.mmd)
```mermaid
flowchart TD
    A[API Gateway] --> B[Control Plane]
    B --> C[Scheduler]
    C --> D[Training Cluster]
```

### Diagram 2: Data Flow
```mermaid
flowchart LR
    A[Raw Data] --> B[Curator]
    B --> C[Tokenization]
    C --> D[Trainer]
```

### Diagram 3: State Machine
```mermaid
stateDiagram-v2
    [*] --> Queued
    Queued --> Training
    Training --> Evaluating
    Evaluating --> Registered
```

### Component Responsibilities

- **Control Plane:** owns the job lifecycle (Queued -> Training -> Evaluating -> Registered, per the state machine) and enforces tenant budgets at admission.
- **Scheduler:** queues by priority and binds jobs to GPUs; per-tenant fair sharing keeps one tenant's backlog from starving the others.
- **Trainer nodes:** run LoRA optimization and write periodic checkpoints, so a node failure resumes from the last snapshot instead of restarting.
- **Eval Gate:** blocks registration of adapters that fail evaluation and notifies the tenant.
- **Registry:** stores versioned adapter artifacts; serving hot-swaps versions without restarting the base model, and rollback restores the prior version.

### Worked Numbers

LoRA's size advantage drives the serving design: a 10-50 MB adapter against a multi-GB base model means one GPU can hold many adapters in VRAM while sharing a single base model copy. With 50 MB adapters and about 10 GB of spare VRAM, roughly 200 adapters fit per GPU (10,240 MB / 50 MB = 204), so adapter capacity is rarely the binding constraint; base-model memory and compute are.

### Scaling and Failure Handling

- Training scales by adding trainer nodes; the scheduler is the control point, so it must stay tenant-aware as the fleet grows.
- Checkpoint frequency trades GPU time against lost progress: hourly snapshots bound the lost work to one hour of training per failure.
- A failed eval gate never reaches the registry, so serving only ever sees passing versions.

## INTERVIEW-GUIDE
The following is an interview guide for the candidate.

### Deep Dive: Adapter Hot-Swapping
When the candidate discusses hot-swapping, look for their understanding of base model memory sharing. Since LoRA adapters are small (e.g., 10-50MB), multiple adapters can reside in VRAM simultaneously while sharing a single base model instance.
- Question: How do you route inference requests to the correct adapter?
- Expected Answer: Using custom routing headers and injecting the LoRA weights at inference time, potentially using batched inference engines like vLLM.

## 📊 Diagrams

- [Architecture diagram](./diagrams/architecture.mmd) - shows the tenant request path through the gateway and control plane into data curation, scheduled LoRA training with checkpoints, evaluation gates, the versioned adapter registry, multi-tenant serving and rollback.
