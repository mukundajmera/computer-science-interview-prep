# Movie Ticket Booking - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Captures lock TTL, ownership, and cancellation boundaries |
| Domain model quality | 20% | Clean `Show`/`ShowSeat`/`Booking` boundaries |
| Concurrency correctness | 30% | Atomic seat locking and exactly-one-confirmed winner |
| Failure handling | 20% | Safe timeout, payment failure, and cancellation transitions |
| Extensibility and communication | 15% | Clear version roadmap and practical scaling discussion |

## Performance bands
- `1/5`: ignores contention; seat state can be corrupted.
- `3/5`: handles happy path and basic locking but misses edge-case transitions.
- `5/5`: demonstrates race-safe lifecycle design, compatibility awareness, and clear tradeoffs.

### Criteria in detail
Each row names what a weak, solid and strong answer shows. Weights are in the table above.

- **Requirements clarity (15%).** Weak: starts coding without asking about lock time or who may cancel. Solid: states a lock TTL (the code uses 10 minutes) and ownership. Strong: also asks what cancel means after confirm, since v1 would free sold seats.
- **Domain model quality (20%).** Weak: puts status on the physical `Seat`, so two shows share state. Solid: separates `Seat` from `ShowSeat`. Strong: also explains why `Booking` holds seat ids and a status, and keeps price on `ShowSeat`.
- **Concurrency correctness (30%).** Weak: check then lock with no lock. Solid: one lock over the whole multi-seat check and lock. Strong: names the lock boundary, says why locking seats in two passes is unsafe, and tests it with threads.
- **Failure handling (20%).** Weak: only the happy path. Solid: releases seats on timeout, payment failure and cancel. Strong: handles an expired lock at confirm time, and says what a failed refund or a late callback does.
- **Extensibility and communication (15%).** Weak: no roadmap. Solid: names pricing and payment as strategies. Strong: keeps older method signatures working when v3 adds methods, and says what scales first.

### Scoring example
The numbers are illustrative. A candidate scores concurrency 4 of 5, requirements 3, model 4, failure 3 and extensibility 4. The weighted sum is 0.30 x 4 + 0.15 x 3 + 0.20 x 4 + 0.20 x 3 + 0.15 x 4 = 1.2 + 0.45 + 0.8 + 0.6 + 0.6 = 3.65 out of 5.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Rate Limiter rubric](../rate-limiter/RUBRIC.md)
