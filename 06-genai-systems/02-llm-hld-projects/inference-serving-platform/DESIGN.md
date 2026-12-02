# Design: LLM Inference Serving Platform

## 1. High-Level Architecture

The LLM inference serving platform is designed as a distributed system with a centralized control plane and a distributed data plane consisting of GPU workers.

```mermaid
graph TD
  Client --> API_Gateway
  API_Gateway --> Router
  Router --> Global_Queue
  Router --> Prefix_Cache_Manager
  Global_Queue --> Scheduler
  Scheduler --> GPU_Worker_Pool_1
  Scheduler --> GPU_Worker_Pool_2
  Prefix_Cache_Manager -.-> Router
```

### 1.1 API Gateway
The API Gateway acts as the entry point for all client requests. It handles authentication, authorization, rate limiting (Tenant Quotas), and request validation.

### 1.2 Model/Prefix-Aware Router
The router inspects the incoming prompt and determines the optimal GPU worker to handle the request. It maintains a distributed prefix tree (Radix Tree) of the KV cache state across all workers.
If a prompt shares a large prefix with an existing cached sequence, the router directs the request to the worker holding that cache, significantly reducing the Time-To-First-Token (TTFT).

### 1.3 Global Scheduler
The scheduler pulls requests from the global queue and assigns them to workers based on current load, KV cache availability, and queue priorities.

### 1.4 GPU Workers
Each GPU worker runs an inference engine (e.g., vLLM or TensorRT-LLM). It executes the continuous batching loop and manages its local KV cache using PagedAttention.

## 2. Core Components Deep Dive

### 2.1 Continuous-Batching Scheduler

Traditional batching waits for all sequences in a batch to finish before starting a new batch. This leads to massive GPU underutilization due to early-finishing sequences.
Continuous batching (or iteration-level scheduling) dynamically injects new requests into the batch as soon as a slot opens up, and evicts sequences as soon as they generate an EOS (End of Sequence) token.

```mermaid
sequenceDiagram
  participant Client
  participant Router
  participant Scheduler
  participant GPU_Worker
  Client->>Router: Submit Prompt
  Router->>Scheduler: Enqueue
  Scheduler->>GPU_Worker: Dispatch (Prefill Phase)
  loop Every Generation Step
    GPU_Worker->>GPU_Worker: Generate Next Token (Decode)
    GPU_Worker-->>Client: Stream Token
    alt Slot Available
      Scheduler->>GPU_Worker: Inject New Request
    end
  end
```

### 2.2 PagedAttention and KV Cache Management

Memory fragmentation is a huge problem in LLM serving. PagedAttention solves this by allocating memory in fixed-size blocks (pages), similar to an OS virtual memory subsystem.

```mermaid
graph LR
  Logical_KV_Cache --> Block_Table
  Block_Table --> Physical_GPU_Memory_Page_1
  Block_Table --> Physical_GPU_Memory_Page_2
  Block_Table --> Physical_GPU_Memory_Page_N
```

- Each block contains the K and V tensors for a fixed number of tokens (e.g., 16 tokens).
- Blocks are allocated on-demand, eliminating internal and external fragmentation.
- This allows sharing blocks between requests with common prefixes (Prefix Caching).

### 2.3 Autoscaling and Cold Starts

The autoscaler monitors the depth of the Global Queue and the average TTFT.
If TTFT exceeds the SLA (e.g., 500ms), it provisions new GPU instances.

**Cold Start Mitigation:**
Loading a 70B model weights from disk to GPU memory takes several minutes.
- We implement **Weight Pre-fetching**: Weights are cached on the host RAM or local NVMe drives of the compute nodes.
- We utilize **Safetensors** and memory mapping (`mmap`) to rapidly load weights directly into GPU memory, bypassing intermediate CPU buffers via PCIe DMA.

### 2.4 Tenant Quotas and Rate Limiting

The API Gateway enforces rate limits using a Token Bucket algorithm per tenant.
- **RPS Limit**: Maximum requests per second.
- **Token Limit**: Maximum tokens generated per minute.
The gateway queries a distributed Redis cluster to maintain token bucket states across multiple API gateway replicas.

### 2.5 Failure Modes and Resilience

If a GPU worker crashes (e.g., due to an unrecoverable CUDA error):
1. The orchestrator detects the missed heartbeat.
2. The orchestrator marks the worker as dead.
3. In-flight requests mapped to that worker are intercepted by the API gateway.
4. The API gateway issues a retry to the Global Queue.
5. The scheduler assigns the request to a healthy worker. The prefill phase must be re-run since the local KV cache is lost.

### 2.6 Model Canary Deployments

We use weighted routing rules in the API Gateway.
When `Model v2` is deployed:
1. 1% of traffic is routed to the new endpoints.
2. Metrics (TTFT, Inter-token latency, error rates, model outputs) are closely monitored.
3. If healthy, the weight is gradually increased (e.g., 10%, 50%, 100%).
4. The router maintains affinity, so an ongoing conversational session stays on the same model version to prevent context mismatch.

## 3. Advanced Optimizations

### 3.1 Disaggregated Prefill and Decode
The prefill phase is compute-bound, while the decode phase is memory bandwidth-bound.
We can separate the cluster into "Prefill Workers" and "Decode Workers".
Prefill workers process the prompt and compute the initial KV cache. They then transfer the KV tensors via a high-speed network (Infiniband) to the Decode workers.

### 3.2 Speculative Decoding
To speed up the decoding phase, a smaller "draft" model predicts the next N tokens quickly.
The large "target" model then evaluates these N tokens in a single forward pass.
If the target model agrees with the draft tokens, we accept them, effectively generating N tokens in the time of 1.

### 3.3 LoRA Adapters
To support thousands of personalized fine-tunes without deploying thousands of base models, we use Low-Rank Adaptation (LoRA).
The base model weights are loaded once in GPU memory.
When a request comes in, the specific LoRA weights for that tenant are dynamically loaded into a small segment of GPU memory and applied on the fly.


## Synthesized Operations Insights

The design's operational surface concentrates in four places:

- **Router**: export queue depth, routing decision latency, and prefix cache hit rate per tenant; these three metrics catch most saturation events before users notice.
- **Inference workers**: track KV block allocation failures and preemption counts. A rising preemption rate is the signal to raise the memory pool or shorten max sequence defaults, not to add replicas blindly.
- **Autoscaling**: weight pulls are the slow path, so node drains must wait for active sequences to finish while the load balancer shifts new requests away first.
- **Model registry**: every rollout needs a rollback path that keeps the previous weights resident until the new version completes its first full batch without elevated error rates.

## Diagrams

The diagrams are inline Mermaid blocks. This index lists them in document order:

- [High-level architecture](#1-high-level-architecture) - client to gateway, router, global queue and scheduler, with the prefix cache manager feeding the router and two GPU worker pools.
- [Continuous batching sequence](#21-continuous-batching-scheduler) - prompt submission, prefill dispatch and the per-step decode and streaming loop.
- [PagedAttention block mapping](#22-pagedattention-and-kv-cache-management) - the logical KV cache mapped through a block table to physical GPU memory pages.
