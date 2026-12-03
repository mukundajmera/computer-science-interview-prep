# Online Auction - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies auction lifecycle, bid ordering, minimum increment, close behavior, and read views |
| Lifecycle modeling | 25% | Uses explicit auction states so bids cannot be accepted before start or after close |
| Bid correctness | 25% | Enforces monotonic bidding, validates bidder/auction input, and returns deterministic results |
| Contention boundaries | 20% | Separates bid validation, repository writes, snapshots, and idempotency concerns |
| Extensibility and communication | 15% | Explains v1 to v3 progression without coupling the design to one storage or locking strategy |

## Performance bands
- `1/5`: simple key/value store or append-only bid list with unclear lifecycle rules.
- `3/5`: working in-memory auction service with basic validation and query support.
- `5/5`: state-driven bid flow with repository/policy boundaries, deterministic mutation contracts, and replay-safe idempotency discussion.

### Criteria in detail
- **Requirements clarity (15%).** Weak: no question about close time or ties. Solid: asks about increment, reserve or start price and what happens at close. Strong: also asks what a retried bid returns and whether the first bid must meet the start price.
- **Lifecycle modeling (25%).** Weak: a boolean `isOpen`. Solid: named states with checks on each mutation. Strong: names who may move between states, and says settlement is a one-way step that can be replayed safely.
- **Bid correctness (25%).** Weak: stores the last bid. Solid: rejects low bids and the seller. Strong: ties down the boundary at the end time, the tie order, and the pricing rule of each policy, with a small worked number.
- **Contention boundaries (20%).** Weak: no lock. Solid: one lock around validate and write. Strong: says what the lock covers and why the idempotency lookup must be inside it.
- **Extensibility and communication (15%).** Weak: one class. Solid: a policy interface. Strong: explains what changes when storage becomes remote.

### Scoring example
The numbers are illustrative. Scores of 3, 4, 3, 4 and 3 out of 5 with the weights above give 0.15 x 3 + 0.25 x 4 + 0.25 x 3 + 0.20 x 4 + 0.15 x 3 = 0.45 + 1.0 + 0.75 + 0.8 + 0.45 = 3.45 out of 5.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
