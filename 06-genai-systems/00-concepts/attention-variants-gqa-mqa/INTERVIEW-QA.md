# Interview Q&A: Attention Variants (MHA, MQA, GQA)

## 1. What is the difference between MHA, MQA, and GQA?
**Answer:**
All three are the same attention mechanism; they differ only in how many Key/Value heads exist relative to query heads. Multi-Head Attention (MHA) gives every query head its own K and V head. Multi-Query Attention (MQA) keeps all query heads but shares a single K/V head across all of them. Grouped-Query Attention (GQA) divides the query heads into groups, and each group shares one K/V head. MHA and MQA are the two endpoints of GQA: GQA with one group per query head is MHA, and GQA with a single group is MQA.

## 2. Derive the KV-cache size per token for each variant on a 70B-class model.
**Answer:**
The formula is `2 (K and V) x Layers x KV heads x Head dimension x Bytes per parameter`. Assume 80 layers, 64 query heads, head dimension 128, and FP16 (2 bytes):

- **MHA (64 KV heads):** 2 x 80 x 64 x 128 x 2 = 2,621,440 bytes, about 2.5 MB per token.
- **GQA-8 (8 KV heads):** 2 x 80 x 8 x 128 x 2 = 327,680 bytes, about 327 KB per token.
- **MQA (1 KV head):** 2 x 80 x 1 x 128 x 2 = 40,960 bytes, about 40 KB per token.

Only the KV-head count changes, so cache size scales linearly with the number of KV heads.

## 3. Why does KV-cache size matter so much for serving throughput?
**Answer:**
The decode phase is memory-bandwidth bound. Generating one token requires reading the model weights and the full KV-cache from GPU memory. Two consequences follow. First, a smaller cache means less data moved per token, which lowers latency on the critical path. Second, a smaller cache leaves more VRAM for concurrent sequences, so the scheduler can run larger batches; larger batches keep the GPU's compute units busy and raise tokens per second per dollar. Halving the KV heads roughly doubles the batch or context you can fit.

## 4. What is the quality cost of MQA, and how does GQA address it?
**Answer:**
Sharing one K/V head across all query heads removes the representational diversity that lets different heads track different patterns, and measured quality drops on harder tasks, especially long-context reasoning. GQA restores most of that diversity with a handful of shared K/V heads instead of one. In the GQA paper's evaluations, models with a moderate group count (for example 8 K/V heads for 64 query heads) come close to MHA quality while keeping most of MQA's memory and speed advantage.

## 5. How would you convert an existing MHA checkpoint to GQA without retraining from scratch?
**Answer:**
Use the checkpoint-conversion procedure from the GQA paper. Group the K and V projection weights of the query heads in each group and mean-pool them into a single shared K/V head per group. Then uptrain the converted model briefly on a small fraction of the original training compute so it adapts to the pooled projections. This is much cheaper than pretraining a GQA model from zero and was demonstrated to recover quality close to the original MHA model.

## 6. A serving GPU has 80 GB free for KV-cache. With the GQA-8 model from question 2, how many tokens fit, and what changes with MQA or MHA?
**Answer:**
GQA-8 uses 327,680 bytes per token, so 80 GB (about 8.6 x 10^10 bytes) holds roughly 262,000 tokens, for example 64 concurrent sequences of 4,096 tokens. With MHA at 2,621,440 bytes per token only about 32,700 tokens fit (8 sequences of 4,096). With MQA at 40,960 bytes per token about 2.1 million tokens fit (512 sequences of 4,096). The 8x steps in KV heads translate directly into 8x steps in concurrent capacity.

## 7. If GQA is so effective, why would anyone still train MHA?
**Answer:**
MHA remains the quality reference and is still used when quality per parameter matters more than serving economics, or when a model will not be served at a scale where KV-cache dominates cost. It is also the starting point for checkpoint conversion: you train MHA for maximum quality, then convert to GQA with mean-pooling and uptraining. In practice, though, most new open-weight models train GQA directly because its quality gap is small.

## 8. How do attention variants interact with PagedAttention, prefix caching, and continuous batching?
**Answer:**
They are multiplicative, not alternatives. GQA shrinks the KV-cache per token; PagedAttention eliminates fragmentation in how that cache is allocated; prefix caching deduplicates shared prompt prefixes across requests; continuous batching keeps the batch full at token granularity. A serving stack combines all four: GQA sets the per-token footprint, and the memory-management techniques make sure that footprint is used efficiently. Choosing GQA-8 over MHA multiplies the benefit of every other optimization by shrinking the resource they manage.

## 9. Where does the KV-cache sit in the end-to-end latency budget of a request?
**Answer:**
During prefill, the cache is written: the prompt's K/V tensors are computed in one parallel, compute-bound pass, which sets Time To First Token. During decode, the cache is read: each new token must attend over all cached K/V tensors, so cache size drives the memory traffic per step and therefore Time Per Output Token. Attention variants mainly improve the decode side; prefill cost is roughly unchanged because the compute per token is dominated by the query-side projections.

## 10. What follow-ups should you expect after explaining GQA, and how do you answer them?
**Answer:**
Common follow-ups: "Why mean-pool the K/V heads during conversion?" (averaging preserves the centroid of each group's function better than picking one head, and the paper found it works best). "Does GQA affect training speed?" (only marginally; attention is a fraction of training FLOPs, while decode serving is where K/V size dominates). "What about KV-cache quantization?" (orthogonal: quantizing the cache to FP8 or INT4 stacks with GQA for another 2-4x reduction, at a small additional quality risk). "How do you choose G?" (the smallest group count that holds your quality evals; start at 8 and measure).
