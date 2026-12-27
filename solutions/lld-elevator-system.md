# 🏆 Coach Answer: Elevator System — LLD

> **Type:** Low-Level Design
> **Difficulty:** Intermediate
> **Time Target:** 45 minutes

## The problem in one minute
Design a multi-elevator control system for a building with `N` configurable floors and `M` elevators. The system accepts external hall calls (`UP`/`DOWN`) and internal cabin destination requests, dispatches cars efficiently, and advances elevator movement deterministically in simulation ticks. The core challenge is coordinating concurrent request intake with safe, atomic state transitions so requests are never lost and elevators never move with doors open.

## Requirements to confirm
- **Functional:** Accept hall calls (`requestElevator(floor, direction)`) and cabin calls (`selectDestination(elevatorId, floor)`), advance state via `step()`, and support maintenance/out-of-service mode with bounded request-drain shutdown.
- **Non-functional:** Thread-safe concurrent button presses, deterministic simulation ticks, fairness without far-floor starvation, and extensible dispatching policies.
- **Constraints:** `N` floors and `M` elevators are runtime-configurable; invalid or out-of-range floors must be rejected at the API boundary.

## Core design
- **`ElevatorSystem`:** The top-level facade holding all elevators, a `ConcurrentLinkedQueue` for pending requests when all cars are busy, and the global dispatching coordinator.
- **`Elevator`:** Owns car state (`currentFloor`, `direction`, `ElevatorState`, `DoorState`) and a `ConcurrentSkipListSet<Integer>` of target stops.
- **`Request`:** An immutable command-like object capturing hall or cabin call metadata (floor and direction).
- **`Dispatcher` / `DispatchStrategy`:** Uses the Strategy pattern to plug in car-selection policies (`SCAN`, `LOOK`, or priority variants).

When `requestElevator` is called, `isValidFloor` validates bounds, the `Dispatcher` selects the best car, and the floor is added to that elevator's stop set (or queued in `ConcurrentLinkedQueue` if none is suitable). Calling `step()` acquires per-elevator synchronization locks to move each car one floor at a time, manage door open/close cycles, and reverse direction smoothly when `destinations.higher()` or `lower()` returns null.

## Key trade-offs
- **SCAN/LOOK vs. FCFS or Nearest Car:** FCFS causes unnecessary direction reversals and long wait times, while Nearest Car ignores travel direction; SCAN/LOOK serves all requests in the current direction before reversing, and LOOK reverses at the last pending stop rather than the boundary floor.
- **`ConcurrentSkipListSet` vs. `ArrayList` or `HashSet`:** An `ArrayList` or `HashSet` requires manual sorting or deduplication and lacks safe concurrent iteration; `ConcurrentSkipListSet` gives `O(log N)` sorted traversal, automatic duplicate suppression, and thread-safe updates.
- **Per-elevator locking + `step()` vs. unsynchronized updates:** Unsynchronized reads risk exposing a partially updated floor, direction, or door state; locking the `Elevator` during assignment and movement keeps state transitions atomic.

## Failure modes and follow-ups
- **Concurrent intake during `step()`:** Synchronizing `Elevator` state transitions and buffering overflow in `ConcurrentLinkedQueue` prevents dropped requests and conflicting states such as moving with open doors.
- **Maintenance and bounded request-drain shutdown:** Transitioning a car to maintenance stops new request assignments, drains remaining stops in its `ConcurrentSkipListSet`, and only then marks it out-of-service.
- **High-rise scaling:** For 100+ floor buildings, interviewers often push on extending `DispatchStrategy` with zone-based dispatching or peak-hour lobby-first strategies.

## Go deeper
**[Canonical Elevator System Answer](../02-lld-projects/elevator-system/STRONG-ANSWER.md)**
