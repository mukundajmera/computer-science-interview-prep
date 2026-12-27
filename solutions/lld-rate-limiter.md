# 🏆 Coach Answer: Rate Limiter — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute
Design an in-memory rate limiter that enforces per-client request quotas with predictable behavior under concurrency and a clear path to distributed enforcement. It evaluates allow/deny decisions per client key, supports multiple algorithms (`TokenBucket`, `SlidingWindowLog`, `SlidingWindowCounter`), and returns structured metadata (`remaining`, `retry_after`, `reset_at`). For example, a token bucket with capacity 10 and refill rate 5 tokens/second allows a 10-request burst, denies the 11th with ~200 ms wait, and refills to 10 after 2 idle seconds.

## Requirements to confirm
- **Functional:** Evaluate `allow`/`deny` per client key and policy, support endpoint-specific overrides and scope composition (global, tenant, client, endpoint), and return `RateLimitResult` metadata.
- **Non-functional:** O(1) hot-path decisions and O(1) per-client memory for Token Bucket and Sliding Window Counter, thread-safe atomic updates in `v3-optimized`, deterministic local testing (handling clock rollback and idle refill), and explicit failure policy (`fail-open`, `fail-closed`, or hybrid).

## Core design
`RateLimiter` is the public entry point, delegating limit math via the Strategy pattern to `RateLimitAlgorithm` (`tryAcquire`, `getRemainingRequests`) and selecting policies via `RateLimitConfig`. Each client key maps to mutable `ClientState` (`TokenBucketState` or `SlidingWindowCounterState`) and returns a `RateLimitResult` (`allowed`, `remaining_tokens`, `reset_time_ms`). Across versions, `v1-basic` implements single-threaded Token Bucket; `v2-extended` adds the Strategy contract and Sliding Window Log (deque of timestamps); and `v3-optimized` adds Sliding Window Counter (weighted previous-window overlap + current count) plus thread-safe updates using optimistic locking (`AtomicReference.compareAndSet` in Java) to prevent check-then-act races.

## Key trade-offs
- **Sliding Window Counter vs. Sliding Window Log:** Sliding Window Counter uses O(1) memory per client via weighted overlap (e.g., `80 * 0.5 + 55 = 95` at 30 s into a 60 s window) at the cost of approximate boundary counts, whereas Sliding Window Log is exact but takes O(N) memory for limit N.
- **Optimistic CAS (`compareAndSet`) vs. coarse-grained locks:** Lock-free CAS on `TokenBucketState` avoids lock contention on hot keys, though high-contention keys may retry the CAS loop.
- **Fail-open vs. fail-closed on dependency outage:** Allowing requests through when a remote cache or limiter subsystem is down protects core service availability, trading temporary quota enforcement for uptime.

## Failure modes and follow-ups
- **Concurrent burst contention:** With frozen monotonic time, burst capacity B, and 8 concurrent contenders, atomic updates must admit exactly `min(B, requests)` and never deduct tokens on rejected requests.
- **Clock rollback or invalid inputs:** Clock rollback must safely keep current token counts without granting extra quota, and empty client keys or invalid configs must raise `ValueError` / `IllegalArgumentException`.
- **Single-node to distributed scaling:** Moving from in-memory maps to Redis requires atomic Lua scripts so multi-node deployments preserve exact burst and no-over-admission guarantees.

## Go deeper
[STRONG-ANSWER.md](../02-lld-projects/rate-limiter/STRONG-ANSWER.md)
