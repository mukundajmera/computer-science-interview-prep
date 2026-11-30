# Follow-Up Questions

## 1. How would you distribute the Circuit Breaker state across a cluster?

In a distributed environment, each application instance typically maintains its own local circuit breaker state. This is because the circuit breaker protects the local resource pool and network connection.

However, if you want a global view, you could use a centralized store like Redis to aggregate metrics. This introduces latency and a single point of failure. A hybrid approach is to maintain local state but asynchronously gossip or push metrics to a central coordinator that can optionally force local circuit breakers to open if the global failure rate is high. *(Note: This is an unimplemented extension in this codebase).*

- *Expected direction:* local breakers stay the default because the thing being protected, the local connection pool and thread budget, is local; a global view is coordination on top, not a replacement.

## 2. How can we optimize the time-based window for extremely high throughput?

Instead of using a bucket-based sliding window which requires synchronization to shift buckets, we can use an exponentially decaying reservoir or probabilistic data structures.

Alternatively, we can use thread-local accumulators. Each thread aggregates its own successes and failures, and a background thread periodically sweeps and aggregates these thread-local counters into the global state. This eliminates contention entirely during the critical path of execution. *(Note: Thread-local accumulation is an unimplemented extension).*

- *Expected direction:* the optimization trades accuracy for contention: decaying reservoirs and thread-local counters both approximate, and the candidate should say what approximation is acceptable for a failure-rate decision.

## 3. How do you handle different types of exceptions?

Not all exceptions should trigger the circuit breaker. For example, a `400 Bad Request` indicates a client error, not a backend failure. A `503 Service Unavailable` or an `IOException` indicates a backend issue.

We can enhance the configuration to accept a list of exceptions to ignore or a custom predicate (e.g., `Predicate<Throwable>`) to evaluate whether an exception should be counted as a failure. *(Note: Advanced exception filtering beyond `CircuitBreakerOpenException` is an unimplemented extension).*

- *Expected direction:* the predicate belongs in configuration so the policy (what counts as a failure) is separable from the mechanism (the state machine).

## 4. How do you prevent the half-open state from being starved?

If traffic is very light, a long time can pass before any call arrives to test the half-open circuit, leaving the service effectively down despite being healthy.

An interviewer may suggest a background probe: a scheduled task that performs a health check call after the wait duration instead of waiting for organic traffic. The trade-off is that the probe must be clearly separated from real traffic in the metrics, or it pollutes the failure rate. *(Note: Background probing is an unimplemented extension).*

- *Expected direction:* probes move recovery from reactive to active, at the cost of synthetic calls against a possibly still-failing backend.

## 5. How do you handle a slow-call rate that is high while the failure rate is low?

A backend that answers every request but always takes five seconds is healthy by failure counting and broken for the user. The slow-call threshold exists for exactly this: a slow call is recorded separately from a failure, and a high slow-call rate trips the circuit even with zero errors.

- *Expected direction:* the two rates are independent signals; tripping on either one is what makes the breaker protect latency as well as availability.

## 6. How would you make recovery gradual instead of binary?

A single successful probe flipping the circuit straight to CLOSED can readmit full traffic to a backend that recovered for one request. Gradual recovery admits a growing share of traffic: one probe, then ten percent, then half, promoting to the next stage only while results stay healthy.

- *Expected direction:* this generalizes HALF_OPEN from one test call to a schedule of permitted-call ceilings; the mechanism is the same atomic counter, just with stages. *(Note: Staged recovery is an unimplemented extension; the baseline permits a fixed limited number of test calls.)*

## 7. How do you configure the breaker for a dependency with seasonal traffic?

Thresholds tuned for peak traffic either flap constantly at trough (too little evidence per window) or react too slowly at peak. Options include adjusting the minimum-call floor with traffic volume, lengthening the window at low volume, or accepting that the breaker stays effectively off at trough.

- *Expected direction:* the configuration is a function of expected load, and saying so explicitly is the answer; static global thresholds are the trap.

## Mid vs Senior vs Staff
- **Mid** probes configuration: thresholds, window type, fallback wiring.
- **Senior** probes concurrency and metrics: bucket shifting, atomic transitions, self-rejection exclusion.
- **Staff** probes policy: which exceptions count, whether slow-but-successful is a failure, and when local state is the wrong scope.

## Probes Worth Volunteering
- The injected `LongSupplier` clock: determinism in tests comes from owning time, not from sleeping.
- The minimum-call floor: a failure rate computed on three calls is noise; thresholds should only apply past a sample floor.
- Fallback discipline: a fallback that silently hides real data loss converts an availability problem into a correctness problem, which is harder to see.

## Questions to Ask Back
- "Is this breaker protecting one dependency or many?" Each downstream deserves its own circuit; a shared breaker lets one bad dependency darken all of them.
- "What does a rejected call return to the user?" The fallback is part of the contract: cached data, a default, or an honest error.
- "Who watches the breaker?" State transitions should emit events, per the extended requirements, or the team learns about outages from users.

## Beginner vs Staff
A beginner implements the three states. A Staff candidate implements the policies around them: what counts as a failure, what counts as slow, how much evidence is enough, and who may test a recovering backend.
