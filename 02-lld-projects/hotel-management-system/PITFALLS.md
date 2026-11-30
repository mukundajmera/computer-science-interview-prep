# Pitfalls

1. **Confusing Reservation with Management**:
   - *Pitfall*: Designing a system focused on future bookings, date overlaps, and availability search.
   - *Counterexample*: Building complex date-range overlap SQL queries instead of focusing on the real-time `DIRTY` -> `CLEAN` -> `INSPECTED` state machine.
   - *Fix*: Focus on the on-site operational aspect: present moment check-ins and real-time billing.
   - *Signal*: your design doc talks about dates; the interview asked about keys and housekeeping.

2. **Race Conditions in Billing**:
   - *Pitfall*: Using standard collections (`ArrayList`, `list`) for the Folio's charges without locks, leading to lost charges if the spa and restaurant bill the room simultaneously.
   - *Counterexample*: `balance += amount` without a lock. If thread A reads 0, thread B reads 0, both add 50, balance becomes 50 instead of 100.
   - *Fix*: Protect the Folio with a `ReentrantLock` (Java) or `threading.Lock` (Python), or use atomic concurrent data structures.
   - *Signal*: the lost-update trace above; any read-modify-write on money without a lock.

3. **Check-out without Settle**:
   - *Pitfall*: Allowing a guest to check out and the room to become vacant while an outstanding balance remains.
   - *Fix*: The `checkOut` method must validate that the `Folio` balance is zero before proceeding.
   - *Signal*: a room state transition that never consults the ledger.

4. **Concurrent Billing during Checkout**:
   - *Pitfall*: Validating the balance is 0, but a concurrent charge is added right before the room is marked empty.
   - *Fix*: Remove the room from the `activeStays` mapping *before* checking the balance. If the balance is > 0, rollback the removal and throw an exception.
   - *Signal*: a check-then-act sequence (validate balance, then vacate) with no synchronization between the two steps.

5. **Skipping Housekeeping States at Check-in**:
   - *Pitfall*: Letting `checkIn` accept any unoccupied room, so a guest gets a room that is `DIRTY` or merely `CLEAN` but unverified.
   - *Fix*: Only `INSPECTED` rooms are eligible; the `availableRooms` index in v3 contains only inspected rooms by construction, which makes the rule structural rather than a check anyone can forget.
   - *Signal*: eligibility computed from occupancy alone, with housekeeping status consulted nowhere.

6. **Leaking Active Keys after Check-out**:
   - *Pitfall*: Checking the guest out but leaving their `RoomKey`s valid, so a physical credential outlives the stay it belongs to.
   - *Fix*: Key deactivation is part of the check-out transaction, before the room is released; v3's `CopyOnWriteArrayList` keeps concurrent key issuance safe while this happens.
   - *Signal*: key lifecycle managed by a separate cleanup job or not modeled at all.

## Pattern Across the Six
The operational invariants are few and load-bearing: money settles before vacancy, inspection precedes check-in, keys die with the stay. Every pitfall here is one of those invariants left to convention instead of enforced by the code path.

## How to Catch Each in a Review
- Look for the money check inside `checkOut`; its absence is pitfall 3, its non-atomicity is pitfall 4.
- Grep every write to a folio for a surrounding lock; an unlocked one is pitfall 2.
- Trace who can set a room's status and who reads it at check-in; a missing `INSPECTED` gate is pitfall 5.
- Ask where keys are deactivated; "later" is pitfall 6.

## Interview Recovery Moves
- Caught on reservation-versus-management: reframe on the spot: "this system runs the property today; future bookings are a different system." The pivot itself earns credit.
- Caught on the concurrent-billing race: name the fix's ordering (unmap first, validate, roll back on failure) rather than just "add a lock".
- Caught on key leakage: tie deactivation to the check-out transaction and say what happens if the encoder call fails.

## Prevention Checklist While Designing
1. Write the three invariants on the board before any class: settle before vacancy, inspect before check-in, keys die with the stay.
2. For every read-modify-write on money, name the lock.
3. For every two-step state change, name what makes it atomic or what rolls back.

## Beginner vs Staff
A beginner's pitfalls are compile errors. A Staff candidate's pitfalls are invariant violations that compile fine: the charge that lands after settlement, the key that outlives the stay, the room handed over dirty. The review checklist above is how you catch them before production does.
