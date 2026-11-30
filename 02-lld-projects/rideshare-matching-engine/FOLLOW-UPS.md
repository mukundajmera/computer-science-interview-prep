# Rideshare Matching Engine - Follow-Up Questions

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Design Document](DESIGN.md)

## Follow-up questions

1. **How would you scale this matching engine across multiple servers?**
   * Expected Answer: The in-memory data structures must be migrated to a distributed database (e.g., Redis for active states, PostGIS/ElasticSearch for spatial queries). A pub/sub system like Kafka would act as the transaction ledger for state transitions.
   * *Expected direction:* the atomic allocation moment survives the move as a conditional write (compare-and-set on the driver row); everything else is plumbing around it.

2. **How do you handle driver location updates efficiently at scale?**
   * Expected Answer: Location updates are extremely noisy. Instead of processing every ping, implement client-side batching or rate limiting. On the backend, use a memory-optimized spatial index (QuadTree, Geohash, S2) such as Redis geospatial indices instead of simple lists.
   * *Expected direction:* throttle at the source, index at the sink; the matching path only ever queries the index.

3. **What happens if a driver disconnects while in the `ACCEPTED` state?**
   * Expected Answer: Implement a heartbeat or TTL mechanism. If a driver misses X heartbeats, a background worker transitions their state to `IDLE` or `OFFLINE`, and the assigned `Trip` is rolled back and re-queued in the matching engine for another driver.
   * *Expected direction:* the heartbeat converts silence into an event, and the re-queue must be idempotent so a reconnecting driver cannot resurrect the old assignment.

## Variants and extensions

* **Shared Rides (Carpooling)**: Extend the system to allow a single `Driver` to have multiple `Trip`s concurrently, where the route is dynamically re-optimized using a VRP (Vehicle Routing Problem) algorithm to pick up/drop off multiple riders without violating constraints like maximum seats or delay bounds.
  * *Expected direction:* the allocation invariant relaxes from one-trip-per-driver to a capacity constraint; state per trip stays linear.
* **Scheduled Rides**: Add a temporal component where trips are placed in a deferred queue and only enter the matching pool a set time before their start requirement.
  * *Expected direction:* a scheduled trip is a normal trip with a delayed arrival into `requestRide`; the matching core does not change.

## Interviewer probes to prepare

* "Show me exactly where you ensure that two riders requesting a ride at the same millisecond don't get assigned the same driver."
  * *Direction:* the per-driver atomic IDLE-to-ACCEPTED transition inside the candidate loop; point at the lock or CAS and the fall-through on failure.
* "Your distance calculation is $O(N)$ against all idle drivers. Can you explain the time complexity if we have 100,000 drivers online?"
  * *Direction:* brute force stays O(N); the v3 `SpatialIndex` buckets drivers into geohash cells so the query touches O(1) buckets plus their contents.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: scaling storage, batching pings, the disconnect heartbeat.
- **Senior** probes invariants: what the allocation atomic becomes over a network, and how re-queue stays idempotent.
- **Staff** probes the market: how surge feeds back into supply, and what scheduled or shared rides do to the matching pool.

## Beginner vs Staff
A beginner sorts a list and locks the world. A Staff candidate keeps the global lock for the snapshot only, lets each driver guard its own state, and describes the distributed version as the same invariant carried by a conditional write.

## How to Run the Discussion
- Anchor every scale answer to the allocation invariant; it is the only piece that is hard to distribute.
- Treat the disconnect question as two events: detecting the loss, and safely undoing the assignment.

## Signals Interviewers Listen For
- Snapshot-then-lock-per-driver named as the contention fix.
- Heartbeat/TTL converting silence into a state transition.
- Idempotent re-queue so a late reconnect cannot double-assign.
- Surge described as market feedback, not just a formula.
Depth on one question beats a tour of all three.
The same-millisecond probe is the deciding question; rehearse it.
