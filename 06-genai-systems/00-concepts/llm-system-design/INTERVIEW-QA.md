# Interview Q&A: LLM-Oriented System Design

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. How is LLM-oriented system design different from classical system design? (Junior)
**Answer:**
It applies the same classical steps - requirements, capacity estimation, architecture, deep dives - but accounts for LLM-specific constraints: token budgets, context windows, model latency, and inference cost. The assumptions break: a single LLM request can cost orders of magnitude more than a REST API call, latency is measured in seconds rather than milliseconds, capacity is bounded by tokens per minute instead of requests per second, and storage includes vector embeddings, not just rows and bytes. Each classical step has an LLM counterpart: capacity estimation counts tokens instead of bytes, the API design is a prompt contract, and the deep dive must address hallucination and safety.

## 2. What are context windows and how do you manage them? (Junior)
**Answer:**
Context windows are the hard memory limit of an LLM - everything the model knows for a request must fit inside it. Manage it like RAM: budget it by priority (system prompt first, then tool schemas, retrieved context, conversation history, current message), reserve an output generation budget, and define an overflow strategy before you need one: truncate the lowest-priority sections, summarize conversation history, or reduce the number of retrieved chunks. Also note the practical limit is below the advertised window because of the output budget and quality degradation at the window edges - so do not stuff the full window just in case.

## 3. What is the KV cache and why does it matter for system design? (Junior)
**Answer:**
The KV cache stores intermediate attention computations so repeated prefixes are not recomputed on every generated token - it turns token generation from O(n^2) recomputation into O(n) total compute. It matters to design for three reasons: it consumes GPU memory, so a long context on a large model can need tens of gigabytes of KV cache alone; shared prompt prefixes across users can be cached once via prefix caching; and there is a direct trade-off - more GPU RAM for KV cache means fewer concurrent requests per GPU.

## 4. Walk through the end-to-end request flow of an LLM application. (Senior)
**Answer:**
Six stages from the README's flow. Gateway: authenticate, rate-limit by tokens per minute, log request metadata. Prompt builder: assemble the system prompt, inject variables, count tokens. Context assembly: retrieve relevant documents via vector search and pack them within the token budget. Router or cascade: select the model based on task type, complexity, or cost policy. Model inference: call the LLM with KV cache and stream tokens back. Guardrails and post-processing: filter harmful content, validate output format, attach citations before returning to the client. Naming these stages matters because each is a separate scaling, latency, and failure domain.

## 5. How do you estimate the monthly run cost of an LLM feature? (Senior)
**Answer:**
The README's formula: requests per day, times 30, times tokens per request, times the provider's per-token rate. Build the token count from the context budget - system prompt plus RAG context plus user message plus output budget. The critical interview habit: estimate input and output tokens separately, because output tokens typically run two to four times the input rate, and naive estimates that ignore the output side can undershoot the real bill severalfold. Any specific per-token figure must be pulled from the provider's current rates at the time of the estimate, not memorized.

## 6. Compare the single-model, cascade, and router serving patterns. (Senior)
**Answer:**
Single model: every request hits the strongest model - predictable latency, highest accuracy, but high cost; right for simple apps and prototyping. Model cascade: a small cheap model answers first and only escalates to the large model when it is not confident - low average cost, variable latency, high accuracy; right for cost-sensitive production, and the README's rule of thumb is routing roughly 80% of traffic to the cheap model and escalating the hard 20%. Router: a classifier sends each request to a task-matched specialist model - low latency, optimized cost, task-matched accuracy; right for multi-capability platforms. The cascade's failure mode is mis-escalation; the router's is the classifier becoming a system of its own.

## 7. When should you use batch inference instead of real-time? (Senior)
**Answer:**
When the workload does not need a response in seconds. Real-time targets sub-two-second latency, handles one request at a time, and suits chat, copilots, and search. Batch processes hundreds or thousands of requests over minutes to hours at a substantial discount, with high GPU utilization and queue-based error handling with retries and dead-letter queues - suited to summarization, classification, and evaluation runs. The design move is separation: move every non-urgent workload - background memory summarization, nightly document processing - off the real-time path, because it is both cheaper and keeps GPU capacity free for interactive traffic.

## 8. When should you NOT use an LLM at all? (Staff)
**Answer:**
The README lists the disqualifiers: a deterministic algorithm or SQL query solves the task; latency requirements are under 50 milliseconds; zero-error tolerance is required, since LLMs hallucinate; privacy rules prohibit sending data to a model provider; or the workload is pure classification, where a small fine-tuned classifier is cheaper and faster. The anti-patterns follow from these: using a frontier model for what a regex solves, ignoring token economics during prototyping and getting a shocking bill, stuffing the full window just in case, treating the LLM as a database instead of a reasoning engine, and shipping without output validation and guardrails. A staff candidate volunteers the negative case unprompted.

## 9. How do real LLM products combine these patterns? (Staff)
**Answer:**
The README's three examples compose the same primitives differently. A coding assistant uses an intent router (completion vs chat vs explanation), a cascade of small model for simple completions and large for complex reasoning, a tight token budget with file snippets ranked by relevance, and prefix caching for repository-level context.

A general chat product does multi-model routing by subscription tier, manages conversation history inside its window, moves background tasks like memory summarization to batch, and rate-limits by tokens per user tier. A workspace AI feature runs a RAG pipeline over workspace pages, enforces strict limits on retrieved context to control spend, cascades a lightweight formatting model into a powerful drafting model, and filters output for brand consistency and safety.

The pattern: nobody runs a single model - production systems route, cascade, budget, cache, and guard.

## 10. What trade-offs define LLM systems, and how do you present them in an interview? (Staff)
**Answer:**
Present them as named pairs, the way the README's trade-off table does. Flexibility: handles open-ended natural-language tasks, but outputs are non-deterministic. Latency: streaming gives perceived speed, but first-token latency runs from hundreds of milliseconds to seconds. Cost: pay-per-token scales to zero, but heavy usage runs ten to a hundred times traditional API spend. Accuracy: near-human on many tasks, but hallucination risk forces an evaluation pipeline.

Scaling: managed APIs scale horizontally, but you inherit GPU scarcity, rate limits, and quota management. Caching: KV and response caches cut spend, but invalidation ties to prompt and model changes. Complexity: one model replaces many microservices, but introduces new failure modes - refusals, format errors, drift. The habit that reads as senior: every benefit sentence carries its cost clause.
