# Restaurant Management - Common Pitfalls

## Common pitfalls
1. Treating table status as global availability and ignoring reservation time slots.
2. Letting orders jump from placed to billed without kitchen, ready, served, and payment transitions.
3. Allowing order modifications after preparation has started without a clear correction flow.
4. Calculating one bill total but not modeling tax, tip, split bills, or payment status.
5. Accepting menu items without checking availability or ingredient constraints.

6. **Trusting the reservation time-slot check.** What goes wrong splits by language: Java's `Table.isAvailableAt(time)` in Restaurant.java never reads `time` (it returns `status != OCCUPIED`), so a RESERVED table passes and gets reassigned - sequential double-booking. Python v3's `make_reservation` only takes AVAILABLE tables, so sequential bookings are safe, but a 7 PM reservation blocks the table at 9 PM and the stored time is never compared. How to notice: read the predicate, not the method name. Fix: a per-table overlap check over existing reservations, which fixes Java's double-booking and Python's over-blocking at once.
7. **Assuming Java v3 adds concurrency.** The three Java files in v3-optimized are byte-identical to v2-extended, and the service uses plain `HashMap` with no synchronization. The only lock in the whole unit is Python v3's `KitchenDisplay`. Notice it by diffing the version folders before claiming a progression. Fix: describe what each language's v3 actually contains.
8. **First-fit table assignment stranding capacity.** Both languages take the first table whose capacity fits the party - in Python v3's dict insertion order, in Java's unspecified `HashMap` order - so a party of 2 can take the last 6-seat table and a later party of 6 gets nothing. Fix: best-fit - choose the smallest table that accommodates the party.
9. **Claiming inventory enforcement.** Requirement lists mention ingredient tracking, but no inventory or ingredient code exists in any version of either language; the only guard is `MenuItem.available`. Fix: scope the claim to the flag and name inventory as follow-up work.
10. **Treating Python v3 reservations as atomic.** `Table.try_reserve` is a check-then-set (`can_accommodate` then set status) with no lock, and `make_reservation` scans the table map without one, so two concurrent hosts can both succeed on the same table. Notice it by asking which lock covers the scan-plus-set. Fix: hold one lock across the check and the assignment.

## Why these fail interviews
- They double-book scarce tables during peak hours.
- They make kitchen display updates and server handoffs unreliable.
- They mix reservation, ordering, kitchen, billing, and payment responsibilities into one procedural flow.

## Mitigations
- Model reservations by table, party size, and time slot, not just current table status.
- Make order state transitions explicit: placed, preparing, ready, served, billed, completed.
- Only allow simple modifications before kitchen preparation unless a compensating command is modeled.
- Keep bill calculation tied to order items, tax, tip, split strategy, and payment status.
- Check item availability before submitting an order to the kitchen queue.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
