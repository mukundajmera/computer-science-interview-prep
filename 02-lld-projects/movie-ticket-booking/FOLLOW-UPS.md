# Movie Ticket Booking - Follow-Up Questions

## Follow-up questions
1. How would you run lock-expiry cleanup without blocking booking hot paths?
2. How would you handle partial payment success and rollback semantics?
3. How would you expose real-time seat-map updates to clients?
4. How would you introduce waitlists with fairness and anti-starvation guarantees?
5. How would you partition shows across nodes while preserving seat correctness?

### Answer outlines
The outlines use the code in this unit. Language is named where the code differs.

1. **Lock-expiry cleanup.** The code is lazy: a seat is released when `is_available` or `isAvailable` runs on it. Outline a periodic sweep that takes the show lock briefly and releases only seats whose lock is past the timeout and whose status is still `LOCKED`. Trade-off: a sweep costs a thread and lock time, lazy expiry costs stale seat maps.
2. **Partial payment success.** In Python v2 the payment callback books seats and cancels if they are gone, with a comment that a real system would refund. Outline a state `PAYMENT_CAPTURED` and a compensating refund. Trade-off: extra states against money held with no seat.
3. **Real-time seat map.** Push seat-status changes as events from `lock_seats`, `book_seats` and unlock to subscribers, and let clients treat the map as a hint, since the lock call decides. Trade-off: fan-out cost against polling delay.
4. **Waitlist fairness.** Keep a first-in queue per show. When a lock expires, offer the seats to the head of the queue for a short window. Trade-off: fairness against idle seats.
5. **Sharding.** A show owns its seats, so shard by show id and keep the lock inside the shard. Trade-off: a hot show is still one hot shard.

### Probes with a short answer
- **Atomic boundary:** in v3 it is the `Show` lock around check and lock (Python) or the `synchronized` `Show.lockSeats` (Java).
- **No double booking:** a seat moves `AVAILABLE` to `LOCKED` to `BOOKED` only through methods that hold the lock. Cancel on `CONFIRMED` is refused in v3.
- **What breaks first at 10x:** the single `BookingSystem` lock, because every booking takes it, even for different shows.

## Variants and extensions
1. Group booking with adjacency constraints.
2. Dynamic pricing policies by demand and timing.
3. Promo-code and refund policies as pluggable strategies.
4. Multi-currency payment abstraction with idempotent confirmation.

## Interviewer probes to prepare
- "What is the exact atomic boundary in your design?"
- "How do you prove no double booking under concurrent confirms?"
- "What breaks first at 10x show traffic?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
