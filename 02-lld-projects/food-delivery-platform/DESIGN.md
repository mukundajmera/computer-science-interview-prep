# Design: Food Delivery Platform

## Class Diagram

```mermaid
classDiagram
    class User {
        -String id
        -Location location
    }

    class Restaurant {
        -String id
        -Location location
        -Menu menu
    }

    class Menu {
        -List~MenuItem~ items
    }

    class MenuItem {
        -String id
        -String name
        -double price
    }

    class Cart {
        -List~MenuItem~ items
        -double total
        +addItem()
        +checkout()
    }

    class Order {
        -String id
        -OrderState state
        -User user
        -Restaurant restaurant
        -Driver driver
        -double finalPrice
        +transitionState()
    }

    class Driver {
        -String id
        -Location location
        -boolean available
    }

    class OrderState {
        <<enumeration>>
        RESERVED
        PAYMENT_PROCESSED
        ACCEPTED
        PREPARING
        DISPATCHED
        OUT_FOR_DELIVERY
        DELIVERED
        CANCELLED
    }

    class DispatchStrategy {
        <<interface>>
        +dispatch(Order order, List~Driver~ drivers)
    }

    class PricingStrategy {
        <<interface>>
        +calculatePrice(Order order, Context context)
    }

    Order "1" *-- "1" OrderState
    Restaurant "1" *-- "1" Menu
    Cart "1" *-- "*" MenuItem
```

### Order lifecycle in the v3 code

In `python/v3-optimized/models.py` the `OrderState` enum has five states: CREATED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, with exactly these allowed moves: CREATED to ACCEPTED, ACCEPTED to PREPARING, PREPARING to OUT_FOR_DELIVERY, OUT_FOR_DELIVERY to DELIVERED. `transition_state(expected_current, next_state)` takes the order's lock, raises `ValueError` if the current state is not the expected one, and raises again if the move is not in the list. The diagram above lists a longer enum (RESERVED, PAYMENT_PROCESSED, DISPATCHED, CANCELLED); the v3 Python code has none of those four.

### Dispatch and failure handling

`process_order` in `food_delivery_platform.py` returns false without touching the order when stock is unavailable. It then moves the order to ACCEPTED, returns false if the restaurant declines, moves to PREPARING, and tries to take the driver with a non-blocking lock. A second order that wants the same driver fails that acquire and gets false, so a driver holds one active assignment. If the final move to OUT_FOR_DELIVERY raises, the driver lock is released.

### Worked pricing numbers

`SurgePricingStrategy.calculate_price(base_total, active_orders, available_drivers)` returns 2.0 x base with no drivers, 1.5 x when active orders per driver is above 2, 1.2 x when it is above 1, and the base otherwise. With a 20.00 base: 6 orders and 2 drivers give ratio 3 and 30.00; 3 orders and 2 drivers give ratio 1.5 and 24.00; 2 orders and 2 drivers give 20.00.

### Data flow for one order

1. The cart total becomes `base_total`, and `final_total` starts equal to it in the `Order` constructor.
2. The surge strategy can compute a new price from the live order and driver counts.
3. `process_order` walks the order forward and takes the driver.
4. Any false return leaves the order where it stopped, so the caller can see how far it got: for example a declined restaurant leaves it in ACCEPTED in this code.

Because each order has its own lock and each driver its own non-blocking lock, two orders on different drivers never wait on each other. Two orders racing for one driver resolve in one lock attempt: one wins and the other returns false at once instead of waiting.

### Trade-offs

A per-order lock and a per-driver lock keep each race local, at the cost of no single place that sees both. Cancellation, payment and inventory release from `PROBLEM.md` are not modelled in this v3 code.

## Core Components

1.  **Cart & Menu**: Manage the selection of items.
2.  **Order Manager**: Coordinates the creation and state transitions of orders.
3.  **Dispatch Engine**: Evaluates available drivers and assigns the optimal one using a `DispatchStrategy`.
4.  **Pricing Engine**: Calculates the final cost, applying a `PricingStrategy` (e.g., base fee + distance fee + surge multiplier).
