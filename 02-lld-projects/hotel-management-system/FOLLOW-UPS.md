# Follow-Ups

*Note: The following are optional, unimplemented extensions.*

1. **How would you handle a distributed hotel management system across multiple properties?**
   - *Answer*: Introduce a `PropertyID` or `HotelID` to all entities. Use a partitioned database where data is sharded by `HotelID` since operations rarely cross properties.
   - *Expected direction:* sharding follows the workflow's natural boundary; a guest's stay, folio, and room all live in one property, so cross-shard transactions almost never happen.

2. **How would you implement late checkout fees automatically?**
   - *Answer*: Introduce a scheduled job (e.g., cron or an external scheduler) that scans active `Stay` records past the checkout time and automatically posts a `Charge` to their `Folio`.
   - *Expected direction:* the fee posts through the same folio path as any charge, so the balance invariant and the check-out settlement rule keep holding without special cases.

3. **What happens if the power goes out or the system crashes during a check-in?**
   - *Answer*: Ensure database transactions are ACID compliant. The room assignment, stay creation, and key generation should be wrapped in a single database transaction. For physical keys, the key encoder must acknowledge success before committing the transaction.
   - *Expected direction:* the physical world (the encoder) is the commit boundary's edge case; order the operations so a crash leaves either nothing or everything, never a key to a room the system thinks is free.

4. **How would you handle group billing (e.g., a wedding party where one master folio pays for all rooms)?**
   - *Answer*: Introduce a `MasterFolio` or `GroupFolio` entity. Individual `Stay` records can have a pointer to the `MasterFolio` where all (or specific) charges are routed instead of their individual folios.
   - *Expected direction:* routing is per-charge, not per-stay: the room service goes to the master folio, the minibar to the guest's own. Settlement then checks every folio the stay touched.

5. **How do you handle early check-in when no `INSPECTED` room is available?**
   - *Answer*: Offer the guest a wait with priority on the housekeeping queue, or expedite cleaning of a `DIRTY` room of the requested type. The system models this as a housekeeping priority flag, not as bypassing the `INSPECTED` requirement.
   - *Expected direction:* the invariant (`INSPECTED` before check-in) is never relaxed; operational pressure is absorbed by the queue, not by the rule.

6. **How would you support room moves mid-stay?**
   - *Answer*: End the old room's association, reassign the same `Stay` and `Folio` to the new room, deactivate old keys, and issue new ones. The folio travels with the stay so billing continuity is automatic.
   - *Expected direction:* because the `Folio` hangs off the `Stay` rather than the `Room`, the move is a reassignment, not a close-and-reopen.

7. **How do you handle a guest disputing a charge after check-out?**
   - *Answer*: The folio is an append-only ledger of `Charge` items; a dispute adds a corrective charge (a credit) rather than editing history. The stay can be reopened financially without touching the room's state.
   - *Expected direction:* ledger immutability is the answer: you never rewrite a charge, you append the correction, so the audit trail survives the dispute.

## Mid vs Senior vs Staff
- **Mid** probes features: late fees, group billing, room moves.
- **Senior** probes failure boundaries: crash mid-check-in, key encoder ordering, ACID scope.
- **Staff** probes the model's reach: sharding by property, housekeeping as a prioritization problem, and which invariants survive distribution.

## Probes Worth Volunteering
- Settlement across routed charges: group billing means check-out must validate every folio the stay touched, not just its own.
- Housekeeping priority as the safety valve: operational pressure belongs in the queue, never in the invariants.
- Ledger append-only discipline: post-checkout disputes append credits; nothing edits history.

## Questions to Ask Back
- "Do charges ever cross properties?" If yes, sharding by `HotelID` needs an escape hatch; if no, the design stays simple.
- "Is the key encoder online or batch?" The crash-recovery story depends on whether the encoder can acknowledge synchronously.

## Extension Interactions Worth Naming
- Group billing plus late fees: the late-fee scheduler must post to the *routed* folio, not the default one, or the wedding party's master bill misses the fee.
- Room move plus crash recovery: a move is two room associations and a key swap; the transaction boundary from question 3 must cover the whole move or a crash strands the guest between rooms.
- Sharding plus the scheduler: with per-property shards, the late-fee job runs per shard; a global scan would defeat the partition.

## Beginner vs Staff
A beginner answers each extension with a new entity. A Staff candidate first asks which existing invariant the extension stresses, and shows the extension landing without breaking it.
