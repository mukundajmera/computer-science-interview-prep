---
minutes: 25
difficulty: 2
tags:
  - genai
  - transformers
---
# Concept: Attention Variants (MHA, MQA, GQA)

## 1. Why Attention Variants Exist

Multi-head attention is the core of every transformer. During inference, the model caches the Key (K) and Value (V) tensors of every past token so it does not recompute them. This KV-cache grows linearly with sequence length, batch size, and the number of attention heads, and it is usually the first resource to run out on a serving GPU.

MHA, MQA, and GQA are three points on one design axis: how many K/V heads the model keeps relative to its query heads. The choice directly sets the KV-cache size per token, which sets the maximum batch size, which sets throughput and cost per token.

## 2. Multi-Head Attention (MHA)

Multi-Head Attention, from the original transformer paper (Vaswani et al., 2017), gives every attention head its own Query (Q), Key, and Value projection. If a layer has $H$ query heads, it also has $H$ K heads and $H$ V heads.

- **Quality:** The strongest variant. Each head can specialize in a different relational pattern (syntax, coreference, position, and so on) because each has its own K/V representation.
- **Memory:** The most expensive variant. Every head contributes its own K and V tensors to the KV-cache for every token.
- **Use today:** Still the baseline for training quality, and the reference point the other two variants are measured against.

## 3. Multi-Query Attention (MQA)

Multi-Query Attention (Shazeer, 2019, "Fast Transformer Decoding: One Write-Head is All You Need") keeps all $H$ query heads but shares a single K head and a single V head across all of them.

- **Quality:** Sharing one K/V head removes most of the heads' representational diversity. The original paper showed minimal degradation on some tasks, but later work found noticeable quality drops on harder tasks, especially long-context reasoning.
- **Memory:** The cheapest variant. The KV-cache shrinks by a factor of $H$ compared to MHA, which can be 32x-128x on modern models.
- **Use today:** Rare as a from-scratch choice for flagship models; it survives mainly where latency and memory dominate quality concerns.

## 4. Grouped-Query Attention (GQA)

Grouped-Query Attention (Ainslie et al., 2023) is the interpolation between the two extremes. The $H$ query heads are divided into $G$ groups, and each group shares one K head and one V head. MHA and MQA are the endpoints: GQA with $G = H$ is MHA, and GQA with $G = 1$ is MQA.

- **Quality:** With a moderate group count (commonly 4-8 K/V heads for 32-64 query heads), GQA recovers almost all of MHA's quality in the paper's evaluations.
- **Memory:** The KV-cache shrinks by a factor of $H / G$ compared to MHA.
- **Checkpoint conversion:** An MHA checkpoint can be converted to GQA by mean-pooling the K/V projection weights within each group, then briefly uptraining. This is how several open models adopted GQA without full retraining.
- **Use today:** The default in many open-weight models. Llama 2 70B, for example, uses 64 query heads with 8 K/V heads.

## 5. KV-Cache Memory Math per Variant

The KV-cache size per token is:

`Bytes per token = 2 (K and V) x Layers x KV heads x Head dimension x Bytes per parameter`

Only the KV-head count changes between variants, so the formula is identical for MHA, MQA, and GQA once you plug in the right $H_{kv}$.

### Worked Example: a 70B-class Model

Assumptions (Llama-2-70B-style configuration, FP16):

- **Layers ($L$):** 80
- **Query heads ($H$):** 64
- **Head dimension ($D$):** 128
- **Bytes per parameter ($b$):** 2 (FP16)

| Variant | KV heads | Bytes per token | Cache for batch 32 x 4,096 tokens |
|---------|----------|-----------------|-----------------------------------|
| MHA | 64 | 2 x 80 x 64 x 128 x 2 = 2,621,440 B (~2.5 MB) | ~343.6 GB |
| GQA-8 | 8 | 2 x 80 x 8 x 128 x 2 = 327,680 B (~327 KB) | ~42.9 GB |
| MQA | 1 | 2 x 80 x 1 x 128 x 2 = 40,960 B (~40 KB) | ~5.4 GB |

The GQA-8 row matches the number derived in [LLM Inference Serving](../inference-serving/): 32 requests x 4,096 tokens x 327,680 bytes is about 42.9 GB. GQA cut the KV-cache 8x versus MHA, and MQA cuts it another 8x, but MQA's quality cost is usually too high for frontier models.

A useful rule of thumb: per-token cache scales exactly with $H_{kv}$, so every halving of KV heads doubles the tokens (or batch size) you can fit in the same memory.

## 6. Quality Versus Memory Trade-off

The trade-off is a one-dimensional dial from MHA to MQA:

- **MHA** maximizes head diversity and quality, and pays full memory price.
- **GQA** sacrifices a small, measurable slice of quality (often within noise at GQA-4 to GQA-8) for a large memory and bandwidth win.
- **MQA** takes the entire memory win and accepts the largest quality risk.

Why does quality drop at all? Each query head learns to look for different patterns, and with shared K/V heads those distinct queries must read from the same compressed key/value representation. Fewer K/V heads means less capacity to store what each query head wants to find.

## 7. Why Inference Serving Cares

The decode phase of generation is memory-bandwidth bound: producing one token requires reading the model weights and the entire KV-cache from GPU memory. Attention variants attack both terms that involve the cache.

- **Smaller cache, bigger batches:** A 8x smaller KV-cache lets the scheduler fit roughly 8x more concurrent sequences in the same VRAM, and larger batches raise GPU utilization and tokens per second.
- **Less bandwidth per token:** Reading 327 KB per token instead of 2.5 MB directly cuts the memory traffic on the critical path of every decode step.
- **Composability:** GQA stacks multiplicatively with PagedAttention, prefix caching, continuous batching, and KV-cache quantization, which is why it is the standard first lever in serving design. See [Streaming & KV-Cache](../streaming-kv-cache/) for the cache lifecycle and multi-tenant isolation view.

## 8. When to Use Which

- **Training a new model for serving at scale:** GQA with a moderate group count is the default choice today.
- **Retrofitting an existing MHA checkpoint:** Convert to GQA by mean-pooling K/V heads within groups and uptraining briefly.
- **Extremely latency- or memory-constrained, quality-tolerant workloads:** MQA is defensible, but validate quality on your own evals first.
- **Maximum quality, memory is free:** MHA. This is rarely true in production serving.

## 9. 60-90 Second Answer

"Attention variants trade KV-cache memory for model quality. Standard multi-head attention gives every query head its own key and value head, so the KV-cache scales with the full head count. Multi-query attention shares one K/V head across all query heads, shrinking the cache by the head count but hurting quality. Grouped-query attention sits in between: groups of query heads share K/V heads, so with 64 query heads and 8 K/V heads you cut the cache 8x while keeping quality close to MHA.

"The cache math is 2 times layers times KV heads times head dimension times bytes per parameter, per token. For a 70B-class model with 80 layers and head dim 128 in FP16, that is about 2.5 MB per token for MHA, 327 KB for GQA-8, and 40 KB for MQA. Serving cares because decode is memory-bandwidth bound: a smaller cache means bigger batches, more throughput, and lower cost per token. That is why most modern open models ship with GQA."

## Architecture Diagrams

The first diagram shows how the three variants differ: the same four query heads, with four, two, or one shared K/V head. The second shows where the KV-cache sits in one decode step, which is why the K/V head count sets both memory size and bandwidth.

```mermaid
flowchart LR
    subgraph MHA["MHA: 4 query heads, 4 K/V heads"]
        mq1["Q1"] --> mk1["K/V 1"]
        mq2["Q2"] --> mk2["K/V 2"]
        mq3["Q3"] --> mk3["K/V 3"]
        mq4["Q4"] --> mk4["K/V 4"]
    end
    subgraph GQA["GQA: 4 query heads, 2 K/V heads"]
        gq1["Q1"] --> gk1["K/V group 1"]
        gq2["Q2"] --> gk1
        gq3["Q3"] --> gk2["K/V group 2"]
        gq4["Q4"] --> gk2
    end
    subgraph MQA["MQA: 4 query heads, 1 K/V head"]
        sq1["Q1"] --> sk["K/V shared"]
        sq2["Q2"] --> sk
        sq3["Q3"] --> sk
        sq4["Q4"] --> sk
    end
```
*Query-to-K/V head mapping. GQA with G groups interpolates between the two ends.*

```mermaid
flowchart TD
    Tok["New token hidden state"] --> QP["Query projection: H query heads"]
    Tok --> KVP["K/V projection: H_kv heads"]
    KVP --> App["Append new K and V to the KV-cache"]
    App --> Cache["KV-cache in GPU memory, size scales with H_kv"]
    Cache --> Attn["Attention: each query head reads its group's K and V"]
    QP --> Attn
    Attn --> Out["Next-token logits"]
```
*One decode step. The cache read is the memory-bandwidth cost that fewer K/V heads reduce.*

## Diagrams

Standalone diagram sources in the shared GenAI diagram folder:

- [KV-cache flow](../../diagrams/kv_cache_flow.mmd) - shows a prompt going through prefill, KV-cache generation, decode, and token streaming.
- [Paged KV-cache](../../diagrams/kv_cache_paged.mmd) - shows PagedAttention: logical blocks per request, page tables, a shared prefix block with copy-on-write, and eviction under memory pressure.

## 10. Cross-links

- GenAI concepts: [Streaming & KV-Cache](../streaming-kv-cache/), [LLM Inference Serving](../inference-serving/)
- Classical concepts: [Caching](../../../03-hld-concepts/caching/)
- GenAI HLD projects: [LLM Inference Serving Engine](../../02-llm-hld-projects/llm-inference-serving-engine/), [Inference Serving Platform](../../02-llm-hld-projects/inference-serving-platform/)
