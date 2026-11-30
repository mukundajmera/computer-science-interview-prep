# 💪 Strong Answer: LLM Inference Serving Engine

Use this guide to structure a strong interview response.

## 1. Framing the Problem

> **Say:** "Serving large language models is fundamentally different from serving traditional microservices. The bottleneck is rarely compute; it's memory bandwidth. To maximize throughput and minimize latency, we have to solve two main problems: efficiently batching requests that have unpredictable output lengths, and managing the massive memory footprint of the KV cache to prevent fragmentation."

## 2. High-Level Architecture

> **Say:** "My architecture consists of an API Gateway for tokenization and routing, a central Scheduler that implements continuous batching, a KV Cache Block Manager to handle memory via PagedAttention, and a distributed pool of GPU workers executing the model using tensor parallelism."

## 3. Deep Dive: Continuous Batching

> **Say:** "I will use continuous batching, or iteration-level scheduling, instead of static batching. Because requests generate varying numbers of tokens, static batching wastes GPU cycles waiting for the longest request to finish. In my design, as soon as a request emits a stop token, it is evicted from the batch, and a new request from the waiting queue is inserted for the very next iteration. This keeps the batch size consistently high."

## 4. Deep Dive: PagedAttention for KV Cache

> **Say:** "To solve KV cache memory fragmentation, I will implement a mechanism similar to OS virtual memory, called PagedAttention. Instead of allocating contiguous memory blocks based on maximum sequence length, I'll divide VRAM into fixed-size blocks (e.g., 16 tokens). The Block Manager maintains a block table for each request. As a sequence grows, new physical blocks are allocated dynamically. This virtually eliminates internal and external fragmentation, allowing us to fit significantly more requests into VRAM."

## 5. Handling Pre-fill vs. Decode Latency Spikes

> **Say:** "A common issue is that a new request requires a compute-heavy pre-fill phase, which can stall the memory-bound decode iterations of active requests, causing spikes in Inter-Token Latency. To mitigate this, I will implement chunked pre-fill. If a prompt is 10,000 tokens long, the scheduler splits it into chunks of 512 tokens. Each iteration processes one chunk alongside the decode tokens for active requests, ensuring that streaming latency remains smooth and predictable."

## 6. Closing Summary

> **Say:** "In summary, this inference engine maximizes throughput via continuous batching, eliminates memory waste using PagedAttention, and guarantees smooth streaming via chunked pre-fill. For models exceeding a single GPU's capacity, I've integrated tensor parallelism across the worker pool, allowing us to serve multi-billion parameter models at scale."

## Facts to have on call

- The bottleneck claim: LLM serving is memory-bandwidth bound, not compute bound; decode iterations are the expensive part.
- Continuous batching: iteration-level scheduling; a request leaving the batch is replaced on the very next iteration.
- PagedAttention: fixed-size blocks (the example uses 16 tokens) with a per-request block table, eliminating internal and external fragmentation.
- Chunked pre-fill: long prompts split into chunks (the example uses 512 tokens) processed alongside decode tokens to keep inter-token latency smooth.
- Tensor parallelism for models exceeding one GPU.

## Trade-offs to name unprompted

| Choice | Benefit | Cost |
|---|---|---|
| Continuous batching over static | No GPU cycles wasted on the longest request | Scheduler complexity; preemption policy needed |
| PagedAttention block allocation | Near-zero fragmentation, higher batch density | Block-table indirection on every attention read |
| Chunked pre-fill | Smooth inter-token latency during long prompts | Pre-fill takes more wall-clock iterations |
| Tensor parallelism | Serves models too large for one GPU | Cross-GPU communication on every layer |

## Failure mode to volunteer

"The failure I would volunteer is prefill-decode interference: one 10k-token prompt can stall the decode stream for every other tenant in the batch, and it shows up as jitter, not as a clean error. That is exactly what chunked pre-fill addresses. The second is queueing behavior under overload: when the waiting queue grows, you need an explicit admission policy, or latency SLAs fail silently while throughput looks healthy."

## What not to claim

- Do not claim continuous batching removes queueing; it removes batch-slot waste, and overload still queues.
- Do not claim PagedAttention is free; the block table adds indirection, and the win is fragmentation, not raw speed.
- Do not claim tensor parallelism scales linearly; interconnect becomes the limit.

## Likely follow-up Q&A

- **Q: Why is decode memory-bound?** A: Each generated token reads the full KV cache and model weights but does little arithmetic per byte; bandwidth, not FLOPs, is the constraint.
- **Q: What happens when VRAM fills mid-decode?** A: The scheduler needs a preemption policy: swap a request's blocks to CPU or recompute later; name one and its cost.
- **Q: How do you handle a request with a huge prompt and tiny output?** A: Chunked pre-fill keeps its cost from stalling others; scheduling can also prioritize short-decode requests for latency.

## Structuring the 45 minutes

- 0-5 min: frame memory-bandwidth vs compute; state the two core problems (unpredictable output lengths, KV cache footprint).
- 5-15 min: architecture walk: gateway, scheduler, block manager, GPU worker pool.
- 15-30 min: the two deep dives: continuous batching, then PagedAttention with the OS virtual-memory analogy.
- 30-40 min: pre-fill/decode interference and chunked pre-fill; overload and admission policy.
- 40-45 min: closing summary and follow-up Q&A.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
