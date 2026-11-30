# Code Walkthrough

## v1-basic
The v1 implementation focuses on the core domain models and basic workflows without complex thread-safety mechanisms.
- Defines basic `Room`, `Stay`, `Folio`, `Charge`, and `RoomKey` classes.
- The `HotelManager` class handles synchronous, single-threaded check-ins, check-outs, and charge postings.
- Simple enums for `HousekeepingStatus` (`CLEAN`, `DIRTY`, `INSPECTED`) and `RoomType`.

### What v1 Deliberately Omits
No locks, no indexes, no failure recovery. v1 exists to prove the domain model is right: a `Stay` is the aggregate root for a guest session, the `Folio` is the ledger attached to it, and housekeeping is a state machine on the `Room`, not a date-range problem.

## v2-extended
The v2 implementation introduces concurrency controls and robust thread handling.
- **Folio Concurrency**: Adds a `ReentrantLock` (Java) or `threading.Lock` (Python) to the `Folio` and `Room` classes to ensure thread-safe operations.
- **Room Allocation**: Uses `ConcurrentHashMap` for rooms and active stays. Protects `checkIn` with fine-grained room locks, though it still iteratively searches through all rooms.
- **Check-out Workflow**: Ensures a room's active stay cannot be concurrently billed by acquiring folio and room locks sequentially.

### What v2 Costs
Correctness arrives before performance: the linear room scan during `checkIn` and the lock acquisition order are accepted bottlenecks, named here so v3's changes read as deliberate removals.

## v3-optimized
The v3 implementation optimizes performance by reducing lock contention and lookup times.
- **Available Room Indexing**: Uses a concurrent `availableRooms` set grouped by `RoomType`. This eliminates the need to scan all rooms during `checkIn`.
- **Lock ordering during Check-Out**: In Java v3, the active stay is removed from `activeStays` map *before* validating the folio balance, placing it back if balance is non-zero, to prevent race conditions where a concurrent `postCharge` occurs during `checkOut`.
- **Thread-safe Key Lists**: Replaces standard array lists with `CopyOnWriteArrayList` in Java to prevent `ConcurrentModificationException` when keys are issued concurrently with read operations.

## Class Map
| Class | Role | Watch for |
| --- | --- | --- |
| `HotelManager` | Facade for check-in, check-out, charge posting | Where it acquires room versus folio locks. |
| `Room` | Physical room plus `HousekeepingStatus` | The `DIRTY -> CLEAN -> INSPECTED` transitions and who may make them. |
| `Stay` | Aggregate root for one guest session | Lifecycle: created at check-in, ended only at a settled check-out. |
| `Folio` | Ledger of `Charge` items | Per-folio lock; the balance is derived, never stored loosely. |
| `RoomKey` | Access credential linked to a stay | Deactivation on check-out; concurrent issuance in v3's copy-on-write list. |

## End-to-End Trace: Check-Out with a Concurrent Charge
1. Guest requests check-out; `HotelManager` removes the stay from `activeStays` first.
2. The spa calls `postCharge` for the room; with no active stay mapping, the charge is rejected instead of landing on a closing folio.
3. Check-out validates the folio balance. Non-zero: the stay is placed back and the operation fails loudly. Zero: proceed.
4. All `RoomKey`s for the stay deactivate; the room flips to `DIRTY`.
5. Housekeeping later walks the room through `CLEAN` to `INSPECTED`, making it eligible for the next check-in.

## Invariants to Verify While Reading
- A room with a non-zero folio balance is never vacant.
- An `INSPECTED` status is required before check-in; no path skips it.
- Every charge belongs to exactly one folio, and a closed stay accepts none.
- Key deactivation is part of check-out, not a separate cleanup.

## Reading Order
`HotelManager` facade first for the workflow shape, then `Folio` and `Room` for the locks, then the v3 `availableRooms` index and the check-out ordering trick, and finally the key list change. Each version answers the bottleneck the previous one names.

## Beginner vs Staff
A beginner reads top to bottom and retells the classes. A Staff candidate reads the diffs between versions: v1 proves the model, v2 buys correctness with locks, v3 removes the two costs v2 accepted.
