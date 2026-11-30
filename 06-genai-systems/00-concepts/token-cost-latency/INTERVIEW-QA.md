# Interview Q&A: Token Economics: Cost & Latency

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original. Dollar figures and model names from the README's rate table are deliberately excluded here - they are historical interview-arithmetic examples, and current rates must be pulled from provider pages at the time of an estimate.

## 1. What is a token, and what are the estimation rules of thumb? (Junior)
**Answer:**
LLMs process tokens, not characters or words - most modern models use Byte-Pair Encoding to split text into subword units, so "Tokenization" becomes "Token" + "izat" + "ion". The English rules of thumb: 1 token is about 4 characters or three-quarters of a word; 100 tokens is about 75 words; a page of text runs 400-500 tokens. Code is less token-efficient per semantic unit, and non-English scripts like CJK and Arabic need more tokens per word because BPE vocabularies are English-heavy. These conversions are what make whiteboard cost estimation possible.

## 2. How does per-token billing work, and why do output tokens dominate the bill? (Junior)
**Answer:**
Providers charge separately for input and output tokens, and output tokens cost more - often several times the input rate - because they require autoregressive generation, one forward pass per token. The request cost formula is input tokens times the input rate plus output tokens times the output rate. The design consequence: output length and model selection dominate the bill, so they are the first optimization targets. Any specific dollar figure is a moving target - pull current rates from the provider at the time of the estimate rather than memorizing numbers.

## 3. Decompose LLM latency into its phases. (Junior)
**Answer:**
Total latency is not one number; it has three phases. Network round-trip: client to API and back, tens to a couple hundred milliseconds. TTFT, time to first token: the prefill phase where the prompt is processed, typically 100-2000ms. Decode: token generation at the model's tokens-per-second rate, so total time is TTFT plus output tokens divided by TPS. Each phase has different optimizations: edge deployment for network, smaller models and prefix caching for TTFT, batching, quantization, and speculative decoding for TPS - plus the cheapest one, generating fewer output tokens.

## 4. Why does streaming change the user experience so dramatically? Use the README's worked example. (Senior)
**Answer:**
Take a request with 2000 input tokens, 500 output tokens, 300ms TTFT, and 50 tokens per second. Total latency is 300ms plus 500 divided by 50 seconds - 10.3 seconds. Without streaming, the user stares at a spinner for 10.3 seconds. With streaming, the first token arrives at 300ms and the answer types out. Same total compute, completely different perceived latency. This is why TTFT and TPS are different knobs: streaming attacks perceived latency via TTFT, while batching and quantization attack throughput. It also names the trade-off: streaming makes post-generation safety filtering harder because tokens are already delivered.

## 5. Walk through budget planning for a new LLM feature. (Senior)
**Answer:**
Four steps from the README. Estimate traffic: DAU times queries per user per day - say 10,000 users times 5 queries is 50K daily requests. Profile token usage per request: system prompt 800, user message 100, conversation context 600, so about 1,500 input and 400 output tokens on average. Scale up: 50K requests is 75M input and 20M output tokens per day, and the daily cost falls out of the current per-token rates. Compare model tiers: the README's worked example ran the same traffic on a mini-tier model versus a frontier model and found roughly a 94% spend reduction - the ratio, not any dollar figure, is the lesson. Budget before you build: this arithmetic decides the model tier before any code ships.

## 6. What are the main optimization techniques and what does each cost? (Senior)
**Answer:**
Eight from the README's table. Prompt compression: 30-60% input reduction, minimal quality impact if careful, low effort - the worked example cut a 180-token system prompt to 60. Model downsizing: lower per-token rate, moderate quality loss on complex tasks. Semantic caching: eliminates spend entirely on cache hits. Model routing: simple queries go to cheaper models. Output length control: 20-50% output reduction, possible loss of detail. Prefix caching: 50-80% input savings on shared prefixes. Batch processing: a substantial discount via asynchronous batch APIs, paid in latency. Fine-tuning: shorter prompts by baking in what few-shot examples did, high effort. Start with the low-effort rows - compression, output control, prefix caching - before touching the model.

## 7. Explain the cost-quality-latency triangle and the closest thing to escaping it. (Senior)
**Answer:**
Every GenAI design balances three competing constraints, and you can pick two. High quality plus low latency: use the best model and accept the bill. High quality plus low spend: use the best model with batching and caching and accept latency. Low spend plus low latency: use a small fast model and accept lower quality. The closest escape from the triangle is model routing plus caching: route hard queries to the strong model and easy ones to the cheap model, and serve repeats from cache - quality where it matters, savings where it does not. This is why routing and caching show up in nearly every production architecture.

## 8. When should you NOT invest in token economics? (Staff)
**Answer:**
Three cases from the README. Early prototyping: ship first, optimize later - premature cost optimization distorts product learning. Low traffic: under about 100 requests a day, the spend is negligible and engineering time is worth more than the savings. And quality-critical domains - medical, legal, safety-critical - where quality is the only metric that matters and cost optimization must not degrade it. The trigger conditions for investing are the mirror: monthly spend growing past a few hundred dollars, systems designed for over 10K requests a day, or a defined latency SLA like p95 under 3 seconds.

## 9. The CFO flags a fast-growing LLM bill. Diagnose and act. (Staff)
**Answer:**
Run the budget model backward. Decompose spend into input tokens and output tokens per request, requests per day, and the model tier mix - the bill is always one of those four. In the common failure, output tokens and tier selection dominate: a chatty system prompt, unbounded generations, or a frontier model answering simple queries. Then act in effort order. Cheap: compress prompts, cap output length, enable prefix caching. Medium: semantic caching for repeated queries, route simple traffic to a cheaper tier - the README's tier comparison showed a ~94% spend difference between tiers on identical traffic. Structural: batch non-urgent workloads for the batch-API discount, and consider fine-tuning to replace long few-shot prompts.

Verify each move against quality: compression can lose critical instructions, downsizing degrades complex tasks, caching risks staleness. The report back to the CFO is the token math plus the chosen row of the triangle.

## 10. What follow-ups should you expect after presenting token economics in an interview? (Staff)
**Answer:**
Expect "estimate the spend for X" - do the whiteboard math with the rules of thumb: words to tokens, tokens times requests times the rate, input and output separated. "How do you cut latency in half?" - ask which phase: network, TTFT, or decode; the answer differs per phase, and the cheapest lever is often generating fewer tokens. "Why not self-host?" - self-hosting lowers marginal cost at scale but adds high fixed GPU spend and operational burden, so it wins only past a utilization threshold. "How do you keep quality while cutting spend?" - routing plus caching, the triangle's escape hatch, with per-tier quality metrics to catch misrouting. The fluency signal is doing the arithmetic unprompted and naming which constraint of the triangle each decision trades.
