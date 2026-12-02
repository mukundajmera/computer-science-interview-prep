# ⚖️ Scoring Rubric: LLM Inference Serving Platform

Use this rubric to score a design for a multi-tenant platform that serves LLMs across interactive, coding, batch, and agent workloads. This focuses on the platform around the engine: routing, scaling, quotas, and rollout. A single-engine design is scored in the [LLM inference serving engine rubric](../llm-inference-serving-engine/RUBRIC.md).

## 1. Requirements & Capacity Estimation (15%)

| Level | Description |
|---|---|
| **Weak (1-2)** | No latency targets. Treats GPUs as interchangeable web servers. |
| **Okay (3-4)** | States time-to-first-token and inter-token targets. Gives a rough fleet size without showing the arithmetic. |
| **Strong (5)** | Separates workload classes (interactive, coding, batch, agent) with different SLOs. Sizes weights and KV cache per GPU, derives tokens per second per GPU, and converts a request rate into a fleet size and unit economics per million tokens. |

## 2. Routing & Scheduling (25%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Round-robin across workers. |
| **Okay (3-4)** | Least-loaded routing and continuous batching on the workers. |
| **Strong (5)** | Routes by model and by prompt prefix to raise cache hit rates, with a load-aware fallback so hot prefixes do not overload one node. Uses priority classes so batch traffic never starves interactive requests. |

## 3. Autoscaling & Cold Starts (20%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Scales on CPU. Ignores that a new GPU node can take minutes to serve. |
| **Okay (3-4)** | Scales on queue depth. Mentions pre-pulled images or warm pools. |
| **Strong (5)** | Scales on queue depth and utilization with a lead time that accounts for image pull and weight loading. Quantifies cold start, uses warm capacity or fast weight loading to hide it, and states the cost of that headroom. |

## 4. Multi-Tenancy & Quotas (15%)

| Level | Description |
|---|---|
| **Weak (1-2)** | One shared pool, no limits. |
| **Okay (3-4)** | Per-tenant request-rate limits. |
| **Strong (5)** | Limits both requests and tokens, with budgets for in-flight tokens as well as per-second rates. Isolates noisy tenants at the scheduler and guarantees no prompt or cache data crosses tenants. |

## 5. Failure Handling & Safe Rollout (25%)

| Level | Description |
|---|---|
| **Weak (1-2)** | Drops in-flight requests when a worker fails. Deploys new weights everywhere at once. |
| **Okay (3-4)** | Retries failed requests. Rolls out by percentage. |
| **Strong (5)** | Requeues interrupted requests safely, handles streaming responses that already sent tokens, and drains workers before shutdown. Canaries new weights on a small traffic slice with automatic rollback on latency or quality regression, and respects per-tenant version pinning. |

## Scoring Guide

| Total (weighted) | Interpretation |
|---|---|
| 4.5 to 5.0 | Staff-level. Quantified, with explicit trade-offs and failure modes. |
| 3.5 to 4.4 | Senior. Sound design, some parts stay qualitative. |
| 2.5 to 3.4 | Mid-level. Understands batching but not the platform concerns. |
| Below 2.5 | Needs more preparation on GPU serving fundamentals. |
