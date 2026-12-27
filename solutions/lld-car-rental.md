# 🏆 Coach Answer: Car Rental System — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute

Design an object-oriented car rental system supporting multi-branch vehicle search, date-range reservations, vehicle pickup, return with damage inspection, and payment calculation. The design progresses from core reservation flows (`v1-basic`) to equipment add-ons such as GPS and Child Seat plus late-return penalties (`v2-extended`), and dynamic seasonal pricing, surge multipliers, and branch transfers (`v3-optimized`). Concurrency control must guarantee that two customers cannot double-book the same vehicle.

## Requirements to confirm

- **Core lifecycle:** Expose `searchAvailable(type, startDate, endDate)`, `makeReservation(customerId, vehicleId, startDate, endDate)`, `pickupVehicle(reservationId)`, `returnVehicle(reservationId, damageReport)`, and `cancelReservation(reservationId)`.
- **Boundary and error handling:** Reject unavailable date ranges or 0% inventory cleanly, and handle duplicate cancellations or overlapping booking attempts without corrupting state.
- **Atomic rollback:** If saving a reservation or transferring a vehicle to another branch fails mid-operation, roll back availability so no vehicle is left in limbo or ghost-reserved.
- **Concurrency:** Serialize conflicting reservation attempts on the same vehicle so simultaneous availability checks cannot cause overbooking.

## Core design

`RentalService` (Singleton) serves as the entry point and maintains fast lookup maps for `Vehicle`, `Customer`, `Reservation`, and `Branch`. `Vehicle` encapsulates its `VehicleStatus` (`AVAILABLE`, `RESERVED`, `RENTED`) and evaluates date overlaps via `isAvailable(startDate, endDate)`. `Reservation` links customer, vehicle, and dates, progressing to `RentalAgreement`, `DamageReport`, and `Payment` on pickup and return. Key patterns include **Factory** for instantiating vehicle types with base rates, **Strategy** (`PricingStrategy` with `HourlyPricing`, `DailyPricing`, `WeeklyPricing`) for extensible fare and penalty rules, and **State** for `VehicleStatus` and `ReservationStatus` transitions.

## Key trade-offs

- **Coarse `synchronized` / `Lock` on `makeReservation` vs. per-vehicle locking or optimistic versioning:** A method-level lock is simple and prevents overbooking in memory, but creates a global concurrency bottleneck; production systems should lock per `Vehicle` or use database row versioning.
- **Iterating per-vehicle reservation lists vs. an Interval Tree or SQL range query:** Checking `Vehicle.isAvailable` sequentially is clean for an interview, whereas an Interval Tree or relational `START <= end_date AND END >= start_date` query scales better for long booking histories.
- **Strategy pattern for pricing vs. conditional logic inside `RentalService`:** Separating `PricingStrategy` implementations lets `v2-extended` add-ons and `v3-optimized` seasonal/surge rules plug in without modifying core reservation code.

## Failure modes and follow-ups

- **Concurrent booking race condition:** Two threads evaluating `isAvailable()` simultaneously could both see `true` and overbook; `synchronized` (Java) or a threading `Lock` (Python) serializes the check-and-reserve critical section, and sharding locks by `vehicleId` removes global contention.
- **Partial failure during branch transfer:** If transferring a vehicle fails because the target branch is full, state must roll back cleanly so the vehicle is not stranded between branches.
- **Duplicate cancellations and invalid inputs:** Cancelling an already-cancelled reservation or passing invalid dates must fail predictably or behave idempotently without mutating inventory.

## Go deeper

Please refer to the definitive canonical answer: [STRONG-ANSWER.md](../02-lld-projects/car-rental/STRONG-ANSWER.md).
