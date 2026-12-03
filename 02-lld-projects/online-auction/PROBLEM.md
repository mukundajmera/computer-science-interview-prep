
# Online Auction LLD

## Problem Statement

Monotonic bidding and auction lifecycle with explicit contention boundaries.

---

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

### Scope and users
Three kinds of caller use the service: a seller who creates and opens an auction, a bidder who places bids, and a clock or operator that settles the auction after its end time. The service holds everything in memory. Persistence is behind a repository interface and is not exercised by bidding in the v2 and v3 code.

### Numbered requirements
1. An auction has a seller, a start price, a minimum increment, an end time and a bid policy (`ENGLISH_PROXY` or `VICKREY`).
2. Bids are accepted only while the auction is `OPEN` and the bid time is not after the end time.
3. The seller cannot bid on their own auction.
4. Amounts are whole money units. Zero, negative and non-integer amounts are rejected.
5. A retry with the same non-empty idempotency key returns success and does not add a second bid.
6. A bid in the last window before the end extends the deadline, up to a fixed number of times (5 extensions of 300 seconds in the v2 and v3 defaults).
7. Settlement picks the winner and the price by policy, and running it twice has no further effect.

### Worked examples
The numbers are illustrative. Start price 100, increment 10, policy `ENGLISH_PROXY`.
- A bids 150 at t = 1 and B bids 120 at t = 2. A wins, and pays the smaller of A's bid and B's bid plus the increment: min(150, 120 + 10) = 130.
- With policy `VICKREY` and the same bids, A wins and pays B's bid, 120.
- If A and B both bid 150, the earlier bid wins the tie, and A pays min(150, 150 + 10) = 150.

### Out of scope
- Real payment, notifications and bidder authentication.
- Proxy bidding that raises a bid automatically.
- Distributed storage and cross-process locking.

### Where the code differs from this text
- Lifecycle names differ by version. Python v1 uses `PENDING`, `ACTIVE`, `COMPLETED`, `CANCELLED`. Java v1 uses `ACTIVE`, `WON`, `UNSOLD`. The v2 and v3 code in both languages uses `DRAFT`, `OPEN`, `CLOSED`, `SETTLED`.
- Money is a float in Python v1 and a double in Java v1, and an integer in v2 and v3.
- The v2 and v3 bid policies in both languages accept any amount at or above the start price. They do not compare it with the highest bid and do not use the increment, so a lower bid after a higher one is accepted. Python v1 requires the highest bid plus the increment. Java v1 requires a strictly higher amount and has no increment.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

## Core Types

- `AuctionService`
- `BidService`
- `AuctionState`
- `BidValidationPolicy`
- `AuctionRepository`

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
