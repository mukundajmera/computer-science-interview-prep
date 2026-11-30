# LLM Request Orchestrator - Follow-Up Questions

## Follow-up questions
1. How do you implement semantic caching in front of multi-provider orchestration?
2. How would you handle dynamic cost-based routing (e.g. cheapest provider meeting latency SLA)?
3. How do you implement load-shedding and priority queues for Tier-1 vs free users?
4. How do you handle token rate limit tracking (RPM vs TPM) across distributed instances?
5. How would you support structured JSON schema outputs reliably across different model providers?

## Variants and extensions
- Adaptive routing based on live moving-average latency.
- Speculative decoding / parallel provider racing with first-token cancellation.
- Token bucket distributed rate limiter with Redis.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Expected direction per question

1. **Semantic caching**: the key scoping decision is what the cache key is (exact prompt hash vs embedding similarity) and where it sits (before routing, so a hit skips provider selection entirely). Expect the follow-up: how do you set the similarity threshold without returning subtly wrong cached answers.
2. **Cost-based routing**: maintain a live price/latency table per provider and route to the cheapest provider meeting the latency SLA; the trap is stale cost data and oscillation, so dampen with moving averages and hysteresis.
3. **Load-shedding**: separate queues per tier with strict priority draining; Tier-1 traffic sheds last. The honest answer includes what happens to shed free-tier requests (fast 429 with retry-after, not silent queueing).
4. **RPM vs TPM tracking**: both are sliding-window counters; the distributed answer is a shared store (the variants name Redis) with token bucket semantics, accepting small over-admission at the edges rather than a global lock.
5. **Structured outputs**: schema-validate provider responses and retry with a corrective prompt on parse failure; the strong answer notes that validation must be provider-agnostic because each provider's JSON mode differs.

## Level expectations

- **Mid-level**: semantic cache placement, basic tier queues, RPM/TPM distinction.
- **Senior**: error classification driving routing, hysteresis in cost routing, cancellation of in-flight streams on client disconnect.
- **Staff**: capacity math across providers, blast radius of a provider outage, and when to race providers speculatively versus accept the latency.

## Interviewer probes to prepare

- *Probe*: "Your primary provider returns 400 for a prompt that is too long. What does your orchestrator do?"
  - *Response*: 400 is non-retriable; retrying the same provider or failing over unchanged just moves the error. Classify, then reject fast or truncate-and-warn per policy.
- *Probe*: "All providers are healthy but slow. What sheds first?"
  - *Response*: Free-tier traffic at the queue, per the load-shedding design; Tier-1 keeps its SLA until capacity is genuinely exhausted.

## Questions to ask back

- "Is per-request cost visible to callers, or internal-only?"
- "Do streaming and non-streaming requests share the same rate limit budget?"
- "Is failover mid-stream required, or is restarting the stream acceptable?"
- "What is the cache TTL policy for semantic hits on time-sensitive prompts?"

## Extension interactions

- Semantic caching composes with cost routing: a cache hit skips provider selection, so cache metrics must feed the cost model or routing stats drift.
- Speculative racing multiplies rate-limit consumption; it only makes sense with spare TPM budget and first-token cancellation wired end to end.
- Priority queues interact with the circuit breaker: an open breaker must shed load at the queue, not just fail fast per request, or Tier-1 latency still degrades.

## Cross-links for deeper reading

- The rubric file shows how these follow-ups map to the Extensibility and Reliability dimensions.
- The pitfalls file covers the failure modes each extension must not reintroduce.
