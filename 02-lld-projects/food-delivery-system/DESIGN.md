# Food Delivery System Design

## Class Diagram

Below is the class diagram illustrating the core entities and the application of Strategy, State, and Observer patterns.

```mermaid
classDiagram
    %% Core Entities & Users
    class User {
        <<abstract>>
        -String id
        -String name
        -String contactInfo
        +getId()
        +getName()
    }

    class Customer {
        -Address deliveryAddress
        +update(Order)
    }

    class RestaurantOwner {
        -Restaurant restaurant
        +update(Order)
    }

    class Driver {
        -Location currentLocation
        -boolean isAvailable
        +update(Order)
    }

    User <|-- Customer
    User <|-- RestaurantOwner
    User <|-- Driver

    %% Restaurant & Menu
    class Restaurant {
        -String id
        -String name
        -Menu menu
        +getMenu()
    }

    class Menu {
        -List~MenuItem~ items
        +addItem(MenuItem)
        +removeItem(MenuItem)
    }

    class MenuItem {
        -String id
        -String name
        -double price
        -String description
        +getPrice()
    }

    Restaurant --> Menu
    Menu *-- MenuItem

    %% Order & Cart
    class OrderItem {
        -MenuItem menuItem
        -int quantity
        +getCost()
    }

    class Order {
        -String id
        -Customer customer
        -Restaurant restaurant
        -Driver driver
        -List~OrderItem~ items
        -OrderState state
        -PricingStrategy pricingStrategy
        -List~Observer~ observers
        +addObserver(Observer)
        +notifyObservers()
        +setState(OrderState)
        +calculateTotal() double
    }

    Order *-- OrderItem
    Order --> Customer
    Order --> Restaurant
    Order --> Driver

    %% Observer Pattern
    class Observer {
        <<interface>>
        +update(Order)
    }
    Observer <|.. Customer
    Observer <|.. RestaurantOwner
    Observer <|.. Driver
    Order --> Observer : notifies

    %% State Pattern
    class OrderState {
        <<interface>>
        +nextState(Order)
        +cancel(Order)
        +getStatus() String
    }

    class PlacedState {
        +nextState(Order)
        +cancel(Order)
    }
    class PreparingState {
        +nextState(Order)
        +cancel(Order)
    }
    class ReadyForPickupState {
        +nextState(Order)
        +cancel(Order)
    }
    class OutForDeliveryState {
        +nextState(Order)
        +cancel(Order)
    }
    class DeliveredState {
        +nextState(Order)
        +cancel(Order)
    }

    OrderState <|.. PlacedState
    OrderState <|.. PreparingState
    OrderState <|.. ReadyForPickupState
    OrderState <|.. OutForDeliveryState
    OrderState <|.. DeliveredState
    Order --> OrderState : uses

    %% Strategy Pattern
    class PricingStrategy {
        <<interface>>
        +calculateTotal(List~OrderItem~) double
    }

    class StandardPricingStrategy {
        +calculateTotal(List~OrderItem~) double
    }

    class SurgePricingStrategy {
        +calculateTotal(List~OrderItem~) double
    }

    PricingStrategy <|.. StandardPricingStrategy
    PricingStrategy <|.. SurgePricingStrategy
    Order --> PricingStrategy : uses
```

## Components and Responsibilities

- `Order` is the subject. It holds its items, an `OrderState`, a `PricingStrategy` and a list of observers, and it asks the state object what to do instead of branching on a status flag.
- `OrderState` implementations (`PlacedState`, `PreparingState`, `ReadyForPickupState`, `OutForDeliveryState`, `DeliveredState`) own `nextState` and `cancel`. In `python/v1-basic/service.py`, `PlacedState.cancel` moves the order to a cancelled state, while `cancel` on the preparing, ready, out-for-delivery and delivered states raises `ValueError`.
- `PricingStrategy` turns the order items into a total. In `python/v1-basic/strategies.py`, `StandardPricingStrategy` adds a $5.00 delivery fee to the item subtotal and `SurgePricingStrategy` adds $15.00.
- `Customer`, `RestaurantOwner` and `Driver` implement `Observer.update(order)` and are told after each state change.

## Data Flow

1. An order holds `OrderItem` rows (a menu item and a quantity). The v1 code has no cart class, so the order is built directly from items.
2. `calculateTotal` asks the strategy for the amount.
3. Each `nextState` call swaps the state object and then notifies observers.
4. A rejected action (for example a cancel after preparation started) raises instead of changing state, so observers hear nothing for it.

## Worked Numbers

For 2 items at $12.00 and 1 item at $8.50 the subtotal is 2 x 12.00 + 8.50 = 32.50. The standard strategy returns 37.50 and the surge strategy 47.50. The values are illustrative; the $5.00 and $15.00 fees come from the v1 code.

## Scaling and Failure Handling

The v3 code (`python/v3-optimized/service_v3.py`) adds three pieces on top of v2: a `DeliveryBatch` that groups orders from one restaurant going to one zone (default 3 orders), a `GridDriverIndex` that looks only at nearby grid cells, and a `BoundedOrderQueue` whose `offer` returns false past capacity. When no courier is in range, `dispatch_next` puts the order back at the head of the queue so a later call can retry.

### Cancellation rules by state

In the v1 code `PlacedState` is the only state where `cancel` succeeds. `PreparingState` raises "Cannot cancel after preparation has started without manager approval", which is the approval option that `FOLLOW-UPS.md` mentions (it says restaurant approval; the code message says manager approval). A delivered order refuses both `cancel` and `nextState`.

## Trade-offs

The State pattern adds one class per state and in return removes the status `switch`. A bounded queue turns overload into an explicit rejection, which the caller must handle. Batching raises courier use but delays the first order until every order in the batch is ready.

## State Diagram

This state diagram shows the lifecycle of an `Order`.

```mermaid
stateDiagram
    [*] --> Placed : Customer places order
    Placed --> Preparing : Restaurant accepts
    Placed --> Cancelled : Restaurant rejects / Customer cancels
    Preparing --> ReadyForPickup : Restaurant finishes food
    ReadyForPickup --> OutForDelivery : Driver picks up
    OutForDelivery --> Delivered : Driver delivers to Customer
    Delivered --> [*]
    Cancelled --> [*]
```
