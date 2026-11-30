# Food Delivery Platform

## Problem Statement

Design and implement the core components of a Food Delivery Platform (e.g., UberEats, DoorDash, Swiggy). The system should handle the lifecycle of an order from menu browsing to delivery, while efficiently dispatching drivers and dynamically adjusting prices based on demand.

### Core Requirements

1.  **Menu Management**: Restaurants should be able to define menus with items, prices, and availability.
2.  **Cart & Checkout**: Users can add items to their cart from a specific restaurant and proceed to checkout.
3.  **Order State Machine**: Orders must transition through a strict state machine including reservation, payment, restaurant acceptance, and courier dispatch. Duplicate requests and failures must release inventory/payment/courier at most once.
4.  **Driver Dispatch**: When an order is ready (or about to be ready), the system should dispatch a driver based on nearest distance or geohash proximity. One courier with barrier-start competing orders accepts at most one active assignment.
5.  **Dynamic Pricing**: The platform should apply dynamic pricing (surge pricing) based on demand, driver availability, or time of day. Cancel/late acceptance and unavailable stock preserve exact order totals.

*Note*: Version-specific APIs and deterministic fixture inputs/expected outputs are fixed before implementation; no production/security promise is inferred.

### Expected Deliverables

-   **v1-basic**: Basic menu, cart, and simple order creation with a manual state machine.
-   **v2-extended**: Driver dispatch logic based on spatial proximity (e.g., nearest distance calculation).
-   **v3-optimized**: Dynamic pricing strategies, concurrent state machine updates, and advanced dispatching using strategies.

## Why This Problem Is Hard
Three independent resources (inventory, payment, courier) must be acquired in order and released at most once, while three actor types (customer, restaurant, driver) race on the same order object.

The interview is really about where the atomic boundaries sit: state transitions, driver assignment, and price computation each have their own race, and each needs its own defense.

## Clarifications Worth Asking Up Front
- Who can reject, and when: restaurant acceptance, driver acceptance, and customer cancellation each cut the flow at a different point.
- What "release at most once" means for compensation: a failure after payment must refund once, not twice and not never.
- Whether surge applies at cart time or order time: totals must stay exact through cancels and late acceptances.

## End-to-End Scenario
A user checks out a cart; the order enters the state machine at `CREATED`, reserves stock, and takes payment.

The restaurant accepts; dispatch finds the nearest available driver and atomically assigns them. A second order racing for the same driver loses the atomic check and gets the next candidate.

The customer cancels before pickup: the release path runs once per resource, and the recorded totals still match what was charged.

## Explicitly Out of Scope
- Real payment gateways, mapping APIs, and push notifications; all are simulated boundaries.
- Production-scale geospatial indexing; proximity is modeled, and geohash strategies are a v3 discussion.
- Multi-restaurant carts; a cart binds to one restaurant.

## How to Frame It in the Interview
Open with the three domains (order lifecycle, dispatch, pricing) and the invariant each owns. Then build the state machine first, because every other component attaches to its transitions.

## Constraints Carried Through the Design
- Order states advance linearly; skipping or reversing states is a bug, never a shortcut.
- One driver holds at most one active assignment, enforced atomically.
- Order totals stay exact through cancels, late acceptances, and unavailable stock.
- Duplicate requests and failures trigger each release at most once.

## Version Scope
- **v1-basic:** menu, cart, and a manual state machine with no dispatch or surge.
- **v2-extended:** spatial dispatch; the atomic assignment rule arrives with it.
- **v3-optimized:** pricing strategies plus concurrent state updates (`AtomicReference.compareAndSet` in the Java v3 `Order.transitionState`).
