# Code Walkthrough: Circuit Breaker & Resilience Engine

This walkthrough maps [DESIGN.md](./DESIGN.md) to the `v1-basic` Java and Python implementations, traces a complete request lifecycle, states time/space complexity, explains how this project differs from [circuit-breaker](../circuit-breaker/), and outlines what `v2-extended` and `v3-optimized` add.

## Design-to-Code Mapping

| Design Component ([DESIGN.md](./DESIGN.md)) | Java (`java/v1-basic/`) | Python (`python/v1-basic/`) | Responsibility |
|---|---|---|---|
| Configuration | [`CircuitBreakerConfig.java`](./java/v1-basic/CircuitBreakerConfig.java) | [`circuit_breaker_config.py`](./python/v1-basic/circuit_breaker_config.py) | Immutable, validated settings: `failureThreshold`, `resetTimeoutMs`, `permittedCallsInHalfOpen`. |
| Time Source | [`Clock.java`](./java/v1-basic/Clock.java) | [`clock.py`](./python/v1-basic/clock.py) | Injectable millisecond clock so timeout checks never require sleeping in tests. |
| State Contract | [`CircuitBreakerState.java`](./java/v1-basic/CircuitBreakerState.java) | [`circuit_breaker_state.py`](./python/v1-basic/circuit_breaker_state.py) | State-pattern interface: `acquirePermission`, `onSuccess`, `onError`, `getStateName`. |
| Concrete States | [`ClosedState.java`](./java/v1-basic/ClosedState.java), [`OpenState.java`](./java/v1-basic/OpenState.java), [`HalfOpenState.java`](./java/v1-basic/HalfOpenState.java) | `ClosedState`, `OpenState`, `HalfOpenState` in [`circuit_breaker_state.py`](./python/v1-basic/circuit_breaker_state.py) | Encapsulate state-specific admission, consecutive failure counting, timeout expiry, and half-open probe permits. |
| Context / Proxy | [`CircuitBreaker.java`](./java/v1-basic/CircuitBreaker.java) | [`circuit_breaker.py`](./python/v1-basic/circuit_breaker.py) | Holds current state reference, performs atomic/locked compare-and-set transitions, and runs downstream callables outside any lock. |
| Rejection Error | [`CircuitBreakerOpenException.java`](./java/v1-basic/CircuitBreakerOpenException.java) | [`exceptions.py`](./python/v1-basic/exceptions.py) | Distinguishes fast-fail breaker rejections from underlying service exceptions. |
| Fallback Strategy | [`FallbackStrategy.java`](./java/v1-basic/FallbackStrategy.java) | [`fallback_strategy.py`](./python/v1-basic/fallback_strategy.py) | Strategy invoked on breaker rejection or downstream failure to return a degraded response. |
| Retry Strategy | [`RetryStrategy.java`](./java/v1-basic/RetryStrategy.java) | [`retry_strategy.py`](./python/v1-basic/retry_strategy.py) | Retries transient failures inside the circuit breaker before a failure is recorded. |
| Execution Wrapper | [`ExecutionWrapper.java`](./java/v1-basic/ExecutionWrapper.java) | [`execution_wrapper.py`](./python/v1-basic/execution_wrapper.py) | Decorator composing `CircuitBreaker`, `RetryStrategy`, and optional `FallbackStrategy`. |
| Demo Entry Point | [`CircuitBreakerEngineDemo.java`](./java/v1-basic/CircuitBreakerEngineDemo.java) | [`demo.py`](./python/v1-basic/demo.py) | Exercises retry recovery, tripping to `OPEN`, fallback execution, clock advance to `HALF_OPEN`, and recovery to `CLOSED`. |

### Concurrency Design Notes

- **No check-then-act race on `OPEN -> HALF_OPEN`:** When `OpenState` expires during `execute`, the winning thread atomically transitions to a new `HalfOpenState` with `initialPermitsConsumed = 1` already reserved (via `AtomicReference.compareAndSet` in Java, or a short state lock in Python). Concurrent threads that lose the transition race evaluate against the new `HalfOpenState` and are immediately rejected if no permits remain.
- **No lock held across downstream I/O:** Both Java and Python release synchronization before calling the user's callable, and record `onSuccess`/`onError` against the exact state instance that admitted the call so stale completions cannot overwrite a newer state.
- **Atomic failure counting:** `ClosedState` uses `AtomicInteger` in Java and a per-state `threading.Lock` in Python so concurrent failures across threads never lose increments.

## Worked Request Trace

Configuration: `failureThreshold = 3`, `resetTimeoutMs = 5000`, `permittedCallsInHalfOpen = 1`, `RetryStrategy.fixed(1)` (2 total attempts), fake clock starting at `t = 1000 ms`.

1. **Transient failure recovered by retry (`t = 1000 ms`):**
   - Caller invokes `ExecutionWrapper.execute(flakyAction)`.
   - `CircuitBreaker` is in `ClosedState`, admits the call, and runs `RetryStrategy.execute(flakyAction)`.
   - Attempt 1 raises `RuntimeException`; attempt 2 returns `"OK_AFTER_RETRY"`.
   - `ClosedState.onSuccess` resets `consecutiveFailures = 0`. State remains `CLOSED`.
2. **Three consecutive failures (`t = 1000 ms`):**
   - Call 1 fails -> `ClosedState.consecutiveFailures` becomes `1` (`CLOSED`).
   - Call 2 fails -> `ClosedState.consecutiveFailures` becomes `2` (`CLOSED`).
   - Call 3 fails -> `ClosedState.consecutiveFailures` reaches `3 >= failureThreshold` -> atomic transition to `OpenState(openedAtMillis = 1000)`. State is now `OPEN`.
3. **Fast-fail with fallback (`t = 1000 ms`):**
   - Caller invokes `ExecutionWrapper.execute(action, fallback)`.
   - `OpenState.isTimeoutExpired()` is `false` (`1000 - 1000 < 5000`), so `CircuitBreaker` throws `CircuitBreakerOpenException` without invoking `RetryStrategy` or `action`.
   - `ExecutionWrapper` catches the exception and returns `fallback.execute(cause)` (`"FALLBACK:CircuitBreakerOpenException"`).
4. **Reset timeout expires (`t = 6000 ms`):**
   - Fake clock advances by `5000 ms`. `6000 - 1000 >= 5000`, so the breaker transitions to `HalfOpenState` with 1 probe permit.
5. **Recovery probe (`t = 6000 ms`):**
   - Caller invokes `CircuitBreaker.execute(healthyAction)`.
   - `HalfOpenState` consumes the single permit; any concurrent second call fails fast with `CircuitBreakerOpenException`.
   - `healthyAction` returns `"RECOVERED"` -> `HalfOpenState.onSuccess` atomically transitions to a fresh `ClosedState(consecutiveFailures = 0)`.
   - Had the probe failed instead, `HalfOpenState.onError` would transition to a new `OpenState(openedAtMillis = 6000)`, restarting the `5000 ms` timer until `t = 11000 ms`.

## Complexity

| Operation | Time Complexity | Space Complexity | Notes |
|---|---|---|---|
| `CircuitBreaker.execute` (overhead) | `O(1)` | `O(1)` | Lock-free CAS in Java; brief uncontended lock in Python; downstream callable runs outside lock. |
| `ClosedState.onSuccess` / `onError` | `O(1)` | `O(1)` | Single atomic counter write/increment and optional CAS transition. |
| `OpenState.isTimeoutExpired` | `O(1)` | `O(1)` | Single `Clock.currentTimeMillis()` subtraction; never sleeps. |
| `HalfOpenState.acquirePermission` | `O(1)` amortized | `O(1)` | Atomic permit decrement (CAS loop in Java, lock in Python). |
| `ExecutionWrapper.execute` | `O(1 + maxRetries)` | `O(1)` | Bounded by configured retry attempts; short-circuits in `O(1)` when `OPEN`. |

## How to Run Demo and Tests

### Java (JDK 11+)

```bash
mkdir -p /tmp/circuit-breaker-engine-j
javac -d /tmp/circuit-breaker-engine-j 02-lld-projects/circuit-breaker-engine/java/v1-basic/*.java
java -cp /tmp/circuit-breaker-engine-j CircuitBreakerEngineDemo
```

With JUnit 5 console standalone jar:

```bash
mkdir -p /tmp/circuit-breaker-engine-jt
javac -cp /path/to/junit-platform-console-standalone.jar:/tmp/circuit-breaker-engine-j \
  -d /tmp/circuit-breaker-engine-jt \
  02-lld-projects/circuit-breaker-engine/java/tests/*.java
java -jar /path/to/junit-platform-console-standalone.jar \
  --class-path /tmp/circuit-breaker-engine-j:/tmp/circuit-breaker-engine-jt \
  --scan-class-path
```

### Python (Python 3.8+)

```bash
python3 02-lld-projects/circuit-breaker-engine/python/v1-basic/demo.py
python3 -m unittest discover 02-lld-projects/circuit-breaker-engine/python/tests -v
python3 -m pytest -q 02-lld-projects/circuit-breaker-engine/python/tests
```

## How This Differs from `circuit-breaker`

This repository contains two related projects that emphasize different interview angles:

| Aspect | `circuit-breaker-engine` (this project) | [`circuit-breaker`](../circuit-breaker/) |
|---|---|---|
| Failure Trigger | Consecutive failure count (`failureThreshold`) | Percentage failure rate over a sliding window (count-based in v1, rolling time buckets in v2/v3) |
| State Modeling | Explicit State-pattern classes (`ClosedState`, `OpenState`, `HalfOpenState`) with polymorphic `acquirePermission`/`onSuccess`/`onError` | Enum (`CircuitBreakerState`) switched inside `CircuitBreaker` |
| Resilience Composition | Dedicated `ExecutionWrapper` decorator combining `CircuitBreaker`, `RetryStrategy`, and `FallbackStrategy` | Direct `CircuitBreaker.execute(callable, fallback)` without a retry strategy |
| When to Prefer | Choose this variant when an interviewer emphasizes GoF patterns (State + Decorator/Proxy + Strategy), clean separation of retries vs breaker failures, and deterministic clock injection. | Choose `circuit-breaker` when an interviewer emphasizes failure-rate math, circular time-bucket sliding windows, and slow-call rate tracking. |

## What `v2-extended` and `v3-optimized` Add

- **`v2-extended`:** Retries with exponential backoff and capped jitter inside `ExecutionWrapper`, with the clock, the random source and the wait itself all injected; a retry is never spent on an OPEN breaker; and an ordered fallback chain whose named steps run until one answers, skipping a step that throws.
- **`v3-optimized`:** A bulkhead that caps concurrent calls and rejects the rest fast with its own exception, counted apart from breaker failures so shedding load never moves a breaker toward OPEN; and a registry of isolated named breakers with listeners for state-change events, including the lazy OPEN to HALF-OPEN promotion.
