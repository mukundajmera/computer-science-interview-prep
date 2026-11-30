# LLM Request Orchestrator - Common Pitfalls

## Common pitfalls
1. Thundering herd problem on upstream providers during outages without jitter in retry backoffs.
2. Inconsistent response formats across different provider adapters leaking provider-specific details.
3. Sticking to a failing primary provider when errors are deterministic (e.g. prompt too long or 400 Bad Request) vs transient (503 Service Unavailable).
4. Leaking sensitive credentials or prompts in failure logs.
5. Inability to cancel in-flight streaming requests when client disconnects.

## Why these fail interviews
- Reveals a lack of production experience with real-world LLM provider rate limits, outages, and cost spikes.
- Shows poor failure classification (retrying non-retriable client errors).

## Mitigations
- Classify errors into retriable (transient, 429, 503) vs non-retriable (validation, 400).
- Add full jitter to exponential backoff delays.
- Enforce strict unified response interfaces across all provider adapters.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Additional pitfalls to prepare

1. **Retry storms amplifying cost.** *Signal:* provider bill spikes during an outage. *Fix:* cap total attempts across the whole cascade (not per provider), and count retries against the caller's rate budget. *Validation:* a chaos test with all providers down must terminate in bounded attempts.
2. **Fallback cascade loops.** *Signal:* a request cycles provider A to B to A. *Fix:* track visited providers per request and never revisit. *Validation:* unit test asserting each provider is tried at most once per request.
3. **Streaming responses that cannot be cancelled.** *Signal:* client disconnects but tokens (and cost) keep accruing. *Fix:* propagate a cancellation token through the orchestrator to the provider adapter. *Validation:* disconnect test asserts the upstream stream is closed.
4. **Rate limiter clock skew across instances.** *Signal:* distributed counters over- or under-admit at window boundaries. *Fix:* accept small boundary error with sliding-window approximations rather than forcing global consensus. *Validation:* two-instance test with skewed clocks stays within a documented tolerance.
5. **Provider-specific fields leaking into the unified envelope.** *Signal:* callers start depending on one provider's metadata. *Fix:* strict adapter mapping at the boundary; envelope contains only orchestrator-defined fields. *Validation:* contract tests run the same suite against every adapter.

## The pattern underneath

Most of these are failure-classification bugs: the orchestrator treats unlike failures alike. Retriable versus non-retriable, transient versus deterministic, client disconnect versus provider error. The fix is always a taxonomy enforced in code (error classes, visited sets, cancellation tokens), not operational vigilance.

## Review cues

- Does the candidate classify errors before designing retries, or after?
- Is backoff jittered, and can they say why (thundering herd)?
- When they add failover, do they mention the visited-set unprompted?

## Pre-submission checklist

- [ ] Error taxonomy separates retriable from non-retriable.
- [ ] Backoff has full jitter.
- [ ] Cascade tracks visited providers.
- [ ] Streaming cancellation reaches the provider adapter.
- [ ] No credentials or prompts in failure logs.
- [ ] Unified envelope is enforced by adapter contract tests.

## Recovery moves

- If retries are designed before error classes exist, ask for the taxonomy first; ordering the conversation correctly is half the fix.
- If the breaker design is vague, ask for its three states and what resets the counter.
- If rate limiting is single-instance, ask what a second orchestrator instance does to the math.
