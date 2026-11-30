# Interview Guide: LLM Inference Serving Platform

## 1. Interview Objectives
This guide helps interviewers evaluate a candidate's understanding of both distributed systems and the unique hardware/software bottlenecks involved in serving Large Language Models (LLMs). The candidate should demonstrate knowledge of memory management, networking, and scheduling.

## 2. Key Topics to Cover

### 2.1 Continuous Batching
- **Concept**: Can the candidate explain the difference between sequence-level batching and iteration-level batching?
- **Why it matters**: It solves the problem of early-finishing sequences holding up GPU resources.
- **Deep Dive**: Ask how the scheduler decides to evict a sequence or inject a new one.

### 2.2 KV Cache and PagedAttention
- **Concept**: Does the candidate understand what the KV cache is and why it consumes so much memory?
- **Why it matters**: It is the primary bottleneck for increasing batch size.
- **Deep Dive**: Ask them to explain PagedAttention. They should mention block tables, logical to physical mapping, and the elimination of memory fragmentation.

### 2.3 Prefix-Aware Routing
- **Concept**: How can we optimize for prompts that share large common prefixes (e.g., system prompts, few-shot examples)?
- **Why it matters**: It reduces the compute-heavy prefill phase.
- **Deep Dive**: How does the router know which node has the cache? They should mention a distributed metadata store or a Radix tree.

### 2.4 Parallelism Strategies
- **Concept**: Tensor Parallelism (TP) vs. Pipeline Parallelism (PP).
- **Deep Dive**: When would you use TP over PP? (Answer: TP reduces latency but requires high-bandwidth interconnects like NVLink. PP allows fitting larger models across nodes but introduces pipeline bubbles).

## 3. Scenario-Based Questions

### Scenario 1: Sudden Traffic Spike
**Question**: "Your platform experiences a 10x spike in traffic in one minute. Autoscaling takes 5 minutes to boot new nodes. How does your system handle this?"
**Expected Answer**:
- The API gateway will start rate-limiting (HTTP 429) based on tenant quotas.
- The global queue will buffer requests up to a maximum depth.
- The scheduler must prioritize based on SLAs (e.g., interactive chat over batch processing).
- Existing workers will maximize batch size, potentially degrading TTFT but maximizing overall throughput.

### Scenario 2: GPU Worker OOM
**Question**: "A GPU worker crashes with a CUDA Out of Memory error. How do you prevent this, and if it happens, how do you recover?"
**Expected Answer**:
- **Prevention**: Use strict KV cache limits (PagedAttention). The scheduler should never admit a request if there are no free blocks.
- **Recovery**: The orchestrator detects the failure, the API gateway intercepts the broken stream, and the request is retried on another node (prefill must be re-computed).

### Scenario 3: New Model Deployment
**Question**: "You need to roll out Llama-4 to replace Llama-3 with zero downtime. How do you do it?"
**Expected Answer**:
- Deploy a separate pool of workers running Llama-4.
- Use Canary routing at the API Gateway to route 1% of traffic.
- Monitor TTFT, error rates, and qualitative metrics.
- Gradually shift traffic. Ensure sticky sessions for ongoing chats.

## 4. Evaluation Rubric

| Area | Junior/Mid | Senior | Staff/Principal |
|---|---|---|---|
| **Batching** | Knows what it is | Explains continuous batching | Explains chunked prefill and disaggregation |
| **Memory** | Knows models are huge | Explains KV cache bottlenecks | Explains PagedAttention and Radix trees |
| **Scaling** | Mentions autoscaling | Discusses cold start mitigation | Designs pre-warmed pools and P2P weight loading |
| **Resilience** | Mentions retries | Designs stateful retries | Handles partial stream recovery gracefully |

## 5. Common Pitfalls
- **Ignoring Prefill vs. Decode**: Candidates who treat all token generation as the same step miss the fundamental difference between compute-bound (prefill) and memory-bound (decode) phases.
- **Over-relying on standard load balancers**: Standard round-robin load balancing destroys KV cache hit rates. Prefix-aware routing is essential.


## Synthesized Operations Insights

When the discussion turns to operations, strong candidates reason about the platform as a living system:

- They name the metrics that matter (queue depth, KV cache pressure, prefix cache hit rate) instead of generic 'monitoring'.
- They explain how they would diagnose a p99 latency regression: check batch composition and preemption counts before blaming model size.
- They treat capacity as a scheduling problem, discussing warm pools and weight pre-loading rather than answering every spike with more replicas.
- They bring up failure modes unprompted: a router that sends a tenant's requests to the wrong adapter version, or a node drain that kills in-flight sequences.
