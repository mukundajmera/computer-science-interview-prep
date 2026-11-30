# Follow-Ups: Food Delivery Platform

## 1. Batching Orders
**Question**: How would you modify the system to allow a driver to pick up multiple orders from the same restaurant (or nearby restaurants) going to nearby destinations?
**Answer**: Evolve the `DispatchStrategy` to look for grouped orders. Introduce an `OrderBatch` or `Route` entity that a driver accepts instead of a single `Order`.
- *Expected direction:* the batch becomes the unit of assignment, so the atomic test-and-set moves from driver-per-order to driver-per-batch; state machines stay per order.

## 2. Handling Driver Rejections
**Question**: Drivers can reject an assignment. How do you handle this?
**Answer**: Implement an asynchronous workflow. When dispatched, the order enters a `DISPATCHED_PENDING_ACCEPT` sub-state. If a timeout occurs or the driver rejects, the dispatcher is re-triggered, excluding the rejected driver for that specific order.
- *Expected direction:* the exclusion list prevents thrash between the same driver and order, and the timeout is what makes the sub-state necessary rather than optional.

## 3. High Concurrency During Promotions
**Question**: During a flash sale, thousands of users might add items to their carts and checkout simultaneously. How do you handle inventory and capacity?
**Answer**: Introduce a reservation pattern during the checkout phase. Use distributed locks or atomic counters for high-demand items or restaurant capacity limits.
- *Expected direction:* reservation converts overselling into queueing: stock is held at checkout, released on timeout, and the "release at most once" rule from the requirements does the cleanup.

## 4. (Optional Staff Follow-up) Distributed State and Re-dispatch
**Question**: If the driver's phone loses network connection during delivery, how does the system recover the state when the connection returns, or how does it re-dispatch if the driver is lost permanently?
**Answer**: Frame this as a distributed systems state ownership problem. The `Order` state (stored in a database) is the source of truth. If a driver misses a heartbeat (e.g., 3 minutes), the system moves the order to an `ORPHANED` or `NEEDS_REDISPATCH` state and re-triggers the `DispatchStrategy`, ensuring idempotency so the customer is not double-billed or duplicate orders dispatched.
- *Expected direction:* heartbeats detect the loss, the database resolves the conflict when the driver returns, and idempotency keys keep the re-dispatch from duplicating side effects.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: batching, rejection handling, promo-time inventory.
- **Senior** probes invariants: where the atomic boundary moves when orders batch, and what the pending-accept sub-state costs latency.
- **Staff** probes ownership: which component is the source of truth when a driver disappears mid-delivery, and how idempotency survives the re-dispatch.

## Probes Worth Volunteering
- Surge pricing during a rejection loop: does the re-quoted price change, and does the customer see it?
- Restaurant cancellation after dispatch: which releases run, in what order, and who compensates the driver?
- Two dispatchers racing for one driver: the atomic assignment check is the whole answer.

## Beginner vs Staff
A beginner answers each question with a new feature. A Staff candidate answers each with the same three invariants (linear state, atomic assignment, at-most-once release) and shows the feature falling out of them.

## How to Run the Discussion
- Anchor batching to the assignment invariant; that is where the design actually changes.
- Treat rejections as a state-machine question first and a workflow question second.
- Answer the re-dispatch question with ownership: the database decides, the apps report.

## Signals Interviewers Listen For
- The pending-accept sub-state named without prompting.
- Exclusion lists on re-dispatch, so one driver cannot be hammered by one order.
- Idempotency attached to every externally visible effect of a retry.
- Batching described as a new assignment unit, not as "multiple orders in a list".
Depth on one follow-up beats a tour of all four.
The re-dispatch question is the one that reveals production instinct.
Rehearse the batching answer; it is the most-asked variant.
Keep each answer tied to an invariant the requirements already state.
