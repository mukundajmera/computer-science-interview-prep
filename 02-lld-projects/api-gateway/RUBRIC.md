# Grading Rubric: API Gateway

## Core Functionality (0-7 points)

- **L4 (Intuitive minimum example):** Basic prefix-based routing works; can dispatch to a backend handler via `handle(Request)`. Implements a filter chain that can successfully short-circuit requests (e.g., authentication).
- **L5 (Trade-offs):** Filter chain supports both pre and post filters (e.g., logging duration). Implements stateful filters like rate limiting and correctly handles edge cases (e.g., missing headers). Explains trade-offs of in-memory sliding window versus distributed token bucket.
- **L6/L7 (Optional failure trace with assumptions):** Identifies race conditions in rate limiting and circuit breakers. Implements fine-grained locking and atomic state transitions to prevent thundering herd problems during HALF_OPEN recovery. Distinguishes proof sketch simulation from a fully deployed, distributed rate-limited system.

## Resiliency and Circuit Breaking (0-3 points)

- **0 points:** No circuit breaker implemented.
- **1 point (L4):** Circuit breaker tracks failures and transitions to an OPEN state, failing fast.
- **2 points (L5):** Circuit breaker correctly transitions to HALF_OPEN after a timeout and can recover back to CLOSED. Uses thread-safe primitives.
- **3 points (L6/L7):** Circuit breaker explicitly differentiates between gateway-generated errors (like 429) and backend errors (like 500 or timeouts), ensuring the backend is not penalized for gateway rejections.

## Weak vs Strong Signals
- **Routing:** weak answers match paths with string startsWith and no 404 discipline; strong answers define invalid-route and cancellation behavior per the requirements.
- **Filter chain:** weak answers apply post-filters only on success; strong answers run them on short-circuits too, in reverse order.
- **Rate limiting:** weak answers lock globally and leak timestamps; strong answers lock per client bucket and evict before deciding.
- **Resiliency:** weak answers count every non-200 against the backend; strong answers wrap only the dispatch call and record only 5xx and timeouts.

## Red Flags
- Breaker state advanced by filter-generated responses.
- A HALF_OPEN transition that any number of threads can win simultaneously.
- A rate limiter whose memory grows with traffic history.
- Retry logic that bypasses the breaker on later attempts.

## Mid-Interview Probes
- An unauthenticated burst hits a healthy backend's route: what is the breaker's failure rate afterward, and why?
- Auth rejects a request: list every filter that still runs, in order.
- The reset timeout expires with fifty requests queued: how many reach the backend, and which line guarantees it?

## Anchoring a Score
Score the resiliency points on the attribution rule (gateway errors versus backend errors); it is the difference between a breaker that protects and one that amplifies.

## Common Borderline Calls
- Post-filters implemented but skipped on short-circuit: treat as a filter-chain correctness gap, not a metrics nicety.
- A breaker that counts all non-2xx as failures: resiliency capped at 1 point regardless of how clean the transitions are.

Rubric scores and band thresholds are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Evidence to Ask For
- A walkthrough of one short-circuited request, filter by filter, including which post-filters run.
- The guard that keeps filter responses out of the breaker's failure count.
- The eviction line in the rate limiter and the atomic line in the HALF_OPEN transition.
- One concurrency scenario narrated end to end: two clients, one bursting, one calm.

## Calibration Notes
- A solution can score full resiliency points with a count-based window; the L6/L7 difference is attribution discipline, not window sophistication.
- Missing post-filters on short-circuits caps the core functionality score because metrics correctness is part of the contract, not polish.

## Beginner vs Staff
A beginner chains if-statements around a proxy call. A Staff candidate designs the attribution rules first: which outcomes count against the backend, which against the client, which against the gateway, and then the breaker, the limiter, and the filters are just the enforcement of those rules.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
