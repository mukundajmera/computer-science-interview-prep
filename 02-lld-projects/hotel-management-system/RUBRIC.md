# Rubric

## 1. Domain Modeling (L4 - L5)
- **L5 (Senior)**: Distinctly models Housekeeping, Check-in/out, Folio Ledger, and Room Keys. Understands that a `Stay` is an aggregate root that manages the lifecycle of a guest session.
- **L4 (Beginner)**: Basic functionality works, but might merge Folio and Stay or fail to distinguish between a Reservation (future) and a Stay (current).

## 2. Check-in/Check-out Workflow (L4 - L6)
- **L6 (Staff)**: Explains the exact failure trace if a room key fails to encode after the room is marked occupied (e.g., requires compensating transactions).
- **L5 (Senior)**: Strictly enforces that rooms must be `INSPECTED` to check-in. Check-out marks rooms `DIRTY` and deactivates all linked `RoomKey`s.
- **L4 (Beginner)**: Checks in guests and checks out, but misses edge cases like key deactivation or room status progression.

## 3. Financial/Ledger Integrity (L4 - L5)
- **L5 (Senior)**: Uses thread-safe operations for `Folio` charges. Validates that `Folio` balance must be 0 to check out and handles concurrent billing during checkout.
- **L4 (Beginner)**: Maintains a ledger but lacks concurrency control for simultaneous charges. Might just use an integer addition without tracking `Charge` items.

## 4. Concurrency & Thread Safety (L4 - L7)
- **L7 (Staff)**: Explains scaling limits (e.g., monolithic lock contention at 11:00 AM) and proposes partitioning by wing/building. Uses indexed structures (like `availableRooms`) to optimize `checkIn`.
- **L6 (Staff)**: Demonstrates failure trace where a `postCharge` arrives during a `checkOut`, and correctly orders map removal and locks to prevent phantom charges.
- **L5 (Senior)**: Uses appropriate fine-grained locking (`ReentrantLock` per room/folio) instead of global manager locks.
- **L4 (Beginner)**: Minimal thread safety, possibly relying on global `synchronized` methods, causing bottlenecks.

## Weak vs Strong Signals
- **Domain modeling:** weak answers model bookings and date ranges; strong answers model the operational day: stays, folios, housekeeping states, keys.
- **Workflow:** weak answers treat check-out as a status flip; strong answers enforce settlement, key deactivation, and the dirty-room transition as one unit.
- **Ledger:** weak answers store a balance integer; strong answers keep an append-only list of `Charge` items behind a per-folio lock.
- **Concurrency:** weak answers synchronize the manager; strong answers lock per room and per folio and can narrate the check-out race and its fix.

## Red Flags
- Date-range availability queries in a system asked to run a property's present day.
- A check-out path that never reads the folio.
- `balance += amount` anywhere without a named lock.
- Keys whose lifecycle is "cleaned up later".

## Mid-Interview Probes
- The spa posts a charge while the guest is checking out: walk the interleaving and say exactly where your code rejects the charge.
- The key encoder call fails after the room is marked occupied: what state is the system in, and what compensates?
- It is 11:00 AM and every checkout happens at once: where does the design serialize, and how would you partition it?

## Anchoring a Score
Score the workflow dimension on the three invariants (settle before vacancy, inspect before check-in, keys die with the stay). A candidate who states and enforces all three is at L5 on workflow even with plain data structures; one who misses any is capped at L4.

## Common Borderline Calls
- Per-room locks but a linear `checkIn` scan: L5 concurrency, not L6; the index is what separates them.
- Balance checked at check-out but check-then-act: credit the intent, cap ledger integrity below L5 until the ordering fix appears.

## Evidence to Ask For
- The exact line that rejects a charge for a stay no longer in `activeStays`.
- The housekeeping transition history of one room across a full check-out to check-in cycle.
- One sentence on why the folio hangs off the stay and not the room.

Rubric levels and thresholds are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner implements the happy path and calls it done. A Staff candidate writes the three invariants first, then shows every workflow step as enforcement of one of them, and saves the cleverness for the failure traces.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
