# Rideshare Matching Engine - Approach

## Core Entities
1. **Driver**: Represents a driver. Contains thread-safe driver state (`DriverState`) and current `Location`.
2. **Rider**: Represents the rider requesting a trip.
3. **Trip**: Represents a ride request, including origin, destination, assigned driver, price, and state.
4. **Location**: Represents latitude and longitude.
5. **PricingEngine**: Responsible for maintaining supply and demand metrics, and evaluating surge multipliers and trip price estimates.
6. **MatchingEngine**: Acts as the main orchestrator, holding all active drivers and trips. Dispatches trips by finding nearest drivers and attempting atomic state transitions.

## Concurrency Strategy
1. **Thread-Safe State Transitions**: Utilizing `ReentrantLock` in Java and `threading.RLock()` in Python to handle state changes within Driver, Trip, PricingEngine, and MatchingEngine.
2. **Atomic Allocation**: When a trip request is processed, the system fetches a list of nearest drivers. It iterates over this list, attempting to atomically transition the driver's state from `IDLE` to `ACCEPTED`. If successful, the driver is attached to the trip. If not, it falls through to the next nearest driver.
3. **Supply/Demand Synchronization**: Updates to `availableDrivers` and `activeRequests` must be thread-safe as multiple concurrent requests and driver state changes alter these variables simultaneously.

## Spatial Search Strategy
Since we only have to build an in-memory application without external DB constraints, we can calculate distances sequentially. If the system was larger, a quad-tree or GeoHash index would be used. For this project, filtering drivers by IDLE state and sorting by Euclidean distance is sufficient.

## Lock Granularity Plan
- The global driver map is locked only long enough to snapshot candidates.
- Each candidate `Driver` carries its own lock; the IDLE-to-ACCEPTED transition happens under that per-driver lock.
- Trip and driver locks are never held nested in conflicting orders; assignment is the one place both change, and the ordering rule is stated there.

## Pricing Model
- The surge multiplier is a step function of `activeRequests / availableDrivers`: `1.0`, `1.5`, `2.0`.
- Zero supply is a defined case: requests with no drivers get the cap multiplier instead of a division by zero.
- Price estimation happens before assignment, so the quoted fare never depends on which driver won the race.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Candidate selection | Snapshot IDLE drivers, sort by distance | Ranking work happens outside the global lock. |
| Allocation | Per-driver atomic transition | One winner per driver; losers fall through to the next candidate. |
| Pricing inputs | Counters updated on every request and state change | Surge reflects the live market, not a periodic batch. |
| Failure handling | Roll back driver state on assignment failure | No ghost drivers stuck in ACCEPTED without a trip. |

## Time-Boxed Plan (45 minutes)
- **0-10m:** Entities, the FSM, and the allocation invariant.
- **10-25m:** v1: register, request, nearest-IDLE search, atomic assign.
- **25-35m:** v2: supply/demand counters and the step multiplier with the zero-supply case.
- **35-45m:** v3 discussion (geohash buckets, fine-grained locks) plus the rollback trace.

## Risks to Name Early
- Locking the whole engine during search-and-assign serializes the marketplace; snapshot, then lock per driver.
- Surge without a zero-supply branch crashes exactly when the market is tightest.
Anchor every claim to a named entity or API from the version list.
The rollback rule is part of the design, not an afterthought.
State the zero-supply pricing branch before writing the formula.
