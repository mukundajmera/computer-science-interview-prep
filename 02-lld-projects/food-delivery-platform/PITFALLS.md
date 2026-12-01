# Pitfalls: Food Delivery Platform

## 1. Invalid State Transitions
Failing to enforce a strict order state machine. For instance, allowing an order to jump from `CREATED` directly to `DELIVERED`, or allowing a `DELIVERED` order to be marked as `PREPARING`. This leads to inconsistent system state and incorrect billing.
*Failure Trace:* Thread 1 (Restaurant) transitions order to `PREPARING`. Thread 2 (Network delay from driver app) simultaneously attempts to force transition to `DELIVERED`. Without state assertions (`compareAndSet` or `_lock`), the order skips intermediate billing states and inventory checks.
- **Signal in the room:** the candidate names the expected-current-plus-next pattern before writing any transition code.

## 2. Driver Double-Booking
In a concurrent environment, finding an available driver and assigning them must be an atomic operation (or involve optimistic locking). A common pitfall is a race condition where a search phase identifies driver A as available, and two concurrent order dispatchers assign driver A simultaneously.
*Failure Trace:* Order 1 requests closest driver and gets Driver A. Order 2 simultaneously requests closest driver, getting Driver A before Order 1 has marked Driver A as unavailable. Driver A is now assigned two incompatible orders.
- **Signal in the room:** find-and-assign is described as one atomic step, not two calls.

## 3. Hardcoded Dispatch/Pricing Logic
Embedding the surge pricing multiplier or the nearest-driver calculation directly inside the `Order` or `DriverManager` classes. This violates the Open/Closed Principle and makes it hard to A/B test new strategies.
- **Signal in the room:** strategy interfaces exist before the interviewer asks about alternative algorithms.

## 4. Floating Point Inaccuracies
Using `float` or `double` naively for currency calculations can lead to precision issues. While acceptable in basic LLD interviews, in production, a dedicated `Money` type or integer representation of cents is necessary.
- **Signal in the room:** the candidate flags the `double` fields as an exercise simplification and names the production fix.

## 5. Double Release on Failure Paths
A cancel after payment releases stock and refunds; a retry of the same cancel releases again, double-refunding or resurrecting stock that was re-sold.
- **Signal in the room:** the release path is idempotent by design, matching the requirement's "at most once" wording.

## 6. Stale Availability Reads Under Surge
During a demand spike, availability and pricing computed from a cached snapshot dispatch drivers who have already been claimed or quote a surge that no longer applies.
- **Signal in the room:** the candidate says which reads must be fresh (assignment) and which can lag (display pricing).

## Pattern Across the Six
Every pitfall is a boundary bug: transitions, assignments, releases, and prices each have exactly one atomic moment, and each failure comes from splitting that moment in two.

## How to Use These in the Room
- Lead with pitfall 2; double-booking is the race the whole dispatch design exists to prevent.
- Follow with pitfall 5; double release is the same bug on the failure path, and pairing them shows the pattern.
- Keep pitfall 4 short and honest: it is an acknowledged simplification with a named production fix.

## Validation Ideas
- Two dispatchers, one driver, one atomic check: exactly one wins.
- Cancel, then retry the cancel: the ledger shows one refund and one stock release.
- Reversed transition attempt (`DELIVERED` to `PREPARING`): rejected with the state untouched.
Six pitfalls, one theme: never split an atomic moment.
Each validation line is a runnable deterministic scenario.
Point at where each defense lives in the v3 code.
A pitfall volunteered unprompted outweighs one answered well.

## Rehearsal Traces
- Interleave two dispatcher threads line by line over one driver's availability flag.
- Walk a cancel through stock, payment, and courier, then run the same cancel again and count the releases.
- Force `DELIVERED` from `CREATED` and watch the guard reject it.

## Rehearsal Notes
The traces are deterministic fixtures waiting to be written; each maps to an acceptance criterion.
The double-release trace is the highest-value rehearsal because it spans all three resources.
