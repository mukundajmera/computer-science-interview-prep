# Pitfalls: API Gateway

## Common Mistakes

### Penalizing Backends for Client Errors
A common mistake when integrating circuit breakers is to wrap the entire `handle()` method or include filter responses (like 401 Unauthorized or 429 Too Many Requests) as failures against the backend. This causes the circuit breaker to trip due to bad client behavior, rendering the healthy backend inaccessible to good clients. The circuit breaker must only wrap the actual dispatch call and only record 5xx errors or timeouts. Code counterexample: If `backendRes.statusCode >= 500` is missing and it triggers on `429`.
- **Validation:** flood the gateway with unauthenticated requests; the backend's breaker must stay CLOSED throughout.

### Not Applying Post-Filters on Short-Circuits
When a pre-filter (like an Auth filter) rejects a request, some implementations just return the response directly, skipping the post-filters. This results in lost metrics and missing logs for rejected requests. The `handle()` method must catch the short-circuited response and pass it through the post-filters in reverse order before returning via `applyPostFilters(request, response)`.
- **Validation:** reject a request at auth and confirm the logging post-filter still records duration and status.

### Coarse-Grained Locking in Rate Limiters
Using a single global lock for the entire rate limiting filter creates a severe bottleneck. Thread-safe implementations should use fine-grained locking, such as a concurrent hash map for the client buckets, and lock only at the specific client's bucket level (`clientLocks.computeIfAbsent`) when appending timestamps.
- **Validation:** concurrent load from many distinct clients shows throughput scaling; one client's burst never stalls the others.

### Unbounded In-Memory State
In the rate limiting filter, appending timestamps indefinitely without cleaning up old ones will lead to memory leaks. Implementations must proactively remove timestamps that fall outside the sliding window before making a rate limit decision (`clientRequests.removeIf(t -> now - t >= windowMillis)`).
- **Validation:** sustained traffic leaves the map size flat; expired timestamps are gone before the decision, not after the crash.

### Mismanaging Circuit Breaker State Transitions
Failing to handle the `HALF_OPEN` state atomically can lead to a "thundering herd" problem where multiple concurrent threads see the timeout has passed and all attempt to test the backend simultaneously. State transitions from `OPEN` to `HALF_OPEN` must use atomic compare-and-set operations (`state.compareAndSet(State.OPEN, State.HALF_OPEN)`) to ensure only one test request is allowed through.
- **Validation:** after the wait duration with many queued requests, exactly one probe reaches the backend.

### Ignoring the Bounded Request Body
The requirements call for request validation with a bounded body size, but it is easy to leave the filter reading the whole payload into memory before checking. A gateway that materializes unbounded bodies can be taken down by a single oversized request, and the failure looks like a routing bug rather than a validation miss.
- **Validation:** send a body past the configured limit and confirm rejection happens before allocation, with the post-filters still recording the rejection.

## Pattern Across the Five
Each pitfall misattributes an outcome: client errors billed to the backend, rejections hidden from metrics, one client's cost billed to all clients, or one probe's permission granted to a herd. The gateway's whole job is correct attribution.

## How to Catch Each in a Code Review
- **Penalizing backends:** find the failure-recording call and check its guard; anything that fires on filter-generated responses is wrong.
- **Skipped post-filters:** trace every `return` in `handle()`; each path should funnel through the post-filter stage before the client sees a response.
- **Coarse locking:** one lock object guarding all clients' buckets, or `synchronized` on the filter entry point.
- **Unbounded state:** a timestamp append with no matching eviction in the same decision path.
- **Half-open herd:** an `OPEN`-to-`HALF_OPEN` transition written as a read-check-act instead of a single compare-and-set.

## Interview Recovery Moves
- Caught on attribution: restate the rule (only dispatch outcomes count against the backend) and move the recording call inside the dispatch wrapper.
- Caught on short-circuit metrics: route every exit through the post-filter stage; show the rejected request appearing in the log.
- Caught on the herd: name the atomic primitive you would use and the thread count that can win it (exactly one).

## Prevention Checklist While Designing
1. Draw the boundary between gateway errors and backend errors before writing the breaker.
2. Decide the exit funnel first: one path out of `handle()`, post-filters attached to it.
3. Bound every in-memory structure at design time; say what evicts and when.
4. Mark each state transition as atomic or not; the unmarked ones are where the herd lives.

## Beginner vs Staff
A beginner's gateway works on the happy path and misattributes everything else. A Staff candidate's tests are a list of attribution cases: who caused this response, who should be charged, and which component enforces the charge.

## Review Questions That Expose These
- "Show me the line where a 429 could reach the failure counter." If no guard exists, the attribution bug is live.
- "How long does this filter hold a lock, and for how many clients?" Anything O(all clients) is the bottleneck answer.
- "Where does an old timestamp die?" A missing answer is a leak.

## Ownership of Each Fix
- Attribution fixes belong in the dispatch wrapper, not in each filter; filters should not know the breaker exists.
- Eviction fixes belong inside the decision path so the bound holds on every request, not only when a cleanup thread runs.
- Transition fixes belong on the state object itself so no caller can perform a check-then-act.
