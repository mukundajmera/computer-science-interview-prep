# Approach: LLM Inference Serving Platform

## 1. Architectural Philosophy
Designing a high-throughput, low-latency LLM serving platform requires treating the system as a specialized high-performance computing (HPC) cluster managed by a cloud-native orchestration layer. The approach bridges the gap between hardware-level memory management and distributed systems architecture.

## 2. Decision Matrix

### 2.1 Batching Strategy
- **Naive Sequence Batching**: Wait for all sequences to finish. Pros: Simple. Cons: Terrible GPU utilization.
- **Continuous Batching (Iteration-level)**: Pros: Maximizes throughput by eliminating padding and idle time. Cons: Complex scheduler logic.
**Decision**: Continuous Batching is mandatory for a production system to ensure cost-efficiency.

### 2.2 KV Cache Management
- **Pre-allocation**: Allocate maximum possible context length per request. Pros: No OOM during generation. Cons: Wastes massive amounts of memory, limits batch size.
- **PagedAttention**: Allocate memory in small blocks dynamically. Pros: Zero fragmentation, allows prefix sharing. Cons: Complex memory manager.
**Decision**: PagedAttention is selected. It increases effective batch size by 2-4x.

### 2.3 Interconnect and Parallelism
- **Pipeline Parallelism (PP)**: Split model layers across GPUs. Pros: Good for very large models. Cons: Introduces pipeline bubble time.
- **Tensor Parallelism (TP)**: Split matrix multiplications across GPUs. Pros: Reduces latency for single token generation. Cons: High communication overhead.
**Decision**: We use TP within a single node (using NVLink) to minimize TTFT, and PP across nodes if the model exceeds the memory of a single node.

```mermaid
graph TD
  Node1_GPU1 -- NVLink --> Node1_GPU2
  Node1_GPU2 -- NVLink --> Node1_GPU3
  Node1_GPU3 -- NVLink --> Node1_GPU4
  Node1_GPU4 -- Infiniband --> Node2_GPU1
```

## 3. Deep Dive: Model/Prefix-Aware Routing
To implement prefix-aware routing:
1. The client sends a prompt.
2. The router hashes the prompt at various token boundaries to identify prefixes.
3. It consults a distributed Radix Tree (stored in memory or Redis) that maps prefixes to worker nodes.
4. If Node A holds the KV cache for the first 1000 tokens of a 1200-token prompt, the request is routed to Node A.
5. Node A only needs to run the prefill phase for the remaining 200 tokens.

## 4. Deep Dive: Handling Autoscaling and Cold Starts
Autoscaling GPU instances is notoriously slow due to hardware initialization and massive container image sizes (often >50GB).
**Approach**:
- **Pre-warmed Node Pools**: Keep a small buffer of empty VM instances running.
- **P2P Image Distribution**: Use a BitTorrent-like protocol (e.g., Dragonfly) to distribute container images across the cluster rapidly.
- **Storage Tiering**: Store model weights on local NVMe SSDs instead of pulling from object storage (S3) on every boot.

## 5. Security and Tenant Isolation
In a multi-tenant environment, tenant isolation is critical.
- **Logical Isolation**: A strict mapping of `tenant_id` to rate limiters and billing systems.
- **Prompt Injection Filters**: An asynchronous safety filter runs in parallel to the prefill phase. If it detects malicious intent, the generation is halted immediately.

## 6. Telemetry and Observability
We must track metrics at high resolution:
- **System Metrics**: GPU SM utilization, GPU Memory usage, NVLink bandwidth.
- **Application Metrics**: TTFT, Time Between Tokens (TBT), Throughput (tokens/sec), Queue Wait Time.
- **Tracing**: Distributed tracing via OpenTelemetry to track a request from API Gateway -> Router -> Scheduler -> Worker.

## 7. Future Proofing
The LLM ecosystem evolves rapidly. The platform is designed to be model-agnostic.
By abstracting the inference engine behind a standard gRPC API, we can swap out the backend (e.g., moving from vLLM to TensorRT-LLM) without impacting the control plane or clients.
Support for Multimodal models (Vision-Language) is planned by extending the prefill phase to process image embeddings alongside text tokens.


## Synthesized Operations Insights

Operating this platform day to day comes down to watching a small set of signals and knowing what to do when each one moves:

- **Queue depth at the router** is the earliest saturation warning. A queue that grows faster than the continuous batcher drains it means capacity, not latency tuning, is the fix.
- **KV cache utilization** decides real batch size. When free blocks run low, preempt the lowest-priority sequence and recompute its prefix later rather than rejecting new requests outright.
- **Prefix cache hit rate** tells you whether the model-aware router is doing its job. A falling hit rate usually means traffic shifted to new tenants or prompt shapes, so revisit the routing weights before adding GPUs.
- **Cold start latency** is dominated by weight loading, so keep a warm pool sized to the p99 scale-out event, not the average, and pre-pull the most requested base models onto standby nodes.
- **Per-tenant token throughput** guards the multi-tenant SLO: one tenant's batch job should degrade its own priority class before it touches shared latency.
