# Amazon Locker

## Problem Statement
Design a locker system where carriers deposit packages into compartments and customers retrieve them using access tokens.

### Scope and users
Three kinds of people touch the locker. A **carrier** deposits a package of a given size. A **customer** later picks it up with the access token for that deposit. **Staff**, named in functional requirement 5, clean up deposits whose tokens have expired so the compartments can be reused. The design question is how the `Locker` orchestrator, the token lifecycle and the compartment state stay separate while still giving one consistent answer for each deposit and pickup.

### Example scenarios
- **Normal deposit and pickup:** a carrier deposits a `MEDIUM` package and gets token `T-1`. The customer presents `T-1`, the mapped compartment opens, and the token stops working.
- **Capacity boundary:** every `SMALL` compartment is occupied. In `v1-basic` the deposit returns no token (`null` in Java, `None` in Python). In `v2-extended` with the fallback policy the package can go into a `MEDIUM` or `LARGE` compartment, tried in that size order. The locker fails fast and does not queue.
- **Abandoned reservation (v3):** a courier reserves a compartment but never arrives. The reservation expires after its time limit (3 minutes in the `v3-optimized` code) and the compartment becomes available again.

## Requirements and constraints

### Functional requirements
1. Accept package deposits by size (`SMALL`, `MEDIUM`, `LARGE`).
2. Allocate a compatible compartment and generate one access token per successful deposit.
3. Validate token at pickup and open the mapped compartment.
4. Reject invalid/expired tokens.
5. Support staff cleanup of expired deposits.

### Non-functional requirements
- Deterministic IDs and time behavior in tests.
- Clear ownership boundaries between locker orchestration, token lifecycle, and compartment state.
- Java/Python parity for all versions.
- Standard-library-only implementation.

### Constraints
- A duplicate pickup with the same token must return `False`, because the first successful pickup invalidates the token.
- An empty or unknown token returns `False` and changes nothing.
- Expired tokens and reservations are released only by the sweep calls (`clearExpiredDeposits`, `expireReservations`), so a forgotten deposit never leaks a compartment for good.
- Allocation scans the compartments, so it is linear in their number. Pickup finds the token with a map lookup and then finds that token's compartment by scanning the compartment list in the `v3-optimized` Python (`_find_compartment` in `locker.py`) and Java (`findById`) code, so pickup is also linear in the number of compartments.

## Out of scope
- delivery routing
- customer notifications (SMS/email)
- payment processing

## Version roadmap
- **v1-basic:** exact-size allocation + token expiry handling.
- **v2-extended:** fallback allocation and compartment maintenance states.
- **v3-optimized:** reservation-confirm workflow with injectable clock.

## Related content
- [Parking Lot](../parking-lot/)
- [State Pattern](../../01-design-patterns/behavioral/state/)
- [Strategy Pattern](../../01-design-patterns/behavioral/strategy/)
