# Problem Statement: LLM Inference Serving Platform

## 1. Problem Statement
Design an LLM inference serving platform. It should support model/prefix-aware routing, continuous-batching scheduler, autoscaling with cold starts, tenant quotas, failure modes, and model canary deployments. 
The system aims to provide a robust, scalable, and highly available service for serving Large Language Models (LLMs) to a multitude of clients, ranging from interactive chatbots to bulk background processing jobs.

## 2. Core Use Cases

### 2.1 Interactive Chatbots
Users expect sub-second time-to-first-token (TTFT) and human-reading speed generation (e.g., 20-30 tokens/second). 
The platform must support long contexts, as users might paste large documents into the chat before asking questions.
A high TTFT degrades the user experience significantly.
We need to support multiple active sessions per tenant without cross-tenant data leakage.
The chatbot relies heavily on conversational history, meaning the prefix of the prompt remains largely the same across turns. This makes prefix-aware routing highly beneficial to maximize KV cache hit rates.

### 2.2 Coding Assistants
Developers using in-IDE AI assistants need extremely low latency for auto-completion (typically < 300ms total turnaround).
These prompts often contain large chunks of the current file or project context.
Fill-in-the-middle (FIM) models are typically used here.
The workload is bursty and highly concurrent.
Autoscaling needs to be highly responsive to handle sudden spikes during peak working hours across different timezones.

### 2.3 Batch Processing
Enterprise clients often need to process large volumes of data offline, such as summarizing thousands of customer support tickets or extracting structured data from unstructured documents.
For these workloads, overall throughput (tokens per second across the system) is more important than TTFT.
The platform should allow configuring queues with different priorities, so batch processing does not starve interactive workloads.

### 2.4 Agentic Workflows
LLM agents might iteratively query the model to plan, execute tools, and reflect on the outcome.
This requires maintaining context over multiple chained calls.
Prompt lengths can grow rapidly, necessitating efficient KV cache management like PagedAttention to prevent Out-Of-Memory (OOM) errors.

## 3. Functional Requirements

Each item below says what the platform must do, so a test can check it.

1. **Prefix-Aware Routing**: The system must route requests with shared prefixes to the same worker node to leverage cached Key-Value (KV) tensors.
2. **Continuous Batching**: The scheduler must batch requests at the iteration (token) level rather than the sequence level to maximize GPU utilization.
3. **Autoscaling & Cold Starts**: The platform must dynamically provision or deprovision GPU nodes based on queue depth and utilization metrics. It should mitigate the latency of loading model weights during cold starts.
4. **Tenant Quotas**: The system must enforce rate limits and quotas per tenant to ensure fair usage of the shared GPU pool.
5. **Failure Modes**: The system must gracefully handle worker failures by requeuing requests and maintaining high availability.
6. **Model Canary Deployments**: The platform must support rolling out new model versions or weights to a small percentage of traffic for validation before a full release.

## 4. Non-Functional Requirements

These are the targets the platform is measured against.

- **Low Latency**: P99 TTFT should be under 500ms for interactive workloads. P99 inter-token latency should be under 50ms.
- **High Throughput**: The system should maximize the number of tokens generated per second per GPU to minimize costs.
- **High Availability**: The platform should achieve 99.99% uptime.
- **Scalability**: The architecture must scale horizontally to handle thousands of concurrent requests.
- **Cost Efficiency**: Optimize GPU SM occupancy and memory utilization to lower the cost per generated token.

## Out of Scope

- Training, fine-tuning or evaluating models. The platform serves weights it is given.
- Writing GPU kernels or a new inference engine. Workers run an existing engine such as vLLM or TensorRT-LLM.
- Prompt design, retrieval and application logic that sit above the API.
- Invoicing and payment. The platform enforces quotas and logs usage, and billing consumes that data.

## 5. Capacity Estimation

### 5.1 GPU Capacity and Cost-per-1M-token Math

To accurately provision the platform, we must estimate the GPU memory and compute requirements.

| Metric | Estimate | Notes |
|---|---|---|
| Model Parameters | 70B | E.g., Llama-3 70B |
| Quantization | FP8 (1 byte/param) | Using 8-bit precision |
| Weight Memory | ~70 GB | Bare minimum to load weights |
| KV Cache Memory | ~60 GB | Leaving room for context |
| Total GPU RAM | 160 GB (2x 80GB A100) | Requires Tensor Parallelism |
| Throughput per GPU | ~50-100 tokens/s | Highly dependent on batch size |
| Cost per GPU/hr | ~$3.00 | Cloud provider pricing |
| Cost per 1M tokens | ~$0.10 - $0.20 | Depends on utilization |

### 5.2 Memory Breakdown
For a 70B model with a 8192 context window:
- **Weights**: 70 GB (FP8)
- **KV Cache per token**: 
  - Layers = 80
  - Heads = 64
  - Dim per head = 128
  - Size per token = 2 (K, V) * 80 * 64 * 128 * 2 (FP16 bytes) = 2.6 MB / token.
  - A sequence of 8192 tokens takes ~21 GB of KV cache.
  - This severely limits the batch size if not managed efficiently.

### 5.3 Throughput and Latency Targets
- To achieve 50ms inter-token latency, the forward pass must complete in < 50ms.
- With Tensor Parallelism (TP=2) across NVLink, communication overhead is minimized.
- Total concurrent users: 10,000 at peak.
- Expected RPS: 1,000 queries per second.
- We will need a fleet of hundreds of GPUs, necessitating a robust autoscaler.

## 6. System Constraints and Bottlenecks
- **Memory Bandwidth**: LLM inference is largely memory bandwidth bound during the decoding phase. The arithmetic intensity (FLOPs / byte read) is very low for batch size 1. This makes continuous batching crucial to increase arithmetic intensity.
- **Compute Bound**: During the prefill phase, the matrix multiplications are large, making it compute-bound. Decoupling prefill and decode workers can optimize this.
- **Network IO**: Tensor Parallelism requires high-bandwidth, low-latency interconnects (e.g., NVLink or Infiniband).

## 7. Security and Compliance
- **Data Privacy**: The system must not leak prompt data between tenants. Tenant isolation at the routing layer is critical.
- **Auditing**: All requests and generated tokens must be logged (anonymized if needed) for compliance and abuse detection.

<!-- Register in README tables. -->
<!-- Register in GAP-LIST. -->


## Synthesized Operations Insights

The operational constraints below follow directly from the problem's scale and shape:

- Latency SLOs must hold during traffic bursts, which makes request admission and scheduling part of the core problem, not an afterthought.
- GPU memory is the binding resource: the KV cache for long contexts competes with the weights themselves, so the design must state what gets evicted or preempted under pressure.
- Multi-tenancy turns noisy neighbors into a correctness concern for SLOs, requiring isolation at the scheduler, not just at billing.
- Model updates ship constantly, so the platform must absorb version rollouts without dropping in-flight requests or violating per-tenant pinning.
