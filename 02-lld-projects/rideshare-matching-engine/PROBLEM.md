# Rideshare Matching Engine - Problem Statement

## Problem
Design and implement a Rideshare Driver-Rider Matching & Dispatch Engine. The engine needs to manage the driver state lifecycle, handle rider requests concurrently without duplicate driver assignment, efficiently calculate nearest drivers spatially, and adjust pricing dynamically through a surge multiplier.

## Requirements
1. **Driver Lifecycle FSM**:
   Transitions: IDLE -> ACCEPTED -> ARRIVED -> IN_TRIP -> COMPLETED -> IDLE.
2. **Atomic Driver Allocation**:
   When multiple riders request rides concurrently, ensure that a driver is uniquely assigned to at most one rider. No double-assignments.
3. **Nearest-Neighbor Spatial Ranking**:
   Find and rank the nearest drivers to the rider based on Euclidean distance.
4. **Supply/Demand Surge Pricing**:
   Dynamic surge pricing multiplier based on available supply of drivers and active ride demand.

## Constraints
* No external frameworks or databases (use in-memory data structures).
* Thread-safe behavior.
* Standard libraries only.

## Why This Problem Is Hard
The matching core is a race by construction: many riders, few drivers, one winner per driver. The spatial and pricing parts exist to feed that race with ranked candidates and a fair price.

Every requirement maps to one failure mode: the FSM blocks invalid jumps, atomic allocation blocks double-booking, spatial ranking keeps assignment fast, and surge keeps the market honest.

## Clarifications Worth Asking Up Front
- What happens with zero idle drivers: the trip stays unassigned (cancelled or queued), and demand still registers for surge.
- Who retries matching: a re-queue on failure keeps the rider waiting; a cancelled trip pushes retry to the caller.
- Rollback on partial assignment: a driver marked ASSIGNED whose trip fails returns to IDLE, or ghost drivers accumulate.

## End-to-End Scenario
Two riders request at the same moment with one nearby driver. Both requests rank that driver first; the atomic transition from IDLE to ACCEPTED succeeds for exactly one of them.

The loser's request falls through to the next-nearest driver, and the failed attempt has already nudged demand upward for the surge multiplier.

When the trip completes, the driver returns to IDLE and supply rises again.

## Explicitly Out of Scope
- Real geography: Euclidean distance on coordinates, with geohash indexing as the v3 optimization, not road routing.
- Persistence and distribution: in-memory by constraint; Redis/PostGIS migration is a follow-up.
- Payments and rider-side state machines: the driver lifecycle is the FSM under test.

## Version Scope
- **v1-basic:** brute-force spatial search, coarse-grained driver list, `registerDriver` / `requestRide` / `updateDriverState`.
- **v2-extended:** `PricingEngine` with supply/demand counters and `estimatePrice`.
- **v3-optimized:** `SpatialIndex` geohashing plus fine-grained locks for atomic transitions.

## How to Frame It in the Interview
Open with the allocation invariant: one driver, at most one active trip, enforced atomically. Then show the FSM, the ranking, and the pricing feeding into that single guarded moment.

## Constraints Carried Through the Design
- One driver holds at most one active trip, enforced at the driver object, not the engine.
- Every FSM transition validates the current state before moving.
- Surge is a pure function of live supply and demand counters, including the zero-supply case.
