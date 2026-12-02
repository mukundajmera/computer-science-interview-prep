# Amazon Locker Design

## Core entities

| Entity | Responsibility |
|---|---|
| `Locker` | Deposit/pickup orchestration, token map, cleanup operations |
| `Compartment` | Physical slot state and compatibility checks |
| `AccessToken` | Code, expiry, compartment mapping |
| `AllocationPolicy` (v2+) | Exact-size or fallback-size selection |
| `Reservation` (v3+) | Reserve-confirm lifecycle |

### Data flow

1. `depositPackage(size)` asks the allocation policy for an available compartment of a compatible size, marks it occupied, creates an `AccessToken` with an expiry, and records the token in the `Locker` token map.
2. `pickupPackage(tokenCode)` looks the token up in that map. If it exists and has not expired, the compartment is marked available and the token is removed. Otherwise it returns `false` and nothing changes.
3. `clearExpiredDeposits()` walks the active tokens, removes the expired ones, frees their compartments and returns how many it cleared.

In `v3` the flow starts one step earlier: `reserveCompartment(size)` holds a compartment, and `confirmDeposit(reservationId)` turns that reservation into a normal deposit with a token.

### Worked numbers
With the `v3-optimized` defaults, a token lives for 7 days and a reservation for 3 minutes. For example, a locker with 30 compartments checks at most 30 of them per deposit. A pickup does one token map lookup, then scans the compartment list for the mapped compartment in the `v3-optimized` code, so at most 30 compartment checks. A sweep over 10 active tokens does 10 expiry checks and one compartment lookup for each.

### Failure handling and trade-offs
The allocation scan is simple but linear. The fallback policy raises the chance that a deposit succeeds by using a larger compartment, at the price that a large compartment used for a small package is not free for a large one. Keeping the clock injectable makes expiry testable without waiting.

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
