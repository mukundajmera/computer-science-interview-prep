# Quick Commerce Delivery — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: hyperlocal dark stores, <100ms availability reads, <800ms order placement, minutes-level delivery SLA.)

## Mid level

1. **Why must inventory locking be atomic at order placement?**
   - **Expected direction:** The product promise is "in stock, delivered in minutes" - a double-sold item cannot be recovered by shipping from elsewhere because the whole model is hyperlocal. The reservation transaction (check stock, decrement, create order) must be one atomic unit per dark store, or stock-outs surface after payment, which is the worst user-visible failure this domain has.
   - **Probe:** "Where does that transaction live?" (With the dark store's inventory writer - which is why inventory ownership is partitioned by center.)

2. **How do you handle inventory update lag from warehouse systems?**
   - **Expected direction:** Use event streams for frequent deltas plus periodic reconciliation jobs; surface confidence score in availability API. The availability read path (<100ms P99) serves a cached/confidence-scored view; the reservation path is the only place exact stock is enforced.

3. **What happens on stock-out after an order is placed?**
   - **Expected direction:** The state machine compensates: the affected line moves to a substitution/refund flow, the reservation releases, and the customer is notified with choices. FR6 makes compensation a first-class transition, not an exception handler bolted on later.

## Senior level

1. **How do you include traffic and weather in delivery guarantees?**
   - **Expected direction:** Introduce ETA service inputs into center eligibility and dynamically reduce eligible radius when conditions worsen. If the ETA breaches the threshold, the order is throttled BEFORE placement (FR5) - an honest "not deliverable right now" beats a late delivery against a minutes-level promise.

2. **How do you support substitutions automatically?**
   - **Expected direction:** Add substitution preferences to order lines and resolve alternatives within the same transactional reservation boundary. Substituting AFTER reservation re-opens the race the atomic lock closed; the substitute must be reserved in the same transaction or not at all.

3. **What if one center fails mid-order?**
   - **Expected direction:** Add orchestration fallback to alternate center with partial fulfillment rules and explicit user confirmation flow. The boundary: automatic failover is fine for availability READS; switching fulfillment mid-order changes the promise (ETA, items, price), so the user confirms.

4. **How do you support scheduled deliveries?**
   - **Expected direction:** Add reservation windows and hold buckets by time slot instead of immediate decrement only. A scheduled order reserves against a future slot's capacity, and the slot capacity itself becomes inventory - oversold time slots are the scheduled-delivery equivalent of oversold stock.

## Staff level

1. **How does design change for multi-city expansion?**
   - **Expected direction:** Partition by region/city, keep inventory writers local, and replicate read summaries for nearby cross-border zones. Dark-store inventory is authoritative locally; global replication exists to answer "should this user see this center at all," not to make reservation decisions.

2. **Flash demand: a rainstorm doubles orders in one zone in 10 minutes. Walk the system.**
   - **Expected direction:** The ETA loop IS the load-shedding mechanism: rider capacity saturates, dynamic ETAs climb, the threshold trips, and the eligible radius shrinks or new orders throttle - degrading demand to match supply instead of queueing promises the fleet cannot keep. Surge-style rider incentives pull supply in parallel.
   - **Probe:** "Why not just queue orders with longer ETAs?" (The brand promise is minutes; a 90-minute queue is a different product. Throttling early with an honest message preserves trust and keeps the fleet's plan feasible.)

3. **Where does eventual consistency hurt most here, and what is the mitigation?**
   - **Expected direction:** The availability read: cached stock says "available," reservation says "no." Mitigations are ordering (reservation is the only authority), confidence scores on the read path, and shrinking the staleness window with event-driven deltas - but the candidate should name the mismatch as inherent, not fixable.

4. **Why ~3 average QPS still needs this architecture?**
   - **Expected direction:** Average attempt QPS (~2.89 from 250K attempts/day) is the wrong number to design to: demand is hyperlocal and bursty (lunch, rain, events), so a single zone's peak can be orders of magnitude above the global average. The architecture exists for the zone-level peak and the SLA, not the global mean.

## Variants and extensions

- **Restaurant delivery:** prep time joins the ETA model and inventory becomes perishable capacity rather than countable stock.
- **Pharmacy delivery:** adds substitution rules that are regulatory, not preference-based, and audit requirements on who approved what.
- **Returns/pickups:** reverse logistics reuses the same rider pool and ETA machinery, but inventory must handle re-stocking quarantine states.

## Interviewer probes to prepare

- "Two users order the last unit of milk at the same dark store simultaneously. Walk both requests." (One wins the atomic reservation; the other gets a stock-out response or a substitution offer - never two confirmations.)
- "Your ETA service is down. Can users still order?" (Fail the eligibility check conservatively or fall back to static zone tables with a wider buffer - but say which, and why; silent fallback to "always deliverable" breaks the SLA promise.)
- "What is the availability cache allowed to be wrong about?" (Counts, temporarily - never center eligibility; being wrong about stock costs a substitution, being wrong about zones costs a missed SLA.)

## Beginner vs Staff

### Beginner
- Designs a shopping cart with a map.
### Staff
- Designs around the atomic reservation boundary and the ETA-as-load-shedding loop, and knows the availability read is allowed to lie a little because the reservation never does.
