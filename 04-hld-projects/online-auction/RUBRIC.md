# Online Auction System - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong); weight, sum, and map to the bands. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements | 10% | Critical correctness and scope boundaries are explicit |
| Estimation | 10% | Numbers influence architecture choices |
| API Design | 15% | Contracts include pagination/idempotency/error semantics |
| Data Model | 15% | Entities and access patterns are coherent |
| Architecture | 20% | Read/write/async paths are clear |
| Deep Dives | 20% | Addresses bottlenecks and failure modes precisely |
| Trade-offs | 10% | Choices tied to measurable goals |

## What Weak vs Strong Looks Like

1. **Requirements (10%)**
   - Weak: "users bid, highest bid wins."
   - Strong: states the one invariant that matters - linearizable bids per auction, one winner, provably - plus fail-closed writes, no accepted-bid loss, and what is out of scope (payments, ads, back-office).

2. **Estimation (10%)**
   - Weak: no numbers, or one average with no peak.
   - Strong: reaches for the hot-auction number - 8K avg to 120K peak bid TPS with 20K TPS concentrated on ONE auction - and concludes per-auction serialization, not fleet-wide sharding, is the problem to solve.

3. **API Design (15%)**
   - Weak: `POST /bids` with an amount.
   - Strong: `Idempotency-Key` with payload-hash semantics, `client_seen_version`, and an error table (`bid_too_low` no-retry, `stale_client_version` retry, `write_quorum_unavailable` fail-closed retry) that shows the failure model was designed, not discovered.

4. **Data Model (15%)**
   - Weak: one `auctions` table with a `current_price` column.
   - Strong: `auction_head` (conditional version updates) separated from append-only `bid_event` keyed `(auction_id, bid_seq)`, idempotency table with TTL, and projections explicitly marked rebuildable - the candidate can say which store is the source of truth and why.

5. **Architecture (20%)**
   - Weak: boxes for web, DB, cache; arrows; done.
   - Strong: bid write path (validate, idempotency check, single conditional transaction, outbox publish) drawn separately from the read path (cache/projection with read-through on stale version) and the close path (scanner by `(status, close_at)`, version-checked finalizer, anti-sniping extension).

6. **Deep Dives (20%)**
   - Weak: "add more servers" under load.
   - Strong: hot-auction serialized lane via consistent hashing (with in-memory sequencer + sync flush for 20K TPS extremes), bid-vs-close race resolved by version, projection rebuild from `bid_event` with DLQ for poison events, and primary failover that first recovers the last committed sequence.

7. **Trade-offs (10%)**
   - Weak: "SQL vs NoSQL" with no criteria.
   - Strong: argues per-auction linearizability vs global ordering, head+events vs cache-first, single primary vs active-active - each tied to a measurable goal (p99 < 200ms bids, no bid loss, no split-brain winners).

## Common Red Flags

- Accepting bids while the write quorum is unavailable ("stay available, reconcile later").
- Synchronous notification fanout inside the bid request.
- Editing or deleting bid history during a dispute.
- Two regions accepting bids for the same auction.
- Cache treated as the winner's source of truth.

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [System Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on API and data model, loses the close race and hot-auction handling.
### Staff
- Scores throughout and volunteers the fail-closed rule, the extension-in-transaction trick, and the failover sequence-recovery step unprompted.
