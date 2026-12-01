# Common Pitfalls: Circuit Breaker Engine

When implementing a Circuit Breaker, developers frequently encounter several specific challenges and traps.

## 1. Concurrency Bugs in State Transitions

The most common failure point is handling state transitions under heavy concurrent load.

*   **The "Thundering Herd" in Half-Open:** When the timeout expires in the `OpenState`, the next request should transition the breaker to `HalfOpenState`. However, if 100 threads are waiting and they all check `hasTimeoutExpired()` simultaneously, they might all evaluate it as true before the state is updated. If the implementation doesn't use atomic operations (like compare-and-swap) to change the state to Half-Open, *all 100* threads might be allowed through as "test" requests, defeating the purpose of the Half-Open state.
*   **Lost Updates on Counters:** In the `ClosedState`, using `failures++` without synchronization in Java/C++ (or equivalent non-atomic increments) will lead to lost updates under load. The threshold might be 10, but 15 failures might pass through before the breaker trips because threads overwrote each other's increments.

## 2. Blocking Calls in the Circuit Breaker Logic

The Circuit Breaker is meant to *prevent* resource exhaustion, so its internal logic must be exceptionally fast and non-blocking.

*   **Using `Thread.sleep()` in Open State:** A critical mistake is making the `OpenState` actively wait (e.g., sleeping the thread) until the timeout expires. The `OpenState` must fail *immediately* (fail-fast) if the timeout hasn't expired. It should only check a timestamp, not block the calling thread.
*   **Heavy Locking:** Wrapping the entire `execute()` method in a giant `synchronized` block ensures safety but serializes all requests. If the underlying service takes 50ms, a synchronized circuit breaker will only process 20 requests per second across the entire application, creating a massive artificial bottleneck.

## 3. Swallowing Exceptions

When the Circuit Breaker wraps a call, it must be careful about how it handles exceptions thrown by the underlying service.

*   **Losing the Original Error:** If the underlying service throws an `IOException` (e.g., Connection Refused), the circuit breaker needs to record the failure but must *re-throw* that `IOException` to the caller. If the wrapper catches it and throws a generic `RuntimeException` without preserving the original cause, debugging the upstream issue becomes impossible.
*   **Not Differentiating Failure Types:** In a real-world scenario (though often outside the scope of a basic interview implementation), not all exceptions should trip the breaker. A `400 Bad Request` (client error) usually shouldn't count towards the failure threshold, whereas a `500 Internal Server Error` or a Timeout should.

## 4. Penalizing the Backend for the Breaker's Own Rejections

A subtler counter bug: when the circuit is OPEN, the breaker rejects calls by throwing its own fast-fail exception. If the execution wrapper's catch-all routes that exception into `onError`, every rejected call inflates the failure count.

*   **The Deadlock Trace:** Failure rate trips the breaker to OPEN. Rejected calls keep feeding `onError`, so the window stays saturated with "failures". A HALF-OPEN probe succeeds, but the metrics still show a failing service, so the breaker re-opens. The circuit can never close.
*   **Fix:** Exclude the breaker's own fast-fail exception explicitly before recording (`if (!(e instanceof CircuitBreakerOpenException)) onError(...)`). Fast-fail rejections are the gateway's decision, not the backend's failure.
*   **Validation:** drive the circuit OPEN, fire traffic through it, let one probe succeed; the circuit closes on the strength of that success alone.

## 5. Tight Coupling

*   **Hardcoding Fallbacks:** Hardcoding the fallback logic directly inside the `execute` method makes the circuit breaker useful for only one specific use case. The fallback logic should be injected (Strategy Pattern) so the breaker remains generic.
*   **Mixing State Logic:** Putting all the logic for counting, timeouts, and execution inside a single monolithic `CircuitBreaker` class makes the code complex and brittle. Failing to use the State pattern makes adding new states or modifying transition logic very difficult.

## 6. Thresholds Without a Minimum-Call Floor

*   **The Flapping Breaker:** With rate-based thresholds, the first two calls of a quiet window both fail: 100% failure rate, circuit opens. Traffic is fine; the sample was noise. The breaker flaps between OPEN and HALF-OPEN all morning.
*   **Fix:** Only evaluate failure and slow-call rates once the window holds a configured minimum number of calls.
*   **Validation:** a window with two calls, both failing, does not open the circuit; the same failure pattern past the floor does.

## Pattern Across the Six
Every pitfall is a policy error wearing a mechanical costume: who gets charged for a rejection, how much evidence is enough, who may test recovery, and whether protection itself becomes the bottleneck. The state machine is three lines; these are the circuit breaker.

## Interview Recovery Moves
- Caught on the thundering herd: name the atomic compare-and-set on the OPEN-to-HALF-OPEN transition and the thread count that can win it: exactly one.
- Caught on blocking: the OPEN state checks a timestamp and returns; it never waits.
- Caught on swallowed exceptions: record, re-throw with the original cause, and filter by a configured predicate.
- Caught on the deadlock trace: exclude the fast-fail exception from metrics, one line, and say why it deadlocks otherwise.

## How to Catch Each in a Review
- **State transitions:** find the OPEN-to-HALF-OPEN write; a check-then-act instead of one atomic operation is the herd.
- **Blocking:** any `sleep` or wait inside the state logic; the OPEN path should be a timestamp comparison and a return.
- **Exception handling:** find every catch in `execute`; each should record (with the predicate and the self-rejection exclusion) and re-throw with the cause.
- **Counters:** every increment under concurrency should be atomic; `failures++` is the lost-update tell.
- **Coupling:** the fallback is a parameter, not a body; the states are objects, not branches.

## Beginner vs Staff
A beginner's breaker trips. A Staff candidate's breaker trips for the right reasons: never on its own rejections, never on noise, never while holding a lock that turns protection into the outage.