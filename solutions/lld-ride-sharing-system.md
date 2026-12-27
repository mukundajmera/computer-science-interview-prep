# 🏆 Coach Answer: Ride Sharing System — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Hard  
> **Time Target:** 45 minutes

---

## The problem in one minute

Design an in-memory ride-sharing backend that matches riders with nearby drivers, computes dynamic fares, and manages the trip lifecycle under high concurrency. The canonical benchmark tests eight concurrent contenders competing for a single available driver at the exact same millisecond, requiring at most one active ride and `O(D + R)` space for `D` active drivers and `R` active rides.

## Requirements to confirm

- **Functional:** Expose `requestRide(rider, pickup, drop)`, `matchDriver(pickup)`, `startTrip(ride)`, and `completeTrip(ride)` on `RideService`; generate monotonically unique ride IDs; support flat-rate and surge pricing.
- **Non-functional:** Prevent driver double-booking under simultaneous requests; reject invalid coordinates and stale driver positions; fail fast with a domain exception when no driver is available instead of blocking; release driver reservations exactly once on cancellation.

## Core design

Four entities anchor the domain: `Rider`, `Driver`, `Ride`, and `Location`, orchestrated by `RideService`. `Location` validates coordinates and tracks update timestamps so matching avoids stale driver positions.

The trip lifecycle (`REQUESTED` → `ACCEPTED` → `IN_PROGRESS` → `COMPLETED`) uses an explicit **State Machine** pattern rather than raw status flags, encapsulating valid transitions inside state objects. Pricing uses the **Strategy Pattern** so flat-rate and surge calculators swap at runtime without modifying trip logic.

For matching, a spatial Grid Index with read/write locks narrows candidate drivers in bounded regional lookups. Claiming an available driver relies on atomic operations (`ConcurrentHashMap.putIfAbsent` or synchronized per-driver state transitions) so only one contender wins.

## Key trade-offs

- **Grid Index vs. QuadTree:** A Grid Index with read/write locks handles frequent driver location writes cheaply, whereas a deeper QuadTree gives finer nearest-neighbor precision at higher write-maintenance cost.
- **Explicit State Machine vs. status flags:** Dedicated state classes enforce transition rules and reject late accepts after cancellation, at the cost of extra classes to maintain.
- **Per-driver atomic claim vs. locking the whole driver table:** Locking the full table serializes all matches; per-driver atomic claims keep unrelated matches parallel.

## Failure modes and follow-ups

- **Double-booking race:** Without an atomic driver claim, two riders pass the availability check simultaneously; the eight-contender test verifies that at most one active ride is produced and cancellations release the driver once.
- **Stale driver locations:** Because location updates are not strongly consistent, matching on outdated coordinates picks the wrong driver; `Location` tracks staleness explicitly to filter expired positions.
- **Accepting a cancelled ride:** If a driver accepts just after a rider cancels, the state machine rejects the transition because `ACCEPTED` is invalid from `CANCELLED`.

## Go deeper

Please refer to the definitive canonical answer: [STRONG-ANSWER.md](../02-lld-projects/ride-sharing-system/STRONG-ANSWER.md).
