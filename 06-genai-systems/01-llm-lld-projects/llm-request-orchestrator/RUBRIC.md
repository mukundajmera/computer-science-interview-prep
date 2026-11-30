# LLM Request Orchestrator - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies multi-provider fallback, circuit breaking, retry strategies with exponential backoff, and rate limiting. |
| Domain model quality | 25% | Clean abstraction of `LLMProvider`, `Orchestrator`, `RetryPolicy`, `CircuitBreaker`, and response handlers. |
| Reliability & Fault tolerance | 25% | Correctly implements fallback cascades across providers, tracks error states, and trips circuit breakers on consecutive failures. |
| Streaming & Response handling | 20% | Supports streaming token generators and unified response envelopes regardless of underlying provider. |
| Extensibility & Tests | 15% | Uses Strategy pattern for providers and routing, mock provider with configurable latency and failures, zero external deps. |

## Performance bands
- `1/5`: Direct, hard-coded API call to a single model provider without retry or fallback mechanisms.
- `3/5`: Implements multiple providers, but lacks circuit breaker logic or proper exponential backoff retry.
- `5/5`: Robust resilience patterns (Circuit Breaker, Retry, Fallback cascade), cleanly decoupled provider abstraction, deterministic tests.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)

## Weak vs strong by dimension

- **Requirements clarity**: weak candidates start coding a single provider client; strong ones enumerate fallback, circuit breaking, retry, and rate limiting as explicit requirements first.
- **Domain model quality**: weak models leak provider SDK types across the boundary; strong models keep `LLMProvider` an interface with adapters and a unified response envelope.
- **Reliability & Fault tolerance**: weak answers retry everything including 400s; strong answers classify errors, jitter backoff, and trip the breaker on consecutive failures only.
- **Streaming & Response handling**: weak answers buffer the whole stream; strong answers yield tokens through a cancellable generator.
- **Extensibility & Tests**: weak answers need live API keys to test; strong answers ship a mock provider with configurable latency and failure modes.

## Red flags

- Retrying non-retriable errors (400-class) or retrying without jitter.
- Circuit breaker that trips on a single failure or never half-opens.
- Provider-specific response fields reaching the caller.
- Tests that call real providers.

## Probes that separate bands

- "Your breaker is open. A health-check succeeds. What state are you in?" (half-open, one trial request.)
- "A client disconnects mid-stream. Walk every layer that finds out."
- "Show me where a 429 differs from a 503 in your code."

## Borderline calls

- Fallback without circuit breaking lands between 2 and 3 on Reliability; award 3 only with correct error classification.
- A unified envelope that leaks one provider's metadata caps Streaming at 3.

## Evidence to ask for

- The error taxonomy and where each class is handled.
- The breaker's state transitions and failure counter scope.
- The mock provider's failure configuration surface.

*Note: weights and band thresholds in this rubric are grading artifacts for interview calibration, not measurements of any production system.*
