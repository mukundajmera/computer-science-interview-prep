# Strong Answer: API Gateway

## Core Architecture and Principles

**Say:** "To design the API Gateway, I've structured it around three main responsibilities: Request Routing, a Filter Chain for cross-cutting concerns, and Circuit Breaking for resiliency.

The core flow is built around a Chain of Responsibility pattern. When a request arrives, it first traverses a list of Pre-Filters. This allows us to handle concerns like Authentication and Rate Limiting centrally. If any Pre-Filter fails the request—for instance, returning a 429 Too Many Requests—the gateway short-circuits, skipping backend dispatch entirely. Crucially, I've designed the `handle` method to apply Post-Filters in reverse order regardless of whether the request succeeded or short-circuited. This ensures that features like request duration logging are accurately captured for all traffic. Note that this implementation represents an interview proof-sketch/simulation and is not a deployment-ready system."

## Resiliency and State Management

**Say:** "For resiliency, I integrated a Circuit Breaker pattern directly at the dispatch layer. The Circuit Breaker tracks consecutive failures and flips to an OPEN state to protect struggling backends.

A critical design decision I made here is isolating gateway-generated errors from backend errors. If the Rate Limiting filter rejects a request, that 429 response does not increment the backend's failure count. We only want to penalize the backend for actual dispatch failures like 500 errors or timeouts.

To handle concurrency, especially in the Rate Limiter and Circuit Breaker, I utilized thread-safe primitives. The Circuit Breaker uses atomic variables to manage its state transitions safely, ensuring that when the reset timeout expires, an atomic compare-and-set allows exactly one request through in the HALF_OPEN state, preventing a thundering herd against a recovering backend. This creates a coherent path from simple beginner routing to staff-level concurrent state management."

## Time-Boxed Plan (45 minutes)
- **0-10m:** Routing plus the request/response model; the v3 code keeps both as static classes on `ApiGateway` with headers, body, and an attributes map.
- **10-25m:** Pre-filter chain (auth then rate limiting), short-circuit semantics, and post-filters on every exit.
- **25-35m:** The breaker at the dispatch layer with the attribution rule and the atomic HALF_OPEN probe.
- **35-45m:** Concurrency walkthrough and the extension menu (retries, deadlines, transforms).

## Facts to Have on Call
- Filter order is the contract: authentication precedes protected routing; rate limiting returns 429; logging is a post-filter.
- Post-filters run on short-circuits, in reverse order, or rejected traffic vanishes from metrics.
- Only 5xx and timeouts count against the backend; 401/429 are client outcomes.
- The HALF_OPEN probe is a single atomic compare-and-set; one thread tests, the rest keep failing fast.

## Failure Mode to Volunteer
A client sends bad credentials in a loop. With naive wiring, each 401 counts as a backend failure, the breaker opens, and the healthy backend goes dark for everyone. The fix is attribution: the breaker wraps only the dispatch call.

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| In-memory sliding window | Single-node only | Out-of-scope clause says single-node; distributed is a named extension. |
| Per-client locks in the limiter | Lock map grows with distinct clients | Buckets are bounded by active clients and timestamps are evicted per window. |
| One-probe HALF_OPEN | Recovery is slower under load | The alternative is a herd against a service that just failed. |

## What Not to Claim
- No distributed rate limiting; the in-memory window is per node.
- No payload transformation beyond headers and status codes.
- No production or security promise; this is a proof sketch with deterministic fixtures.

## Questions to Expect and One-Line Answers
- *Why does the breaker wrap only dispatch?* "Because the backend should never pay for the gateway's own decisions."
- *Why post-filters on short-circuits?* "Rejected traffic is the traffic you most need to measure."
- *Why one probe in HALF_OPEN?* "A recovering backend earned the right to be tested gently; a herd is just another outage."

## Diagram to Sketch
Client request, then a vertical chain: auth, rate limit, dispatch wrapped by the breaker, backend. A side arrow from every stage curves back through the post-filters. The picture shows the funnel: one exit, post-filters attached to it.

## Vocabulary That Lands Well
Say "attribution", "short-circuit", "fail fast", and "probe". Each word signals you know which outcome belongs to which component, which is the whole design.

## Closing Line
"A gateway is an attribution engine: every outcome has exactly one owner, and every component here exists to keep the accounting honest."
