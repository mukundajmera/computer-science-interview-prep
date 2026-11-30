# Circuit Breaker

> **See also:** [Circuit Breaker Engine](../circuit-breaker-engine/PROBLEM.md) - this project covers the classic three-state circuit breaker (CLOSED / OPEN / HALF_OPEN) with sliding-window thresholds; the engine sibling widens the scope to a general resilience wrapper around arbitrary callables with fallback responses.

## Problem Statement

Design a Circuit Breaker engine that monitors external service calls, tracks failure rates and slow call rates, and automatically prevents subsequent calls to a failing service to prevent cascading failures.

The system should support a state machine with three main states: `CLOSED`, `OPEN`, and `HALF_OPEN`. When the circuit is closed, calls flow through normally. If the failure rate or slow call rate exceeds a configured threshold within a sliding window (count-based or time-based), the circuit transitions to the `OPEN` state.

In the `OPEN` state, calls are immediately rejected (fast-fail) without invoking the target service. After a configured wait duration, the circuit transitions to the `HALF_OPEN` state, allowing a limited number of test calls to pass through. If these test calls succeed, the circuit resets to `CLOSED`. If they fail, it reverts to `OPEN`.

## Requirements

### Core Requirements
1. **State Machine Management**: Implement the `CLOSED`, `OPEN`, and `HALF_OPEN` states with correct transition logic.
2. **Metric Aggregation**: Support sliding window aggregations to track total calls, failed calls, and slow calls.
3. **Thresholds**: Allow configuring failure rate thresholds and slow call duration thresholds (e.g., failure rate > 50%, or 50% of calls take longer than 1 second).
4. **Fast-Fail Mechanism**: The circuit breaker itself must reject calls quickly when `OPEN` and should not count its own rejections as backend failures.
5. **Fallback Support**: Provide a fallback decorator or mechanism to return default responses when the circuit is `OPEN` or the backend fails.

### Extended Requirements
1. **Time-Based Sliding Window**: Instead of just a fixed count of recent calls, support a rolling time window (e.g., last 10 seconds).
2. **Concurrency**: Ensure that state transitions and metric updates are thread-safe and performant in a multi-threaded environment.
3. **Events & Monitoring**: Emit state transition events and metrics for observability.

### Contract Limitations
1. **Scope Limit**: Version-specific APIs and deterministic fixture inputs/expected outputs are fixed before implementation; no production/security promise is inferred.

## Why This Is Hard
- The state machine is small; the concurrency around it is not. Transitions must be atomic while call outcomes stream in from many threads.
- The metrics are a policy surface disguised as counters. What counts as a failure, what counts as slow, and how much evidence is enough are design decisions, not implementation details.
- Recovery is adversarial: the moment the wait duration expires, real traffic is already queued, and a naive HALF_OPEN turns that queue into a stampede.

## Clarifications to Ask First
- Count-based or time-based window? The requirements allow either; the v3 code implements the time-based form.
- Which outcomes count as failures? Exceptions, specific status codes, slow calls, or a configurable predicate?
- What does a rejected call return? A thrown exception, or a caller-supplied fallback?
- How many calls may test the half-open state, and is recovery binary or staged?

## End-to-End Scenario
1. The breaker is CLOSED; calls flow through and each outcome updates the current time bucket.
2. The backend starts timing out. Failure and slow-call counts climb; once the window passes the configured threshold (past the minimum-call floor), the state machine flips to OPEN.
3. New calls fast-fail immediately, throwing `CircuitBreakerOpenException`, which is excluded from the metrics; callers see their fallback instead.
4. The wait duration elapses. One caller wins the atomic transition to HALF_OPEN and its call goes through as a probe; the rest keep failing fast.
5. The probe succeeds, the circuit resets to CLOSED, and the buckets begin a fresh window. Had it failed, the state would revert to OPEN with a new wait.

## Design Constraints
- No external libraries: Java 11+ standard library only; atomics and locks come from `java.util.concurrent`.
- Determinism: time is injected (the v3 `CircuitBreaker` accepts a `LongSupplier` clock) so tests never sleep.
- Bounded memory: the time window is a fixed circular array of buckets, allocated once.
- One dependency, one breaker: each downstream service gets its own instance and configuration.

## Version Scope
- The baseline is a single-node, in-process breaker with count-based or time-based windows, per the requirements.
- Distributed state, background health probing, and staged recovery are follow-up extensions, not baseline scope.

## How to Frame the Answer
Lead with the state machine, then immediately name the two policies that make it real: attribution (what counts as a failure) and evidence (how much before acting). The states are the easy part; the policies are the interview.
