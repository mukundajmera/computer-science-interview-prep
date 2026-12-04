# Design for Restaurant Management System

## Mermaid Class Diagram

```mermaid
classDiagram
    class Restaurant {
        <<Singleton>>
        -String restaurantId
        -String name
        -List~Table~ tables
        -Menu menu
        -List~Waiter~ staff
        -List~Reservation~ reservations
        +getAvailableTables(int, LocalDateTime) List~Table~
        +makeReservation(String, int, LocalDateTime) Reservation
        +assignTable(int) Table
        +createOrder(Table) Order
        +getMenu() Menu
    }

    class Table {
        -String tableId
        -int capacity
        -TableStatus status
        -Order currentOrder
        +occupy() void
        +release() void
        +isAvailable() boolean
        +setCurrentOrder(Order) void
    }

    class Reservation {
        -String reservationId
        -String customerName
        -String customerPhone
        -int partySize
        -LocalDateTime dateTime
        -Table table
        -ReservationStatus status
        +confirm() void
        +cancel() void
        +checkIn() void
    }

    class Menu {
        -String menuId
        -List~MenuItem~ items
        -Map~String, List~ categories
        +getItemsByCategory(String) List~MenuItem~
        +getItem(String) MenuItem
        +addItem(MenuItem) void
        +removeItem(String) void
    }

    class MenuItem {
        -String itemId
        -String name
        -String description
        -double price
        -String category
        -boolean isAvailable
        -int preparationTime
        +getPrice() double
        +isAvailable() boolean
        +setAvailable(boolean) void
    }

    class Order {
        -String orderId
        -Table table
        -Waiter waiter
        -List~OrderItem~ items
        -OrderStatus status
        -LocalDateTime createdAt
        -LocalDateTime completedAt
        +addItem(MenuItem, int, String) void
        +removeItem(String) void
        +submit() void
        +prepare() void
        +serve() void
        +getTotal() double
    }

    class OrderItem {
        -String orderItemId
        -MenuItem menuItem
        -int quantity
        -String modifications
        -double price
        -OrderItemStatus status
        +getSubtotal() double
    }

    class Bill {
        -String billId
        -Order order
        -double subtotal
        -double taxRate
        -double tax
        -double tip
        -double total
        -PaymentStatus paymentStatus
        +calculate() void
        +addTip(double) void
        +split(int) List~Bill~
        +pay(PaymentMethod) boolean
    }

    class Waiter {
        -String waiterId
        -String name
        -List~Table~ assignedTables
        +assignTable(Table) void
        +takeOrder(Table) Order
        +serveOrder(Order) void
    }

    class Kitchen {
        -Queue~Order~ orderQueue
        -List~Order~ inProgress
        +receiveOrder(Order) void
        +prepareOrder(Order) void
        +markReady(Order) void
        +getNextOrder() Order
    }

    class TableStatus {
        <<enumeration>>
        AVAILABLE
        OCCUPIED
        RESERVED
        CLEANING
    }

    class OrderStatus {
        <<enumeration>>
        PLACED
        PREPARING
        READY
        SERVED
        BILLED
        COMPLETED
    }

    class ReservationStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        CHECKED_IN
        COMPLETED
        CANCELLED
        NO_SHOW
    }

    Restaurant "1" *-- "n" Table : has
    Restaurant "1" *-- "1" Menu : has
    Restaurant "1" *-- "n" Waiter : employs
    Restaurant "1" *-- "n" Reservation : manages
    Restaurant "1" *-- "1" Kitchen : has
    Menu "1" *-- "n" MenuItem : contains
    Table "1" --> "0..1" Order : currentOrder
    Order "1" *-- "n" OrderItem : contains
    Order --> Table
    Order --> Waiter
    OrderItem --> MenuItem
    Order --> Bill : generates
    Reservation --> Table
    Waiter "1" --> "n" Table : serves
    Kitchen "1" --> "n" Order : processes
```

## Entity-Relationship Diagram

```mermaid
erDiagram
    RESTAURANT ||--o{ TABLE : has
    RESTAURANT ||--|| MENU : has
    MENU ||--o{ MENU_ITEM : contains
    TABLE ||--o{ ORDER : has
    TABLE ||--o{ RESERVATION : reserved_for
    CUSTOMER ||--o{ RESERVATION : makes
    ORDER ||--o{ ORDER_ITEM : contains
    MENU_ITEM ||--o{ ORDER_ITEM : ordered_as
    ORDER ||--|| BILL : generates
    WAITER ||--o{ ORDER : takes
    WAITER ||--o{ TABLE : serves

    RESTAURANT {
        string restaurant_id PK
        string name
        string address
        string phone
        time opening_time
        time closing_time
    }

    TABLE {
        string table_id PK
        string restaurant_id FK
        int table_number
        int capacity
        string status
        string section
    }

    MENU {
        string menu_id PK
        string restaurant_id FK
        string name
        boolean is_active
    }

    MENU_ITEM {
        string item_id PK
        string menu_id FK
        string name
        text description
        decimal price
        string category
        boolean is_available
        int prep_time_minutes
    }

    RESERVATION {
        string reservation_id PK
        string table_id FK
        string customer_name
        string customer_phone
        int party_size
        datetime reserved_for
        string status
        timestamp created_at
    }

    CUSTOMER {
        string customer_id PK
        string name
        string email
        string phone
        int visit_count
    }

    ORDER {
        string order_id PK
        string table_id FK
        string waiter_id FK
        string status
        timestamp created_at
        timestamp completed_at
    }

    ORDER_ITEM {
        string order_item_id PK
        string order_id FK
        string menu_item_id FK
        int quantity
        text modifications
        decimal price
        string status
    }

    BILL {
        string bill_id PK
        string order_id FK
        decimal subtotal
        decimal tax_rate
        decimal tax
        decimal tip
        decimal total
        string payment_status
        string payment_method
        timestamp paid_at
    }

    WAITER {
        string waiter_id PK
        string restaurant_id FK
        string name
        string phone
        boolean is_active
    }
```

**Schema Notes:**
- `ORDER` flows through states: PLACED → PREPARING → READY → SERVED → BILLED
- `ORDER_ITEM.modifications` stores special requests (no onions, extra sauce)
- `RESERVATION` links customer to table for specific datetime
- `BILL` supports tips and multiple payment methods

---

## Class Diagram

```text
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│      Table      │     │   Reservation   │     │    MenuItem     │
├─────────────────┤     ├─────────────────┤     ├─────────────────┤
│ - tableId       │◄────│ - reservationId │     │ - itemId        │
│ - capacity      │     │ - customerName  │     │ - name          │
│ - status        │     │ - partySize     │     │ - price         │
│ - currentOrder  │     │ - dateTime      │     │ - category      │
└────────┬────────┘     └─────────────────┘     └────────┬────────┘
         │                                               │
         │1                                              │*
         │                                               │
         ▼*                                              ▼
┌─────────────────┐                            ┌─────────────────┐
│      Order      │◄───────────────────────────│    OrderItem    │
├─────────────────┤                            ├─────────────────┤
│ - orderId       │                            │ - menuItem      │
│ - table         │                            │ - quantity      │
│ - items         │                            │ - modifications │
│ - status        │                            │ - price         │
│ - createdAt     │                            └─────────────────┘
└────────┬────────┘
         │1
         │
         ▼1
┌─────────────────┐
│      Bill       │
├─────────────────┤
│ - billId        │
│ - subtotal      │
│ - tax           │
│ - tip           │
│ - total         │
└─────────────────┘
```

## Core Classes

### Table
- **Attributes**: tableId, capacity, status (AVAILABLE/OCCUPIED/RESERVED)
- **Methods**: occupy(), release(), isAvailable()

### TableStatus (Enum)
- AVAILABLE, OCCUPIED, RESERVED, CLEANING

### Order
- **Attributes**: orderId, table, items, status, createdAt
- **Methods**: addItem(), removeItem(), submit(), prepare(), serve()
- **Patterns Used**: State pattern

### OrderStatus (Enum)
- PLACED, PREPARING, READY, SERVED, BILLED, COMPLETED

### MenuItem
- **Attributes**: itemId, name, description, price, category
- **Methods**: getPrice(), isAvailable()

### Bill
- **Attributes**: billId, order, subtotal, taxRate, tip, total
- **Methods**: calculate(), addTip(), split()

### What ships in each version

- **v1 (both languages).** Tables, menu, orders, order items, and bills. Bill math is identical: `tax = subtotal x taxRate`, `total = subtotal + tax + tip` (Java `Bill` in Restaurant.java, Python `Bill` in restaurant.py).
- **Java v2 adds** `Reservation` with first-fit table assignment over `HashMap` order (storing the reservation even when no table fits), `OrderItem.cancel()` and quantity edits for order modification, and a `splits` map on `Bill` for split payments. **Java v3 is byte-identical to Java v2** for all three source files, so nothing described as v3-only exists in Java.
- **Python v2 is byte-identical to Python v1.** **Python v3 adds** `Reservation` (first-fit over dict insertion order, returns None when nothing fits, stores `reservation_time` without comparing it), a `WaitlistEntry` deque with fit-based skip-ahead seating, `Bill.split_evenly` (rounds each share to 2 decimals, so a $64.00 total split 3 ways yields 3 x $21.33 = $63.99, one cent unallocated), and a `KitchenDisplay` queue.
- **Concurrency.** Python v3's `KitchenDisplay` guards its pending, in-progress, and ready lists with a `threading.Lock` (the hand-off `queue.Queue` is self-synchronized) and offers `take_next_order(timeout)`. Nothing else in either language synchronizes: Java's service maps are plain `HashMap`, and Python v3's `Table.try_reserve` is a check-then-set with no lock.
- **Diagram vs code.** The class diagram shows a `Kitchen` class and a `Waiter` class; neither exists in the Java or Python sources. Python v3's `KitchenDisplay` is the only kitchen code in the unit. Treat the diagram as the design target and the sources as what is implemented.

### Data flow

Reservation or walk-in assigns a table (first fit by capacity), an order is opened against that table, items are added while the menu item's `available` flag is true, the order moves through PLACED to COMPLETED, and a bill is generated from the order's items with the caller-supplied tax rate. In Python v3 the order additionally flows through `KitchenDisplay.submit`, `take_next_order`, and `mark_ready`; in Java the same states are advanced through the service's `updateOrderStatus`.

## Key Design Decisions

1. **State for Orders**: Clean order workflow transitions
2. **Observer for Kitchen**: Real-time updates to kitchen display
3. **Strategy for Billing**: Different tax and tip calculations

## Complexity Analysis

- **Table search by capacity**: O(T) where T = tables
- **Order operations**: O(1)
- **Bill calculation**: O(I) where I = items in order
