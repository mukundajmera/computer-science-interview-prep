# Payment Gateway Router - Common Pitfalls

Each pitfall pairs a failure signal with its root cause, mitigation, and how to validate the fix. Volunteering the trace before being asked is the strongest signal in this interview.

## 1. Non-atomic idempotency checks
- **Failure Signal**: Concurrent requests with the same idempotency key slip past checks and both attempt a charge.
- **Root Cause**: Doing a `get()` and then `put()` in a non-thread-safe manner.
- **Mitigation**: Using `ConcurrentHashMap` (Java) or explicit Locks (Python) and implementing atomic "lock or check" methods.
- **Validation**: Load test with concurrent identical requests.

## 2. Silent double-charging during timeout fallbacks
- **Failure Signal**: Provider 1 times out, Router falls back to Provider 2. However, Provider 1 actually processed the charge but the network response timed out.
- **Root Cause**: Treating network timeouts interchangeably with definitive transaction failures.
- **Mitigation**: Network timeouts on payment attempts are fundamentally ambiguous. Fallbacks must often require either querying Provider 1 for status first or relying on eventual consistency/reconciliation. In interviews, state this constraint clearly.
- **Validation**: A fake gateway that charges but never responds; reconcile its ledger against the router's records.

## 3. Missing health window resets
- **Failure Signal**: A provider goes down, success rate hits 0%, and it is never routed to again, even after it recovers.
- **Root Cause**: The sliding window only records failures and no success-probing mechanisms exist.
- **Mitigation**: Circuit breakers implementing the `HALF_OPEN` state correctly probe the provider after a timeout.
- **Validation**: Kill a fake gateway, watch traffic stop, revive it, and confirm the probe restores routing.

## 4. Tight coupling of gateway client SDKs
- **Failure Signal**: Core routing logic imports classes directly from `com.stripe.Stripe`.
- **Root Cause**: Failure to use the Adapter pattern.
- **Mitigation**: Standardized internal `PaymentRequest` and `PaymentResponse` objects, keeping SDK code strictly inside the adapter implementation.
- **Validation**: Add a fourth fake gateway without touching `GatewayRouter`; only a new adapter should be needed.

## 5. Retrying definitive failures
- **Failure Signal**: A card decline on gateway A is re-attempted on gateway B, and the customer sees two pending charges.
- **Root Cause**: A fallback loop that retries on any non-SUCCESS status instead of only retryable ones.
- **Mitigation**: Classify statuses: TIMEOUT is retryable, FAILED is terminal, SUCCESS exits. The loop continues only on the retryable class.
- **Validation**: A fake decline response must produce exactly one attempt and a FAILED response.

## 6. Unbounded health windows
- **Failure Signal**: Memory grows with request volume; old outages depress the success rate forever.
- **Root Cause**: Appending every outcome to an unbounded list per gateway.
- **Mitigation**: A fixed-size sliding window or decayed counters per gateway, as the DESIGN's sliding window intends.
- **Validation**: Sustained load leaves per-gateway memory flat.

## Pattern Across the Six
Every pitfall is a state-discipline bug: duplicates, ambiguous outcomes, and stale health all come from state that was checked non-atomically, classified wrongly, or never bounded.

## How to Use These in the Room
Pick pitfall 2 (timeout double-charge) as the centerpiece; it contains the whole problem in one trace.

Then use pitfall 5 (retrying declines) to show the classification discipline that prevents it from becoming a policy bug.
The traces double as test plans; each validation line is a runnable scenario.
Rehearse pitfall 1 aloud with two threads interleaved line by line.
Six traces, one theme: classify before you retry.
