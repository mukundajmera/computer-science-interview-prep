# Amazon Locker Code Walkthrough

## Class Map (v3-optimized, Java)
- `AccessToken(String code, String compartmentId, Instant expiresAt)`: owns expiry semantics; `isExpired(Instant now)` takes the current time explicitly.
- `Compartment(String id, PackageSize size)`: carries a `CompartmentStatus` (available, occupied, reserved, out of service).
- `AllocationPolicy`: the interface behind size matching and fallback selection.
- `Clock`: the injectable time source that makes expiry tests deterministic.
- `AmazonLockerDemo`: the `main` entry wiring the flows together.

## Deposit flow (v1)
1. Validate requested package size.
2. Find an available matching compartment.
3. Mark compartment occupied.
4. Generate token with expiry.
5. Persist token in in-memory mapping.

## Pickup flow
1. Lookup token.
2. Reject if missing or expired.
3. Open/release mapped compartment.
4. Remove token from mapping.

## v2 extension flow
- Allocation now delegates to `AllocationPolicy`.
- `OUT_OF_SERVICE` compartments are skipped automatically.

## v3 reservation flow
1. `reserveCompartment(size)` marks selected compartment as `RESERVED`.
2. `confirmDeposit(reservationId)` transitions to `OCCUPIED` and emits token.
3. timed-out reservations are auto-expired via sweep.

## One Deposit, End to End
1. The carrier calls `reserveCompartment(MEDIUM)`; the policy picks a compatible free compartment and marks it RESERVED.
2. The carrier physically loads the package and calls `confirmDeposit(reservationId)`.
3. The compartment moves to OCCUPIED and an `AccessToken` is minted against the injected `Clock`.
4. The customer presents the token code; `isExpired(clock.now())` gates the open.
5. On success, the compartment frees and the token leaves the mapping, so replay of the same code fails.

## Correctness Invariants
- A token is minted only at confirm time, never at reserve time; reservation proves intent, not deposit.
- Every allocation path, including fallback, skips OUT_OF_SERVICE compartments.
- A used or expired token can never reopen a compartment; pickup consumes the token.
- All time reads flow through the injected `Clock`, so tests never sleep.

## Version Progression
- **v1-basic:** exact-size allocation and token expiry, synchronous deposit-then-token.
- **v2-extended:** policy-based allocation with fallback sizes plus maintenance states.
- **v3-optimized:** the reserve-confirm split with reservation expiry sweeps and the injectable clock.

## Reading Order for the Code
1. `Compartment` and `CompartmentStatus` for the state vocabulary.
2. `AccessToken` for the expiry contract.
3. `AllocationPolicy` for the extension seam.
4. The service's reserve/confirm methods, where the invariant actually lives.
