# Quick Commerce Delivery — Common Interview Pitfalls

## 1. Confusing Catalog With Deliverable Inventory

Catalog presence does not guarantee one-hour deliverability from nearby centers.

## 2. Ignoring Geo-Locality in Availability Queries

Without proximity filtering, read latency and relevance degrade quickly.

## 3. No Strong Inventory Commit Strategy

Eventual decrements alone can oversell under concurrent order placement.

## 4. Cache Without Invalidation Discipline

Fast caches become harmful when stale values persist during spikes.

## 5. One Shared Critical Path

Combining read and write bottlenecks causes cascading failures under load.

## 6. Missing Idempotency on Order Creation

Client retries can produce duplicate orders when no idempotency key is enforced.

## 7. No Degraded Strategy

A practical design must state what still works if reservation or geo services are degraded.

## 8. Geo Resolution Only on the Browse Path

Orders placed without re-resolving the nearest stocked center can route to a center that cannot fulfill them. Browse-time proximity is a cache decision; order-time proximity is a correctness decision, and the two can disagree after the user moves or a center sells out. Re-resolve (or validate) the fulfilling center inside the strongly consistent reservation step, not from the stale browse result.

## 9. Ignoring the Substitute/Unavailable Contract

Checkout that assumes every line is in stock breaks on the first partial basket; FR4 requires explicit substitute/unavailable outcomes per line. A candidate who never mentions partial baskets has not read the requirements; the order API should return per-line outcomes so one out-of-stock item fails only that line, not the whole order.

## 10. Hot-Item Decrement Without Versioning

A viral SKU at one center serializes decrements on one row; without OCC or a versioned update, retries oversell or livelock under the 1K-2K order QPS peak. The fix is a conditional decrement (compare-and-set on remaining count or row version) so exactly one of two racing checkouts commits, plus an idempotency key so a retried commit is a no-op.

## 11. Serving Availability From the Transactional Store

Answering 20K availability QPS from the same SQL store that owns decrements couples the read spike to the write path; availability belongs on a short-lived cache with bounded staleness and an explicit invalidation trigger on reservation events.

---

## Quick Self-Check

- Did I separate read and write consistency requirements?
- Did I model center-level inventory state?
- Did I define lock/OCC behavior for decrements?
- Did I include cache fallback behavior?
