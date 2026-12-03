# Restaurant Management - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies table capacity, reservation time slots, waitlist, menu availability, taxes, tips, split bills, and inventory scope |
| State and workflow modeling | 25% | Uses explicit order states from placed through completed and prevents invalid kitchen, serving, billing, and payment transitions |
| Reservation and table correctness | 25% | Avoids double-booking tables for the same time, matches party size to capacity, and releases tables after billing and cleaning |
| Kitchen and billing correctness | 20% | Checks menu/item availability, supports controlled order modifications, sends orders to the kitchen queue, and calculates bills accurately |
| Extensibility and communication | 15% | Explains v1 to v3 progression through reservations, split bills, kitchen queue, waitlist, inventory, and concurrent reservations |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: repeats the requirement list. Solid: asks about party-size matching, time slots, split bills, and tax/tip handling. Strong: also asks what inventory scope means, since no ingredient code exists in either language - only `MenuItem.available`.
- **State and workflow modeling.** Weak: a status string mutated anywhere. Solid: the six order states with guarded transitions, knowing Java v2/v3's service-level `modifyOrderItem` already refuses edits once the order leaves PLACED. Strong: also notices the public `OrderItem` setters bypass that gate and that Python has no modification path at all.
- **Reservation and table correctness.** Weak: a boolean "table free." Solid: first-fit assignment by capacity with explicit statuses. Strong: catches that neither language compares reservation times, with opposite symptoms - Java reassigns RESERVED tables, Python v3 over-blocks future slots - and that Python v3's `try_reserve` races without a lock.
- **Kitchen and billing correctness.** Weak: one total. Solid: itemized bill with tax rate, tip, and split handling. Strong: grounds each claim per language - Python v3's `KitchenDisplay` lock and `split_evenly` rounding (3 x $21.33 = $63.99 on a $64.00 bill), Java v2's `splits` map and no kitchen queue.
- **Extensibility and communication.** Weak: "add features in v3." Solid: walks v1 to v3 per language. Strong: states the actual version deltas - Java v2 adds reservations and splits while Java v3 is byte-identical to v2; Python v2 equals v1 and Python v3 adds reservations, waitlist, and the kitchen display.

## Performance bands
- `1/5`: table and order CRUD with no time-slot reservation or order-state control.
- `3/5`: working order and billing flow with basic reservations and kitchen handoff.
- `5/5`: workflow-safe design with table conflict checks, kitchen state transitions, split billing, waitlist handling, and concurrency tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
