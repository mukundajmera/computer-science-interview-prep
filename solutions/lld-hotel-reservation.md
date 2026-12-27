# Coach Answer: Hotel Reservation System

## The problem in one minute
Design a single-hotel reservation system that lets guests search available rooms by date range, type, and capacity, book per-room-night stays (up to 30 nights), handle check-in (3:00 PM) and check-out (11:00 AM), and process cancellations (full refund more than 24 hours before check-in; 50% charge within 24 hours). The primary challenge is keeping inventory accurate and preventing double bookings under concurrent demand.

## Requirements to confirm
- **Functional:** `searchAvailableRooms(checkIn, checkOut, type)`, `makeReservation(guest, room, checkIn, checkOut)`, `checkIn(reservationId)`, `checkOut(reservationId)`, `cancelReservation(reservationId)`, and dynamic pricing (seasonal/weekend rates) with an abstract payment interface.
- **Non-functional:** Strict concurrency control to prevent double-booking, accurate availability, and clean extensibility toward multiple hotels.
- **Constraints:** Per-room-night bookings, `checkout > checkin` date validation, room capacity enforcement, and 30-night maximum stay.

## Core design
- **`Hotel`, `Room`, `Guest`, `Reservation`:** Core domain entities. `Reservation` tracks booking states (`PENDING`, `CONFIRMED`, `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED`), while `Room` tracks physical `RoomStatus` (`OCCUPIED` on check-in, `CLEANING` on check-out).
- **`RoomInventory`:** Tracks day-by-day room availability (`O(R × 365)` space for `R` rooms), enabling `O(R × D)` availability searches over `D` days and `O(D)` blocking during booking.
- **`PricingStrategy`:** Strategy pattern interface with `StandardPricing`, `SeasonalPricing`, and `WeekendPricing` implementations decoupled from `Room` and `Reservation`.

Booking validates dates, capacity, and overlap (`!checkOut.isBefore(res.getCheckInDate()) && !checkIn.isAfter(res.getCheckOutDate())`), creates a `PENDING` reservation with calculated taxes/deposits, and transitions to `CONFIRMED` once payment succeeds.

## Key trade-offs
- **Pessimistic locking vs. optimistic locking:** Acquiring a `ReentrantReadWriteLock` (Java) or `threading.RLock` (Python) to double-check availability and book atomically avoids the frustrating UX of failing at the final step; optimistic versioning fits read-heavy, low-conflict workloads.
- **`RoomInventory` daily map vs. dynamic reservation scan:** Scanning all reservations on every search degrades as booking history grows; a daily inventory map trades `O(R × 365)` memory for predictable `O(R × D)` queries.
- **`PricingStrategy` vs. conditionals on `Room`:** Strategy classes isolate seasonal and weekend rate rules without modifying core entities.

## Failure modes and follow-ups
- **Concurrent last-room race condition:** Two guests booking the same room and dates simultaneously are serialized by the write lock; the second fails the locked availability re-check with `RoomNotAvailableException`.
- **Mid-booking payment failure:** If payment fails after creating a `PENDING` reservation, the transaction rolls back and releases the blocked nights back to `RoomInventory`.
- **Multi-hotel scaling:** Expanding beyond one hotel requires replacing in-process locks with database-level ACID transactions or distributed locks and partitioning inventory by property.

## Go deeper
[Hotel Reservation System Strong Answer](../02-lld-projects/hotel-reservation/STRONG-ANSWER.md)
