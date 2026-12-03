# Online Auction - Follow-Up Questions

## Follow-up questions
1. How would you prevent two concurrent bids from both appearing to win?
2. What should an idempotent retry return if the original bid was already accepted?
3. How would you model reserve price, bid increment, and auction close time?
4. How would read snapshots stay consistent with the canonical mutable auction record?
5. What changes if storage moves from one in-memory repository to a distributed backing store?

### Answer outlines
1. **Concurrent bids.** Validate and append inside one lock (a service lock in v2 and v3, a per-auction lock in Java v1). Say the winner is the first to take the lock. Trade-off: one lock is simple, per-auction locks scale better.
2. **Idempotent retry.** Return the stored result for that key. In the code a replay returns true without comparing the amount, which is a gap to name. Trade-off: storing results costs memory and needs expiry.
3. **Reserve, increment, close time.** Python v1 and Java v1 carry a reserve price and decide the winner at close. v2 and v3 use a start price and no reserve. Outline a reserve check at settlement. Trade-off: a hidden reserve against bidder trust.
4. **Consistent read snapshots.** Read under the same lock, or copy the bid list. Trade-off: copying cost against stale reads.
5. **Distributed store.** Keep the idempotency key and the bid in one atomic write, for example a conditional insert. The v2 and v3 services have a repository `save` and `find` but bidding does not call them. Trade-off: latency against a single point of contention.

### Short probes
- **Which transition rejects a bid:** any state other than `OPEN` in v2 and v3, and also any bid time after the end time, even while the state is still `OPEN`.
- **Where is monotonic bidding enforced:** Python v1 and Java v1 enforce it. v2 and v3 do not.
- **What makes v3 replay-safe:** the key lookup, and a settlement that returns early once the state is `SETTLED`.

## Variants and extensions
1. Auto-bidding with maximum bidder limits.
2. Anti-sniping extension windows near auction close.
3. Seller cancellation and buyer withdrawal rules.
4. Audit log of bid mutation intents and final snapshots.

## Interviewer probes to prepare
- "Which state transitions reject a bid?"
- "Where is monotonic bidding enforced?"
- "What makes the mutation replay-safe in v3?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
