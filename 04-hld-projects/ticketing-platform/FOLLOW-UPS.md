# Ticketing Platform — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: extreme onsale bursts, <500ms search, <250ms seat holds, strong consistency on seat state.)

## Mid level

1. **Why is a seat hold a temporary, expiring state instead of an immediate booking?**
   - **Expected direction:** Payment takes minutes; seats are scarce and contested. A hold locks the seat against other buyers while payment runs, and its expiry returns the seat to inventory automatically if the buyer abandons. Without expiry, abandoned checkouts permanently strand inventory during the exact burst when every seat matters.
   - **Probe:** "What consistency does the hold need?" (Strong: the seat-state transition is the one place this system can never tolerate a race - a double-booked seat is a physical-world conflict.)

2. **What if one user opens multiple sessions and hoards seats?**
   - **Expected direction:** Add per-user active-hold limits and anti-hoarding heuristics; release oldest holds when thresholds are exceeded. The hold mechanism assumes good faith; hoarding is the adversarial case, and the counter is account-level quotas enforced at hold creation.

3. **How do you improve seat-map freshness without overloading storage?**
   - **Expected direction:** Publish seat-state deltas over lightweight channels and blend client-side map state with periodic server snapshots. Full-map polling at onsale scale would hammer storage; deltas + snapshots give near-real-time maps at a fraction of the read cost. The map is advisory anyway - the hold transaction is the authority.

## Senior level

1. **How do you handle bot traffic at onsale time?**
   - **Expected direction:** Add layered bot mitigation: queue token issuance, device fingerprint checks, per-account quotas, and risk scoring before hold creation. The order matters - bots must be filtered BEFORE the hold path, because every bot hold starves a real fan and burns the <250ms hold budget.

2. **How would resale marketplace support change design?**
   - **Expected direction:** Introduce `TicketOwnership` ledger and transfer workflow with anti-duplication checks, transfer windows, and fraud policies. Resale converts a seat from inventory into an owned ASSET with provenance; the barcode/entry credential must be re-issued on transfer so a sold ticket cannot be used twice.

3. **How do you support group checkout for adjacent seats?**
   - **Expected direction:** Add seat-group search service and atomic multi-seat hold semantics with rollback if adjacency constraints fail. Adjacency turns one conditional write into a multi-seat transaction: all seats hold or none do - a half-held row of four is worse than a clean failure.

4. **The payment provider times out during an onsale. What happens to the holds?**
   - **Expected direction:** Timeout means unknown, not failure: holds stay live until their natural expiry, the payment outcome resolves via provider status/reconciliation, and the booking confirms or the hold releases. The hold TTL is the recovery window - size it longer than the payment provider's worst-case resolution.

## Staff level

1. **What changes for multi-region?**
   - **Expected direction:** Partition events by primary region, replicate read models globally, and keep booking authority region-local per event. An event's seats have exactly one writer; global reads (browsing, discovery) are served from replicated projections. Cross-region active-active on seat state would reintroduce the double-booking race across a WAN - the one thing the design exists to prevent.

2. **Walk the onsale minute, component by component.**
   - **Expected direction:** Queue/token tier absorbs the connection burst and rations admission; bot layers filter before hold creation; the hold service executes short, strong-consistency transactions on per-event seat partitions; payment runs async against the hold TTL; deltas feed seat maps. Every component is sized for the burst, and every component except the seat-state store is allowed to degrade (queue longer, maps staler) without breaking correctness.

3. **Where can this system relax consistency, and where can it never?**
   - **Expected direction:** Never: seat-state transitions (hold/book/release). Fine to relax: search indexes, seat-map views, analytics, recommendation surfaces. Saying "strong consistency for the whole platform" reveals a design that will collapse at onsale; saying "eventual everywhere" double-books seats. The split IS the answer.

4. **A venue releases 500 more seats 2 minutes after sellout. What changes?**
   - **Expected direction:** Late inventory is a normal operation, not a special case: the seats enter the same partitioned inventory, the queue/waitlist tier gets first access (fairness policy decision), and seat maps converge via deltas. The design requirement is that inventory size is never baked into the seat-state schema.

## Variants and extensions

- **General admission (no seats):** holds become capacity counters per section - simpler state, but counter contention replaces seat-map complexity.
- **Season passes / subscriptions:** one purchase, many events - inventory logic moves from per-event seats to entitlement validation at entry.
- **Dynamic pricing:** seat prices become time- and demand-dependent; the hold must also freeze a price quote, adding a pricing-version dimension to the hold record.

## Interviewer probes to prepare

- "Two users click the same seat in the same millisecond. Walk both." (One conditional transition wins; the loser gets 'seat unavailable' immediately - and the winner's hold is durable before either response returns.)
- "Your queue says a user is 40,000th in line. Is that number real?" (It is a fairness and UX mechanism, not a capacity reservation - admission rate is tuned to what the hold path can serve, and the number is an estimate that must never undersell.)
- "Why not just oversell slightly, like airlines?" (Seats are physical and non-fungible per person - a double-booked seat cannot be 'bumped' politely at the door; the domain forbids it.)

## Beginner vs Staff

### Beginner
- Designs for the average day and discovers the onsale.
### Staff
- Designs for the onsale minute and lets the average day be free - queue admission, bot layers, strong holds, advisory maps, each in its place.
