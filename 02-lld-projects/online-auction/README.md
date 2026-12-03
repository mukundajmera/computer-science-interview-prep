
# Online Auction LLD

Interview-focused LLD module with Java/Python parity and progressive versions.

## Files

- [PROBLEM](./PROBLEM.md)
- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md)

## Versions

- `java/v1-basic`, `java/v2-extended`, `java/v3-optimized`
- `python/v1-basic`, `python/v2-extended`, `python/v3-optimized`

## What This Module Covers

Monotonic bidding and the auction lifecycle with explicit contention boundaries: accepting bids that must each exceed the current highest by a minimum increment, enforcing the auction deadline, and settling a winner.

The core types you will meet in the code are `AuctionService`, `BidService`, `AuctionState`, `BidValidationPolicy`, and `AuctionRepository`.

## How to Study It

1. Read [PROBLEM](./PROBLEM.md) first: bidding rules, the auction lifecycle, and the version roadmap.
2. Read [APPROACH](./APPROACH.md) for the architectural stance: how the design enforces monotonic bids and where it draws contention boundaries.
3. Read [DESIGN](./DESIGN.md) for the class-level structure: AuctionService, BidService, and the validation policy between them.
4. Read [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) last, with the code open, tracing one bid from validation to settlement.
5. Compare that bid's path across v1, v2, and v3: the differences are the interview.

## Version Progression

- `v1-basic`: in-memory baseline with the core data structures and happy-path operations.
- `v2-extended`: abstraction boundaries, richer query flows, and safer state transitions.
- `v3-optimized`: distributed-friendly interfaces, thread-safe structures, and idempotency hooks.

## Interview Focus

Expect questions on serializing bids per auction (ReentrantLock / threading.Lock in the approach), end-of-auction sniping spikes, monotonic bid validation, injected deadline checks for deterministic tests, and idempotent bid retries in v3.

## Key Invariants

- Bids are strictly monotonic per auction: every accepted bid exceeds the current highest by at least the minimum increment.\n- Bid processing is serialized per auction (a lock in the standard library), so no two bids race for 'highest'.\n- The auction deadline is enforced via an injected clock, so expiry behavior is deterministically testable.\n- Auction state transitions are validated; settled auctions accept no further bids.

## Study Checklist

- [ ] Trace a bid from validation through the lock to the recorded highest bid.\n- [ ] Narrate the end-of-auction sniping spike and why per-auction serialization survives it.\n- [ ] Show how the injected deadline check makes expiry testable.\n- [ ] Explain what v3's idempotency hooks do for a retried bid.\n- [ ] Name what settles an auction and what happens to losing bids.

## What Interviewers Probe

- Two bids arrive simultaneously for the same auction: what happens, exactly?
- How do you handle the final-seconds sniping spike?
- How is the deadline check made deterministic in tests?
- What does a retried bid do in v3?

## Common Mistakes

- Accepting bids without per-auction serialization: two 'highest' bids under concurrency.
- Reading the wall clock directly, making expiry untestable.
- Allowing bids after the deadline or on a settled auction.
- Skipping minimum-increment validation on the fast path.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
