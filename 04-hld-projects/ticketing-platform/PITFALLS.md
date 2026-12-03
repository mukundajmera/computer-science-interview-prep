# Ticketing Platform — Common Interview Pitfalls

## 1. Modeling Seats as Simple Inventory Counts

Seat inventory is non-fungible. Missing per-seat identity leads to oversell edge cases.

## 2. Long Database Locks for Entire Checkout

Holding DB transactions for minutes blocks throughput and causes lock contention storms.

## 3. No Hold Expiry Ownership Check

Booking without validating hold owner and hold TTL enables duplicate or stale purchases.

## 4. Missing Idempotency for Booking/Payment

Retries without idempotency create duplicate bookings and payment confusion.

## 5. Ignoring Onsale Admission Control

Without queue/rate control, even healthy downstream services collapse at launch time.

## 6. Coupling Search and Booking Paths

Search traffic spikes should not degrade the correctness-critical booking path.

## 7. No Recovery/Reconciliation Story

Real systems need post-failure reconciliation for partial payment/booking outcomes.

## 8. Holds That Never Release

A hold TTL that only blocks the original buyer but never actively frees the seat leaks inventory during an onsale; an expiry sweeper (or lazy release on read) must return expired holds to the available pool, or a 100,000-seat stadium appears sold out while thousands of seats sit stranded in dead holds. The tell: availability only decreases, never recovers, as the onsale progresses, even while would-be buyers keep seeing sold-out errors for seats nobody actually owns or will ever buy, because the holds expired silently and nothing ever freed them back to the pool.

## 9. Charging Before the Hold Is Confirmed

Taking payment before a seat hold is secured reverses the safe order: money moves, then booking fails, and support inherits the mess. Hold first, confirm the hold is valid and owned by this buyer, then charge, then book - with reconciliation for any partial outcome (charged but not booked, booked but not ticketed), each with a defined resolution path.

## 10. Queue Tokens Not Enforced on Booking

An onsale queue that only gates the event page is theater; users who reach the booking API directly skip admission control. The booking path itself must validate a queue token, or the 10,000 reservation QPS burst assumption is fiction and the hold machinery melts exactly when it is needed most: the first minute of a hot onsale, when reservation attempts peak at 10,000 QPS.

---

## Quick Self-Check

- Did I define seat state transitions?
- Did I isolate high-contention write path?
- Did I include idempotency and retry handling?
- Did I describe degraded mode during spikes?
