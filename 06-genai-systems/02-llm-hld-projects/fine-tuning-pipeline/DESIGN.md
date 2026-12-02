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

## INTERVIEW-GUIDE
The following is an interview guide for the candidate.

### Deep Dive: Adapter Hot-Swapping
When the candidate discusses hot-swapping, look for their understanding of base model memory sharing. Since LoRA adapters are small (e.g., 10-50MB), multiple adapters can reside in VRAM simultaneously while sharing a single base model instance.
- Question: How do you route inference requests to the correct adapter?
- Expected Answer: Using custom routing headers and injecting the LoRA weights at inference time, potentially using batched inference engines like vLLM.

## 📊 Diagrams

- [Architecture diagram](./diagrams/architecture.mmd) - shows the tenant request path through the gateway and control plane into data curation, scheduled LoRA training with checkpoints, evaluation gates, the versioned adapter registry, multi-tenant serving and rollback.
