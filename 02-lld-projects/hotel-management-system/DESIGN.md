# Design

## Architecture

The Hotel Management System is centered around the operational flow of managing rooms and guest stays.

```mermaid
classDiagram
    class HotelManager {
        -Map rooms
        -Map activeStays
        +checkIn(guest, requestedType)
        +checkOut(roomId)
        +postCharge(roomId, charge)
        +updateRoomStatus(roomId, status)
    }

    class Room {
        -String id
        -RoomType type
        -HousekeepingStatus status
        -boolean isOccupied
        +markDirty()
        +markClean()
        +markInspected()
    }

    class Stay {
        -String id
        -Guest guest
        -Room room
        -Folio folio
        -List~RoomKey~ keys
        +addKey(key)
        +deactivateKeys()
    }

    class Folio {
        -String stayId
        -List~Charge~ charges
        -double balance
        +addCharge(charge)
        +processPayment(amount)
    }

    class Charge {
        -String description
        -double amount
        -LocalDateTime timestamp
    }

    class RoomKey {
        -String keyId
        -String roomId
        -boolean isActive
        +activate()
        +deactivate()
    }

    HotelManager --> Room
    HotelManager --> Stay
    Stay --> Room
    Stay --> Folio
    Stay --> RoomKey
    Folio --> Charge
```

## Data Model

- **HousekeepingStatus (Enum)**: `DIRTY`, `CLEAN`, `INSPECTED`
- **Room**: `id` (String), `type` (Enum), `housekeepingStatus` (HousekeepingStatus), `isOccupied` (boolean)
- **Folio**: `stayId` (String), `charges` (Thread-safe List), `balance` (AtomicDouble or protected by lock)
- **Charge**: `id` (String), `amount` (double), `description` (String), `timestamp` (Date)
- **RoomKey**: `keyId` (String), `roomId` (String), `isActive` (boolean)

## Worked Example

A guest with a 2-night stay at 100.00 per night plus a 12.50 minibar charge owes 212.50. `settle_folio` of 212.50 brings the balance to 0, and then `check_out` can proceed. A payment of 250.00 raises "Overpayment not allowed" in the v3 Python `Folio.process_payment`. A check-out with a balance above 0 raises "Folio must be settled before check-out". The amounts are illustrative.

### Code notes (v3 Python, `hotel_management_system.py`)

- `check_in` holds the manager lock, scans the rooms, and takes a room only when its type matches, it is not occupied and its status is `INSPECTED`. It returns `None` when there is no match.
- `check_out` removes the stay, deactivates its keys, marks the room vacant and `DIRTY`.
- `Folio.balance` is a Python float starting at `0.0`, and the Java v3 `Folio` also keeps a `double` balance (line 54). `PROBLEM.md` and `APPROACH.md` ask for integer minor units, so this is a difference between the text and the code in both languages; `DESIGN.md` itself lists `AtomicDouble` in the data model above.

### Trade-offs

One manager lock makes check-in and check-out simple and correct, but every desk operation waits on it. Striping by room, as the v3 goal says, lets different rooms proceed in parallel at the cost of more locks to order.

## Concurrency Strategy
- **Room Assignment Lock**: A global reentrant lock or `ConcurrentHashMap.compute()` is used when assigning a room during check-in to prevent double-booking.
- **Folio Lock**: Each `Folio` instance maintains its own lock to synchronize `addCharge()` and `processPayment()` operations, preventing data races if a guest visits the restaurant while the minibar is being restocked and charged.

## Versions & Iterations

### v1-basic
- **Goal:** Minimal viable implementation of room management and single-thread folio processing.
- **Features:** 
  - Basic `HousekeepingStatus` state machine (`DIRTY`, `CLEAN`, `INSPECTED`).
  - Standard check-in and check-out workflows in a single-threaded environment.
  - Simple `Folio` list of charges without concurrency controls.

### v2-extended
- **Goal:** Add thread safety and support overlapping stay bookings using half-open date ranges.
- **Features:**
  - Concurrent `Folio` charges: Multiple threads can post charges (e.g., restaurant, minibar) via synchronized blocks or ReentrantLocks preserving integer-minor-unit balances.
  - Thread-safe room allocation avoiding double-assignment.
  - Half-open dates `[start, end)` for stay duration checking.

### v3-optimized
- **Goal:** Performance optimizations and lock-free/striped concurrency.
- **Features:**
  - Striped locking or `ConcurrentHashMap.compute()` for atomic room assignment.
  - Optimized financial calculations.
