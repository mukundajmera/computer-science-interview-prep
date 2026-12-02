# Amazon Locker Design

## Core entities

| Entity | Responsibility |
|---|---|
| `Locker` | Deposit/pickup orchestration, token map, cleanup operations |
| `Compartment` | Physical slot state and compatibility checks |
| `AccessToken` | Code, expiry, compartment mapping |
| `AllocationPolicy` (v2+) | Exact-size or fallback-size selection |
| `Reservation` (v3+) | Reserve-confirm lifecycle |

## Key APIs

### `Locker`
- `depositPackage(size) -> tokenCode | error`
- `pickupPackage(tokenCode) -> bool`
- `clearExpiredDeposits() -> int`
- `reserveCompartment(size) -> reservationId` (v3)
- `confirmDeposit(reservationId) -> tokenCode` (v3)
- `cancelReservation(reservationId) -> bool` (v3)

### `Compartment`
- `isAvailable()`
- `markOccupied()`
- `markAvailable()`
- `markOutOfService()` / `markInService()` (v2+)

## Class Diagram

This diagram restates "Core entities" and "Key APIs" above. The `(v2+)` and `(v3+)` members are marked as in those sections. Relationships are inferred from the entity table.

```mermaid
classDiagram
    class Locker {
        +depositPackage(size) tokenCode
        +pickupPackage(tokenCode) bool
        +clearExpiredDeposits() int
        +reserveCompartment(size) reservationId  v3
        +confirmDeposit(reservationId) tokenCode  v3
        +cancelReservation(reservationId) bool  v3
    }
    class Compartment {
        +isAvailable()
        +markOccupied()
        +markAvailable()
        +markOutOfService()  v2+
        +markInService()  v2+
    }
    class AccessToken {
        code
        expiry
        compartment mapping
    }
    class AllocationPolicy {
        exact-size or fallback-size  v2+
    }
    class Reservation {
        reserve-confirm lifecycle  v3+
    }

    Locker --> Compartment
    Locker --> AccessToken : token map
    Locker --> AllocationPolicy : size selection
    Locker --> Reservation
```

## Invariants
1. At most one active token per occupied compartment.
2. Pickup with valid token invalidates the token.
3. Expired tokens cannot be used for pickup.
4. Out-of-service compartments are never allocatable.

## Complexity
- Allocation scan: O(n compartments)
- Pickup by token: O(1) map lookup + O(1) state updates
- Expiry cleanup: O(active tokens)

## 📊 Diagrams

- [Deposit pickup lifecycle](./diagrams/deposit-pickup-lifecycle.mmd) - shows a compartment moving from available to occupied on deposit, to out of service when taken offline, and back to available on pickup or expiry cleanup, with the access token created and invalidated along the way.
