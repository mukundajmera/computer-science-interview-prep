# Movie Ticket Booking - Common Pitfalls

## Common pitfalls
1. Check-then-lock race on seat selection.
2. Confirming bookings without validating lock ownership.
3. Releasing seats on timeout even after confirmation.
4. Allowing cancel operations by non-owners.
5. Breaking prior API contracts while adding `v3` methods.

### Details for pitfalls 6 to 10 (added)
Each entry below gives what goes wrong, why a candidate does it, how to notice it, and the fix.

#### 6. Cancel frees seats that are already sold
- **What goes wrong:** cancelling a `CONFIRMED` booking sets its seats back to `AVAILABLE`, so they can be sold twice. In Python v1 and v2 and Java v1 and v2, `Booking.cancel` unlocks each seat without checking its status.
- **Why:** the candidate thinks of cancel as the undo of lock, and forgets that confirm already happened.
- **Notice:** a test that confirms, cancels, then books the same seat with another user succeeds.
- **Fix:** refuse cancel on `CONFIRMED`, or route it to a separate refund path. v3 refuses it in both languages.

#### 7. Check-then-lock in two passes with no lock
- **What goes wrong:** two users both pass the availability check and both lock. In v1 (Python and Java) there is no lock around `lock_seats`.
- **Why:** the single-thread demo always works, so the race is invisible.
- **Notice:** run two threads that request the same seat many times and count the winners.
- **Fix:** hold one lock across the check and the lock, as v3 does.

#### 8. Expiry that is only lazy
- **What goes wrong:** a lock past its timeout still counts as held until someone touches the seat, and in v3 an expired lock can still be confirmed if nobody else took it (Python and Java).
- **Why:** expiry is checked on the read path only, and the confirm path checks owner and status.
- **Notice:** lock, wait past the timeout, then confirm. It succeeds.
- **Fix:** check lock age inside confirm, or run a sweep.

#### 9. Treating the payment argument as a payment
- **What goes wrong:** v3 only rejects a blank payment method string (Python `confirm_booking`, Java `confirmBooking`). Nothing charges anything, and Python v1 ignores the argument.
- **Why:** the interview scope says payment is a state transition, and the candidate stops there.
- **Notice:** a booking confirms with any non-blank text.
- **Fix:** state the simplification, and name where a payment step and refund would go.

#### 10. Callback races on the async path
- **What goes wrong:** Python v2 returns `True` from `confirm_booking` before the payment thread finishes. The callback then confirms or cancels with no lock around the seat change.
- **Why:** the candidate wires a callback but keeps single-thread assumptions.
- **Notice:** the return value says success while the booking is still `PENDING`.
- **Fix:** take the same lock in the callback, and return a pending state.

## Why these fail interviews
- They expose correctness gaps under realistic contention.
- They hide weak state-transition discipline.
- They create avoidable regressions in tests and demos.

## Mitigations
- Use atomic lock acquisition for full seat set.
- Centralize lifecycle transition guards in one service boundary.
- Add compatibility wrappers when renaming or reordering method signatures.
- Add explicit timeout and cancellation tests.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Concurrency in LLD](../../00-theory/system-design-fundamentals/concurrency-in-lld.md)
