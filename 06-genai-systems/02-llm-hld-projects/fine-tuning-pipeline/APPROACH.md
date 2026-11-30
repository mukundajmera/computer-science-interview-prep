# Approach for LoRA Fine-Tuning Pipeline

## Introduction
The approach to designing a LoRA Fine-Tune-as-a-Service platform involves separating the control plane from the data plane. The control plane handles API requests, job scheduling, and metadata management, while the data plane comprises the actual GPU nodes executing the training loops.

### Design Considerations: Scheduler and Checkpointing
The scheduler must evaluate GPU availability across different zones. If a preemptible instance is terminated mid-training, the checkpointing mechanism must ensure recovery from the last saved state (e.g., every N steps).
- Trade-off A: Synchronous vs Asynchronous Checkpointing.
- Trade-off B: S3 vs EFS for checkpoint storage.
- Trade-off C: Batching LoRA adapter weights vs continuous streaming.
