# Inventory Management — Follow-Up Questions

## 1. How would you prevent duplicate mutation requests?
Use idempotency keys stored per warehouse mutation window.

## 2. How would you add reservation TTL?
Create reservation records with expiry and periodic cleanup/release.

## 3. How would you scale to multi-region warehouses?
Partition ownership by warehouse region and use asynchronous replication.

## 4. How would you support auditability?
Append immutable stock-mutation events and derive current state.

## 5. How would you avoid alert storms?
Add threshold-crossing semantics and cooldown windows per product.

## Expected direction per question

1. Duplicate mutations: the key insight is scoping the idempotency key to the mutation window (per warehouse, per time window), not a global forever-key, so storage stays bounded while retries stay safe.
2. Reservation TTL: expiry must be lazy-checked on read and actively swept by a cleanup pass; either alone leaves edge cases (a TTL'd reservation never read again would hold stock forever without the sweeper).
3. Multi-region: warehouse-region partitioning gives a single writer per stock item; cross-region reads tolerate replication lag because availability is a hint, not a reservation.
4. Auditability: events are the source of truth; current state is a derived fold. This also gives free replay for debugging disputed mutations.
5. Alert storms: crossing semantics mean the alert fires on the transition across the threshold; the cooldown window covers flapping (stock oscillating around the threshold).

## Additional follow-ups to prepare

1. **How do you handle concurrent reservations on the last unit of stock?**
   - *Answer strategy*: Serialize per product/warehouse (lock or single-writer partition) so the decrement-and-check is atomic; the loser gets a clean out-of-stock result, never oversell.
2. **What happens when a reserved order is cancelled?**
   - *Answer strategy*: Release the reservation explicitly and emit a mutation event so the audit trail shows the hold and the release as separate facts.
3. **How would you support stock transfers between warehouses?**
   - *Answer strategy*: Model as two mutations (out at source, in at destination) with a transfer record; discuss whether you need a two-phase commit or can tolerate an in-transit state.

## Level expectations

- **Mid-level**: idempotency keys, TTL sweeper, and basic event-sourcing sketch.
- **Senior**: atomic last-unit handling, transfer modeling, and alert flapping control.
- **Staff**: multi-region ownership with explicit consistency boundaries, and the operational story (replay, backfill, dispute resolution) that audit events enable.

## Questions to ask back

- "Is overselling ever acceptable, or must availability checks be strongly consistent?"
- "What is the expected reservation lifetime: seconds (checkout) or days (backorder)?"
- "Do alerts go to humans (cooldown matters) or to automation (idempotent re-delivery matters more)?"
- "Are transfers between warehouses in scope for v1, or a later version?"

## Interviewer probes to prepare

- *Probe*: "Your TTL sweeper runs every minute. A reservation expires at second 1 of the window. Is that stock available for the next 59 seconds or not?"
  - *Response*: It is unavailable until the sweep or until a read lazily observes expiry; that is why lazy expiry checks on read complement the periodic sweep.
- *Probe*: "Two regions both show one unit available. Two buyers reserve simultaneously. What did your design just do?"
  - *Response*: If the unit lives in one region, that region's single writer serializes the two reservations and one fails; cross-region double-availability is a read-replica artifact, not a second unit.

## Variants and Extensions

The three extensions the unit's own [APPROACH](./APPROACH.md) step "Close with extensions" suggests ending with:
- Reservation holds with a time to live.
- Event sourcing and an audit trail.
- Distributed inventory ownership with conflict handling.

The "Extension interactions" section below covers how these affect each other.

## Extension interactions

- Idempotency keys and event sourcing reinforce each other: a retried mutation dedupes against the event log, and the log is also the audit trail.
- Reservation TTL interacts with alerting: an expiry-driven release can push stock back across a threshold, so the alert engine needs crossing semantics, not level polling.
