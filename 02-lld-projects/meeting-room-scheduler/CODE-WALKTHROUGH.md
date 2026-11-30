# Meeting Room Scheduler - Code Walkthrough

## End-to-End Booking Flow
1. A client calls `bookMeeting` on `MeetingRoomScheduler` providing the required `capacity`, `Interval`, `amenities`, and a list of `attendees`.
2. The `Scheduler` iterates through available rooms or delegates to a `RoomAllocationStrategy` to find a suitable room.
3. The `BestFitAllocationStrategy` filters rooms based on capacity, amenities, and availability during the requested interval. It then sorts the valid rooms by capacity (ascending) to find the "best fit" and returns the first one.
4. The `Scheduler` attempts to book the selected room. The room has thread-safe controls to ensure no other threads can double-book it for overlapping intervals.
5. Once successfully booked, the `Scheduler` calls `onMeetingBooked` on all registered `NotificationListener` instances to notify attendees.

## Concurrency Control
- **Per-Room Locks**: Each `MeetingRoom` maintains its list of bookings. To handle concurrent bookings safely, checking for availability and inserting the booking are synchronized or lock-protected within the room instance.
- This prevents the classic "check-then-act" race condition where two threads might see a room as available and both attempt to book it.

## Attendee Notification Hooks
- Uses the Observer pattern.
- Interfaces like `NotificationListener` allow decoupling the scheduling logic from email/SMS notification logic.

## Query APIs
- Finding common free slots requires extracting all meetings for a set of users, merging their intervals, and finding the inverse (gaps).
- Querying the last 20 meetings can be done by maintaining a sorted history per user or room.

## Class Map
| Class | Role | Watch for |
| --- | --- | --- |
| `MeetingRoomScheduler` | Facade: booking, cancellation, queries | Where it delegates to the strategy versus the room. |
| `RoomAllocationStrategy` | Pluggable room selection | The interface boundary that lets allocation policy change without touching booking. |
| `BestFitAllocationStrategy` | Smallest sufficient room | The capacity-ascending sort after filtering; waste is minimized, not search cost. |
| `MeetingRoom` | A room plus its bookings | The per-room lock guarding check-and-insert as one atomic step. |
| `Interval` | `[start, end)` time range | The half-open convention; it is what makes back-to-back meetings legal. |
| `NotificationListener` | Observer hook | Notifications fire after the booking is durable, never before. |

## End-to-End Trace: Two Threads, One Room
1. Threads A and B both call `bookMeeting` for overlapping intervals; the strategy returns the same best-fit room to both.
2. Thread A acquires the room's lock, checks availability, inserts, releases.
3. Thread B acquires the same lock, re-checks availability inside the lock, sees the overlap, and fails cleanly.
4. The scheduler may then ask the strategy for the next-best room; the double-booking never happens because the check and the insert shared one lock.

## Invariants to Verify While Reading
- A room never holds two bookings whose intervals overlap (`start1 < end2 && start2 < end1` is the overlap test).
- Availability check and booking insert are atomic per room.
- Notifications fire only after the booking is recorded.
- Intervals are half-open: an ending time equals a starting time without conflict.

## Reading Order
`Interval` first (the math everything depends on), then `MeetingRoom` (the concurrency unit), then the strategy pair (the policy seam), then the facade (the workflow), and finally the notification hook (the integration seam).

## Pacing for a Verbal Walkthrough
Spend most time on step 4 of the booking flow and the two-thread trace; they carry the concurrency story. The strategy and observer seams get one sentence each: they exist so policy and integrations can change without reopening the booking path.

## Beginner vs Staff
A beginner reads the facade and retells the flow. A Staff candidate reads the room's lock scope, the strategy seam, and the half-open interval convention, because those are the three places this system can silently go wrong.
