# 🚨 Common Pitfalls: LLM Inference Serving Platform

These pitfalls are about the fleet and control plane. For engine internals such as KV cache blocks and iteration-level batching, see the [serving engine pitfalls](../llm-inference-serving-engine/PITFALLS.md).

## 1. Round-Robin Routing for Prefix-Heavy Traffic

**The Pitfall:** Spreading requests evenly across workers.
**Why it fails:** Chat and agent traffic repeats a long shared prefix each turn. Round-robin lands those turns on different workers, so each one recomputes the prefix and the KV cache hit rate collapses, raising time-to-first-token and cost.
**The Fix:** Route by model and prefix so related requests land on the worker that holds the cache, and add a load-aware escape hatch so a popular prefix cannot overload one node.

## 2. Autoscaling on CPU or Request Count

**The Pitfall:** Applying web-service scaling rules to GPU workers.
**Why it fails:** GPU work shows up as queue wait and token throughput, not CPU. Request count hides the fact that one long-context request can cost a hundred short ones.
**The Fix:** Scale on queue depth, in-flight tokens, and GPU utilization, and size the signal so it accounts for different request costs.

## 3. Ignoring Cold-Start Time

**The Pitfall:** Assuming a scale-up decision means capacity within seconds.
**Why it fails:** A new GPU node must start, pull a very large container image, and load tens of gigabytes of weights, which can take minutes. A burst arrives and is over before the capacity is ready.
**The Fix:** Pre-pull images, keep a warm pool, load weights from fast local or peer storage, and scale ahead of load using the measured lead time. State the cost of the warm headroom.

## 4. One Queue for Every Workload

**The Pitfall:** Interactive chat, code completion, and bulk summarization share a single FIFO.
**Why it fails:** A large batch job fills the queue and interactive users wait behind it, breaking their latency targets.
**The Fix:** Separate priority classes with reserved capacity for interactive traffic, and let batch work soak up idle capacity at lower priority.

## 5. Request-Rate Limits Without Token Limits

**The Pitfall:** Quotas counted in requests per second only.
**Why it fails:** One tenant sending a few huge prompts can consume far more GPU time than another sending many small ones. The limit looks fair but the cost is not.
**The Fix:** Limit tokens as well as requests, and cap in-flight tokens per tenant so the scheduler can protect others.

## 6. Retrying Streaming Requests Blindly

**The Pitfall:** Resending a request to another worker when a worker dies.
**Why it fails:** The client may already have received part of the answer. A naive retry duplicates or contradicts it, and wastes the work already done.
**The Fix:** Track what has been streamed, and either resume from the emitted tokens where the engine supports it, or fail the request cleanly with a retryable status. Drain workers before planned shutdown.

## 7. Rolling Out New Weights Fleet-Wide

**The Pitfall:** Replacing a model version on every worker at once.
**Why it fails:** A quality regression or latency increase affects all users before anyone notices, and rollback requires another full rollout.
**The Fix:** Canary on a small slice of traffic, compare latency and quality against the old version, roll back automatically on regression, and keep the old version loaded until the new one is trusted. Honor tenants that pin a version.

## 8. Treating Isolation as Billing Only

**The Pitfall:** Separating tenants in the invoice but not in routing, caches, or logs.
**Why it fails:** Shared prefix caches and logs can expose one tenant's prompts to another, and noisy tenants can degrade everyone.
**The Fix:** Scope caches and routing by tenant where required, enforce limits in the scheduler, and keep audit logs access-controlled and anonymized.
