# Parking Lot — Follow-Up Questions

Use these variants to probe depth after baseline parking-lot design.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md)

---

## 1. How would you add reservations?

- Introduce `Reservation` entity with lifecycle and expiry.
- Reserve a spot or quota by type/floor with TTL cleanup.
- Merge reservation and walk-in allocation policies safely.

## 2. How would you support dynamic pricing?

- Wrap base pricing strategy with occupancy/time-aware multiplier.
- Keep pricing context decoupled from core entities.
- Define customer transparency rule (entry-time vs exit-time pricing).

### Starting point in this unit

Java v2, Java v3, and Python v2/v3 all isolate fees behind a pricing interface, with `HourlyPricing` (a rate per vehicle type) and `FlatRatePricing` (a daily rate) as interchangeable implementations. Java v2 also defines a decorator-style example, `WeekendPricing(weekdayStrategy, weekendMultiplier)` - package-private in `PricingStrategy.java` and not wired into `ParkingLot` - which wraps another strategy and multiplies the fee when the entry time falls on a weekend (day-of-week 6 or 7). An occupancy-based multiplier would follow the same wrapping shape rather than editing the interface. The trade-off to name: wrapping keeps core entities untouched, but the multiplier's inputs (occupancy, time of day, calendar) need a defined source, or the fee becomes hard to reproduce in a dispute.

## 3. How do you make allocation thread-safe?

- Protect check-and-claim as one atomic operation.
- Compare global lock vs per-floor lock trade-offs.
- Add contention metrics to validate design choices.

### What the v3 code does today

Both languages make the claim step atomic at the spot: Java v3 gives each `ParkingSpot` a `ReentrantLock`, and Python v3 gives each spot a `threading.Lock`; `park` checks occupancy and claims under that one lock, so two threads cannot both take the same spot. Java v3 additionally keeps `activeTickets` and `vehicleToSpot` in `ConcurrentHashMap`s, so lookup by ticket or plate does not contend with allocation. The remaining trade-off is scan cost: finding a candidate spot still walks the floor's spots.

## 4. How do you support EV charging?

- Add EV-capable spot type and charging session lifecycle.
- Combine parking-time fee and energy fee policies.
- Define fallback behavior when chargers are unavailable.

## 5. How do you support multiple entry/exit gates?

- Keep consistent shared availability state.
- Use gate-level services with centralized or partitioned allocators.
- Ensure idempotent ticket close and payment completion.

## 6. What would real-time display/monitoring include?

- Per-floor availability by spot type.
- Entry queue time and failed-allocation counts.
- Event stream hooks for displays and operations dashboard.

---

## Follow-Up Scoring Signals

1. Candidate preserves core boundaries while extending functionality.
2. Candidate names trade-offs and failure modes explicitly.
3. Candidate keeps deterministic and testable behavior under concurrency.

---

## Additional Variants

1. Monthly subscriptions with reserved capacity quotas.
2. Valet workflow with asynchronous handoff.
3. Fraud/lost-ticket dispute handling.
4. Deterministic replay mode for entry/exit audit simulation.

---

## Cross-Links

- Approach flow: [APPROACH](./APPROACH.md)
- Related LLD extension set: [Elevator Follow-Ups](../elevator-system/FOLLOW-UPS.md)
- Related reservation/lifecycle set: [Amazon Locker Follow-Ups](../amazon-locker/FOLLOW-UPS.md)
- Pattern library: [01-design-patterns](../../01-design-patterns/README.md)
