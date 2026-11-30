# Strong Answer: Food Delivery Platform

**Say:** "To design the Food Delivery Platform, I'll divide the system into three core domains: Order Management, Driver Dispatch, and Pricing.

For the **Order Management**, I will implement a robust State Machine. Orders will transition strictly from `CREATED` -> `ACCEPTED` -> `PREPARING` -> `OUT_FOR_DELIVERY` -> `DELIVERED`. I'll ensure these transitions are thread-safe, throwing an `IllegalStateException` if an invalid transition is attempted.

For **Driver Dispatch**, I will use the Strategy Pattern. This decouples the spatial matching logic from the manager. Initially, I can implement a `NearestDriverStrategy` that calculates the Euclidean distance between the restaurant and available drivers. To prevent double-booking, the check-and-assign process for a driver will be atomic.

Finally, for **Pricing**, I will also use the Strategy Pattern. A `SurgePricingStrategy` can take real-time metrics—like the ratio of active orders to available drivers in a specific region—to calculate a dynamic multiplier applied to the base delivery fee.

### Core Invariants & Complexity
To ensure correctness, the following invariants are strictly maintained:
1. **Order State Invariant**: Orders must progress strictly linearly (`CREATED` -> `ACCEPTED` -> `PREPARING` -> `OUT_FOR_DELIVERY` -> `DELIVERED`). Intermediate states cannot be skipped.
2. **Atomic Driver Assignment Invariant**: Driver assignment must be an atomic test-and-set operation to prevent double-booking drivers.

**Complexity Analysis**:
- **Driver Dispatch**: Using a naive Euclidean distance scan takes $O(D)$ time where $D$ is the number of available drivers. With spatial indexing (e.g., Geohash or QuadTree), this can be reduced to $O(K)$ or $O(1)$ amortized for a localized radius query.
- **State Updates**: Transitioning the order state uses `AtomicReference.compareAndSet` or `threading.Lock`, resulting in an $O(1)$ time complexity operation.

This approach ensures the platform is extensible, thread-safe, and models the real-world business constraints accurately."

## Time-Boxed Plan (45 minutes)
- **0-10m:** Requirements, the three domains, and the invariant each owns.
- **10-25m:** Menu, cart, and the order state machine with guarded transitions.
- **25-35m:** Dispatch strategy with atomic assignment, then the pricing strategy.
- **35-45m:** Failure walk-throughs: double-booking race, cancel-after-payment, driver rejection.

## Facts to Have on Call
- The v3 Java `Order` holds its state in an `AtomicReference` and exposes `transitionState(expectedCurrent, nextState)`, so a lost race throws instead of corrupting.
- `SurgePricingStrategy.calculatePrice(baseTotal, activeOrders, availableDrivers)` is the whole pricing contract: ratio in, multiplier out.
- `FoodDeliveryPlatform.processOrder(order, driverId, restaurantAccepts, stockAvailable)` is the v3 entry point where acceptance and stock failures preserve totals.
- Naive dispatch is O(D) over available drivers; spatial indexing trades memory for a bounded-radius lookup.

## Failure Mode to Volunteer
Two orders, one nearest driver, two dispatcher threads. The atomic test-and-set on the driver's availability decides the winner; the loser re-queries excluding the claimed driver. This is the race the entire dispatch design exists to survive.

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| `double` for money | Rounding risk | Exercise simplification; production uses a Money type or integer cents. |
| Naive nearest scan first | O(D) per dispatch | Correct and measurable before adding spatial indexes. |
| Pending-accept sub-state | Extra latency before firm assignment | Rejection and timeout handling need a place to live. |

## What Not to Claim
- Do not promise exactly-once external effects; the guarantee is at-most-once release of each resource.
- Do not claim the state machine prevents all inconsistency; it prevents invalid transitions, and idempotency handles retries.
- Do not call Euclidean distance "nearest by road"; it is a proxy, and geohash or routing engines are the upgrade path.

## Closing Line
"Three invariants carry the whole platform: states move forward only, drivers hold one assignment, and every release happens at most once."
Offer the extension menu (batching, re-dispatch, geohash) and let the interviewer pick.
Keep the surge story numeric: a ratio in, a multiplier out.
End by tying every extension back to the three invariants.
