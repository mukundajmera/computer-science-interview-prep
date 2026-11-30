# Amazon Locker — Common Interview Pitfalls

## 1) Treating token as plain string only
Token should own expiry semantics, not just act as an ID.
- **Signal in the room:** the candidate's `AccessToken` carries `expiresAt` and answers `isExpired(now)` itself, as the v3 class does.

## 2) Mixing physical state and relationship state casually
Keep compartment state transitions explicit and auditable.
- **Signal in the room:** RESERVED, OCCUPIED, OUT_OF_SERVICE are named states with guarded moves, not flags on a map entry.

## 3) Allocating out-of-service compartments
Maintenance status must be respected in all allocation paths.
- **Signal in the room:** the fallback policy re-checks status per candidate instead of assuming the first filter held.

## 4) Time-dependent tests using sleeps
Inject time source in advanced version.
- **Signal in the room:** the `Clock` interface appears in the design before the interviewer mentions flaky tests.

## 5) Generating token before confirming deposit in reserve-confirm flow
Reservation and confirmation should be distinct operations.
- **Signal in the room:** the candidate explains what breaks when the token exists before the package does (pickup of an empty compartment).

## 6) Token Replay After Pickup
- **Failure trace:** a customer photographs the token code, picks up the package, and the code is presented again for the same compartment.
- **Mitigation:** pickup consumes the token atomically: lookup, validate, release, and delete are one guarded step.
- **Validation:** the second presentation of a consumed code is rejected as missing, not expired.

## 7) Reservation Sweep Races Confirm
- **Failure trace:** the expiry sweep frees a RESERVED compartment at the same instant the carrier confirms; the token now points at a compartment the next reservation can claim.
- **Mitigation:** the sweep and confirm both validate the reservation state under the same guard; one of them wins outright.
- **Validation:** interleave sweep and confirm in a deterministic test; exactly one outcome is observable.

## Pattern Across the Seven
Each pitfall splits a moment that must be atomic: minting, consuming, expiring, or allocating. The reserve-confirm design exists to give each of those moments one guarded door.

## Rehearsal Traces
- Reserve, expire, confirm-late: the confirm is rejected and the compartment is already free.
- Deposit, pickup, replay: the second presentation fails as missing.
- Fallback with one broken LARGE: the policy skips it and lands on the healthy one.

## Rehearsal Notes
Each trace runs deterministically against the injected clock; no sleeps, no flakes.
Lead with pitfall 5; it justifies the entire v3 shape in one story.
Seven pitfalls, one theme: one atomic moment per lifecycle event.
Each mitigation names the class that owns the fix.
Point at the Clock interface whenever time enters the answer.
A pitfall volunteered unprompted outweighs one answered well.
Rehearse the sweep-confirm race; it is the subtlest bug here.
Keep every trace runnable against the demo entry point.
Hold the out-of-scope line when the interview drifts toward notifications.
