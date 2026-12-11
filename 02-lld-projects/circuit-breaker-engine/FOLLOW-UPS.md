# Follow-up Questions: Circuit Breaker Engine

Once a candidate has completed the core implementation, these follow-up questions can be used to probe their understanding of advanced resilience concepts and distributed systems.

## 1. Sliding Window vs. Consecutive Failures

*   **Question:** Right now, your circuit breaker trips based on *consecutive* failures. If a service succeeds 100 times, fails 4 times, succeeds 1 time, and fails 4 times, a breaker configured for 5 consecutive failures won't trip, even though the error rate is high. How would you modify your design to trip based on an *error rate* (e.g., > 50% failures in the last 10 seconds)?
*   **What to look for:** Look for discussions about sliding windows. A strong candidate will mention time-based sliding windows (using a circular array of buckets representing seconds) or count-based sliding windows. They should recognize that calculating percentages requires tracking both successes and failures within that window, and they must address the increased complexity of thread-safe counter aggregation across window buckets.
*   **Expected direction:** the window needs a minimum-call floor: a 100% failure rate over three calls is noise, and the breaker that trips on it will flap all day.

## 2. Dynamic Configuration

*   **Question:** In production, we don't want to restart the application just to change the `failureThreshold` or `resetTimeout`. How would you make these configurations dynamic so they can be updated at runtime?
*   **What to look for:** They should suggest making the `CircuitBreakerConfig` mutable (in a thread-safe way) or allowing the context to swap out the config object atomically (e.g., using `AtomicReference<CircuitBreakerConfig>`). They should discuss how a change to the config affects the *current* state (e.g., if the timeout is shortened while the circuit is OPEN, should it immediately transition to HALF-OPEN?).
*   **Expected direction:** the clean answer is that config applies at the next evaluation, not retroactively; an atomic reference swap means in-flight calls see one consistent config.

## 3. The Bulkhead Pattern

*   **Question:** Even with a circuit breaker, if a service is slow (but not throwing errors), it can still tie up all our application's threads waiting for responses, causing a localized outage. How can we protect against this resource exhaustion?
*   **What to look for:** The candidate should identify the Bulkhead pattern. They should explain how limiting the number of concurrent executions allowed through the circuit breaker (e.g., using a `Semaphore` or a bounded thread pool) prevents one slow dependency from consuming all available system resources.
*   **Expected direction:** the two patterns protect against different failures: the breaker against an erroring dependency, the bulkhead against a slow one; a healthy-but-slow service never trips a breaker.

## 4. Exception Filtering (Ignore vs. Record)

*   **Question:** Not all exceptions mean the upstream service is failing. For example, if we call an API and get a `400 Bad Request` because we sent invalid data, that's our fault, not the upstream service's fault. How would you alter your design to only count certain exceptions (like timeouts or 500s) as failures?
*   **What to look for:** They should propose modifying the configuration to accept a predicate or a list of classes (`Predicate<Throwable> recordException`). In the execution loop, before calling `onError`, they would check if the thrown exception matches the predicate. If it doesn't, they might call `onSuccess` (since the service successfully responded, even if it was a 400) or simply ignore it for tracking purposes.
*   **Expected direction:** the predicate belongs in configuration so the policy (what counts as failure) is separable from the mechanism (the state machine); the breaker's own fast-fail exception must always be excluded.

## 5. Distributed Circuit Breakers

*   **Question:** We have 50 instances of our application running. Each instance maintains its own in-memory circuit breaker. This means if a dependency goes down, all 50 instances have to hit it and fail independently before they all open their breakers. How would you design a *distributed* circuit breaker where the state is shared across all instances?
*   **What to look for:** This shifts the discussion to High Level Design (HLD). They should mention external storage (like Redis) for tracking failures. They must identify the massive latency and scalability issues of checking Redis *synchronously* on every request. A strong answer involves an asynchronous model: instances publish their metrics to a centralized service, which computes the state and broadcasts it back (or instances poll it asynchronously), sacrificing strict consistency for performance.
*   **Expected direction:** local breakers stay the default because what they protect, the local thread pool and connection budget, is local; the distributed layer is coordination on top, not a replacement.
## 6. Gradual Recovery

*   **Question:** A single successful test call flips your breaker straight back to CLOSED, readmitting full traffic to a service that recovered for exactly one request. How would you make recovery gradual?
*   **What to look for:** A staged HALF-OPEN: admit a small fixed number of probes, require several consecutive successes before closing, and revert to OPEN on any failure during the stage. The mechanism is the same atomic counter with a higher bar.
*   **Expected direction:** recovery speed is a policy knob; the candidate should name the trade (slower recovery versus re-stampeding a fragile service) rather than picking one silently.

## 7. Observability

*   **Question:** How would you know, in production, that your circuit breaker just opened?
*   **What to look for:** State-transition events emitted from the breaker (a listener or callback interface), plus metrics: current state, failure rate, rejection count. Alerts key off transitions, dashboards off rates.
*   **Expected direction:** the breaker is often the first component to know a dependency is dying; if it stays silent, the team learns from users instead.

## Mid vs Senior vs Staff
- **Mid** probes mechanism: sliding windows, config mutability, exception predicates.
- **Senior** probes composition: breaker plus bulkhead, retry interaction, fallback injection.
- **Staff** probes scope: what stays local in a fleet, what the consistency trade of shared state buys, and when a breaker is the wrong tool entirely.

## Variants and Extensions

The unit's [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) section "What `v2-extended` and `v3-optimized` Add" describes what those folders actually contain:
- `v2-extended` retries with exponential backoff and capped jitter, keeps a retry off an OPEN breaker, and runs an ordered fallback chain.
- `v3-optimized` adds a bulkhead that rejects excess calls with its own exception, and a registry of isolated named breakers with listeners for state-change events.

Two ideas from an earlier version of this doc were never built and are not promises of work in progress: classifying exceptions so client 4xx errors are ignored while 5xx errors and timeouts count, and requiring a configurable `successThreshold` of consecutive probe successes in `HalfOpenState` before closing. Sliding-window failure-rate tripping and striped metrics counters were dropped when v3 shipped the bulkhead and the registry instead.

## Probes Worth Volunteering
- Consecutive-failure counting blinds the breaker to high error rates interleaved with successes; the sliding window is the fix and the added complexity is in thread-safe bucket aggregation.
- The half-open probe must be an atomic transition: one thread tests, the rest keep failing fast.
- A retry loop that bypasses the breaker on later attempts silently defeats it; every attempt consults the state.

## Questions to Ask Back
- "What does a rejected call return to the user?" The fallback contract (cached data, default, honest error) shapes the API.
- "Is the protected dependency shared or per-instance?" Shared dependencies are where the distributed question becomes real.

## Beginner vs Staff
A beginner implements the three states. A Staff candidate implements the policies around them: what counts as failure, how much evidence trips, how many may probe, and who is protected from whom.
