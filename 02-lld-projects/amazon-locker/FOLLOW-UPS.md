# Amazon Locker — Follow-Up Questions

## 1. How to allow size fallback?
Use policy-based selection with ordered size escalation.
- *Expected direction:* the `AllocationPolicy` interface absorbs this: an ordered policy tries exact size, then the next size up, without touching the locker orchestration.

## 2. How to handle broken compartments?
Introduce explicit compartment status and skip non-serviceable states.
- *Expected direction:* OUT_OF_SERVICE is a first-class `CompartmentStatus` checked in every allocation path, including fallback, not a boolean bolted on later.

## 3. How to guarantee physical deposit happened?
Split reserve and confirm operations; issue token only on confirm.
- *Expected direction:* this is the v3 design: reserve marks intent, confirm (triggered by a door-closure or carrier event) mints the token; reservations that never confirm expire via sweep.

## 4. How to support many locker stations?
Introduce station-level routing and station-local allocation policy.
- *Expected direction:* a station registry routes by location; each station keeps its own compartments and policy, so the per-station invariants stay local and simple.

## 5. How to add failed-attempt lockout?
Track token attempt counts with bounded retry policy.
- *Expected direction:* attempts keyed by token code; after the bound, the token is locked (distinct from expired) and pickup requires staff intervention.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: fallback order, maintenance states, lockout counters.
- **Senior** probes state: the reserve/confirm split, sweep correctness, and which clock reads gate expiry.
- **Staff** probes scale and security: station routing, token entropy and theft resistance, and audit trails for staff cleanup.

## Probes Worth Volunteering
- Token reuse after pickup: the consume-on-pickup rule closes it; say so before being asked.
- Clock skew between the token's `expiresAt` and validation: one injected `Clock` for all time reads keeps the comparison honest.
- A reservation sweep racing a confirm: the confirm must win or fail cleanly, never both apply.

## Beginner vs Staff
A beginner maps sizes to compartments and hands out strings. A Staff candidate separates the three lifecycles (compartment, reservation, token), gives time a single source, and keeps every extension behind the policy interface.

## Signals Interviewers Listen For
- Token minted at confirm, not reserve.
- Maintenance respected in every allocation path.
- Deterministic time via injection, not sleeps.
- Pickup consuming the token atomically.

## How to Run the Discussion
- Answer fallback and broken compartments with the same seam: the allocation policy sees every candidate and every status.
- Treat station routing as composition, not distribution: many independent lockers, each keeping its own invariants.

## Variant Questions
- How would a courier with 50 packages batch deposits without holding 50 reservations forever?
- What changes if customers can forward tokens to a friend?
- Where does staff cleanup fit when a compartment reports a door fault mid-pickup?
Depth on one follow-up beats a tour of all five.
The token-forwarding variant exposes the identity assumption; explore it.
