# Interview Q&A: Streaming & KV-Cache

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. How does SSE streaming work for LLM responses, and why SSE over WebSocket? (Junior)
**Answer:**
Server-Sent Events use one long-lived HTTP connection: the client posts with stream enabled, the server responds with an event-stream content type, then pushes each token as a data event until a final DONE marker. Design considerations: backpressure buffering if the client consumes slowly, Last-Event-ID for reconnecting after dropped connections, server-side aggregation for downstream safety filters and logging, and making sure proxies and gateways do not buffer the whole response. SSE beats WebSocket for this workload because token streaming is server-to-client only: SSE is simpler, runs on plain HTTP, and reconnects automatically; WebSocket earns its complexity only for bidirectional features like typing indicators.

## 2. What is the KV cache and what does it change computationally? (Junior)
**Answer:**
In autoregressive generation, the key and value projections of already-generated tokens never change, so recomputing them for every new token is waste. The KV cache stores them: each new token computes only its own K and V and attends against the cached prefix. Per-token compute drops from O(sequence length) of recomputation to O(1) new-token compute plus attention over the cache - total K/V recomputation for N tokens falls from O(N^2) to O(N). The README's caveat worth quoting: overall attention FLOPs still grow with the prefix, so KV cache kills redundant computation, not the attention cost itself.

## 3. How big is the KV cache, and why is that the central serving problem? (Junior)
**Answer:**
The formula: 2 times layers times KV heads times head dimension times sequence length times batch size times bytes per element. For a 70B-class model with 80 layers and multi-head attention caching 64 KV heads at 4096 tokens in FP16, that is over 10 GB per sequence; with grouped-query attention caching only 8 KV heads, it drops to about 1.28 GB per sequence - which is exactly why GQA matters for serving. Precision scales it further: FP16 and BF16 are 2 bytes, FP8 is 1, INT4 is half a byte. At thousands of concurrent sequences, KV cache memory management becomes one of the biggest challenges in LLM serving.

## 4. What are prefix caching and semantic caching, and how do they differ? (Senior)
**Answer:**
Prefix caching reuses the KV cache of a shared prefix - typically the system prompt - across requests: compute it once, and each request computes only its unique suffix. With a 2000-token system prompt and 10K requests a day, that avoids recomputing 20M tokens daily; implementations range from explicit API-level cache controls to automatic detection of shared prefixes and radix-tree sharing across requests. Semantic caching is one level up: embed the query, look up past question-answer pairs by vector similarity, and return the cached response when similarity clears a threshold, skipping the model entirely. Its knobs: the similarity threshold (too low serves wrong answers, too high kills hit rate), TTL matched to content volatility, personalization complicating matches, and a cache key built from the query plus relevant context.

## 5. What memory-management techniques make large-scale KV caching work? (Senior)
**Answer:**
Five from the README. PagedAttention: allocate the cache in fixed-size pages like OS virtual memory, so non-contiguous allocation eliminates external fragmentation and waste is bounded to the last block. Continuous batching: dynamically add and remove requests from the running batch as they complete. Speculative decoding: a small draft model proposes tokens and the large model verifies them in one pass. KV-cache offloading: spill to CPU RAM or disk when GPU memory fills. Quantized KV cache: store keys and values in INT8 or INT4 instead of FP16 for a 2-4x memory reduction at a small quality cost. Pool sizing follows directly: available VRAM divided by per-block memory gives the block count, and blocks are typically 16 or 32 tokens.

## 6. Why is KV-cache sharing across tenants a security problem, not just an optimization? (Senior)
**Answer:**
KV cache is internal model state, not a string response - sharing it incorrectly leaks data or corrupts output. The core mistake is keying the cache by a hash of the prompt text alone. Correct cache identity must bind to everything that affects hidden states: model and revision, exact tokenizer version, active adapters, positional settings and offsets, the tenant or authorization boundary, and the prompt or policy version. 

Threats when identity is loose: cross-tenant reuse (a crafted matching prompt hash pulls another tenant's cached state), cache poisoning (an adversarial prefix corrupts shared state for later users), side-channel inference (response latency reveals whether someone recently queried a sensitive prompt - mitigate with jitter or by disabling shared caching for sensitive workloads), and sensitive telemetry (raw cache keys in logs expose PII - hash with salt or log only aggregated hit metrics).

## 7. What lifecycle rules keep a shared prefix cache correct? (Senior)
**Answer:**
Four rules from the README. Reference ownership with copy-on-write: when one request diverges from a shared prefix, allocate new blocks for its suffix and never mutate the shared blocks; refcounts track who uses what. Prompt release: on client disconnect or timeout, decrement refcounts and free unreferenced blocks promptly or memory leaks. Eviction under pressure: when VRAM is exhausted, reclaim by policy such as LRU, but preserve shared prefix blocks longer than unique suffix blocks to maximize hit rates. Invalidation on change: when a tenant's permissions change or a prompt version is revoked, invalidate the corresponding entries so nothing is served from stale or unauthorized context.

## 8. What do streaming and caching each cost you? Present the trade-offs. (Staff)
**Answer:**
Six named pairs from the README. Streaming: low time-to-first-token and better experience, but safety filters become harder to apply before content is delivered - aggregation and post-hoc moderation fill the gap. KV cache: 10-100x faster generation, paid for in massive GPU memory. Prefix caching: saves compute on shared prompts, paid in management overhead and staleness when prompts change. Semantic caching: eliminates redundant model calls entirely, paid with the risk of stale or wrong cached answers. PagedAttention: near-zero memory waste, paid in implementation complexity. Quantized KV: 2-4x memory reduction, paid with small quality degradation. The staff habit: choose per workload - an interactive chat wants streaming plus prefix caching; a batch pipeline wants neither streaming nor semantic risk.

## 9. Design the serving layer for a multi-tenant chat product: streaming, caching, isolation. (Staff)
**Answer:**
Transport: SSE with server-side token aggregation so safety filters and logging see the full response, reconnection via event IDs, and gateways configured not to buffer. Compute: KV cache everywhere, GQA-class attention to keep per-sequence cache near a gigabyte rather than ten, PagedAttention for fragmentation-free allocation, continuous batching for utilization, and quantized KV when memory pressure demands it. 

Sharing: prefix caching for the vetted system prompts only, with cache identity binding model, tokenizer, adapters, positional settings, tenant ID, and prompt version - user-provided prefixes isolated rather than shared. Lifecycle: copy-on-write divergence, refcounted release on disconnect, eviction that protects shared prefixes, invalidation on permission or prompt-version changes. Defenses: salted hashes or aggregate-only cache telemetry, jitter or disabled sharing for sensitive workloads. The correctness and isolation layer is what separates a demo serving stack from a multi-tenant one.

## 10. What follow-ups should you expect after proposing this caching stack? (Staff)
**Answer:**
Expect "why not just cache final responses?" - response caching and KV caching are different objects: one stores output strings, the other stores internal attention state, and only the latter accelerates generation for novel queries. 

"What is the first thing to break at scale?" - VRAM exhaustion, which is why pool sizing, eviction policy, and offloading are designed up front. "Is speculative decoding free speed?" - it adds a draft model to operate and verify, so it pays off only when verification stays cheaper than full generation. "How do you know sharing is safe?" - by the cache-identity argument: enumerate every variable that affects hidden states and bind the key to all of them; a prompt-text hash alone is the canonical bug. Each answer ties back to the same root: the KV cache is model state, and treating it with the discipline of shared mutable state is the whole game.
