# Meeting Room Scheduler - Common Pitfalls

## 1. Global Lock Bottlenecks
- **Signal**: Synchronizing the entire `bookMeeting` method on the `Scheduler` object.
- **Root Cause**: Developer attempts to prevent double-booking the easy way.
- **Mitigation**: Use fine-grained locking per `MeetingRoom` instance to allow concurrent bookings for different rooms.
- **Validation**: concurrent bookings for distinct rooms complete in parallel; only same-room contenders serialize.

## 2. Incorrect Boundary Check for Back-to-Back Meetings
- **Signal**: Rejecting back-to-back meetings (e.g., A ends at 10:00, B starts at 10:00).
- **Root Cause**: Using `<=` or `>=` incorrectly in interval overlap checks.
- **Mitigation**: Overlap formula should strictly be `start1 < end2 && start2 < end1`.
- **Validation**: a meeting ending at 10:00 and another starting at 10:00 both succeed; a one-minute overlap still fails.

## 3. Attendee Calendar Desync
- **Signal**: If a booking fails midway, some users have it on their calendar while others don't.
- **Root Cause**: Lack of transactional boundaries when adding meetings to user lists.
- **Mitigation**: Use atomic operations or rollback logic if a partial failure occurs.
- **Validation**: force a failure after the first attendee update; no attendee retains the phantom meeting.

## 4. Non-Thread-Safe Room Reservation (Check-then-Act)
- **Signal**: Checking if a room is available, then in a separate un-synchronized block adding the meeting.
- **Root Cause**: Race condition between the check and the act.
- **Mitigation**: The check and insertion must happen atomically within a synchronized block or `ReentrantLock`.
- **Validation**: two threads race one room for the same slot; exactly one booking exists afterward.

## 5. Notifying Before the Booking Is Durable
- **Signal**: `NotificationListener` calls fire before the booking is fully recorded, so a later failure leaves attendees invited to a meeting that does not exist.
- **Root Cause**: Treating notification as part of the booking step rather than a consequence of it.
- **Mitigation**: Fire `onMeetingBooked` only after the room's booking list has been updated and the lock released.
- **Validation**: a booking that fails at the last step produces zero notifications.

## 6. Strategy Returns a Room Without Rechecking Under Lock
- **Signal**: Trusting the `BestFitAllocationStrategy` result as final, then inserting without re-validating availability inside the room's lock.
- **Root Cause**: The strategy reads availability outside any lock; its answer is stale the moment it returns.
- **Mitigation**: Treat the strategy's choice as a hint; the room re-checks availability under its own lock before inserting.
- **Validation**: the two-thread trace in the code walkthrough: the loser re-checks, sees the overlap, and fails cleanly.

## Pattern Across the Six
Every pitfall is a gap between checking and committing: intervals checked with the wrong operator, rooms checked outside the lock, attendees notified before the commit, strategy answers trusted past their validity. Correct booking systems make each check-and-commit pair atomic and ordered.

## Interview Recovery Moves
- Caught on the boundary: state the half-open convention `[start, end)` first, then the overlap formula follows mechanically.
- Caught on global locking: name the contention cost (all rooms serialize) before naming the fix (per-room locks).
- Caught on stale strategy results: say the strategy proposes and the room disposes; the final availability check lives under the room's lock.

## Prevention Checklist While Designing
1. Fix the interval convention (`[start, end)`) before writing any comparison.
2. Draw the lock boundary: the room owns its bookings; nothing outside the lock mutates them.
3. Order the commit: record the booking, release the lock, then notify.

## Beginner vs Staff
A beginner's bugs are in the overlap formula. A Staff candidate's remaining risks are ordering bugs: what is checked where, under whose lock, and what fires after commit. Saying that out loud is the difference.
