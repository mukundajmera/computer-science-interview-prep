# Rideshare Matching Engine - Interview Scoring Rubric

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Design Document](DESIGN.md)

## Scoring rubric

| Dimension | Weight | Strong signal |
| :--- | :---: | :--- |
| **State Machine FSM** | 25% | Encapsulates state transitions cleanly inside the Driver/Trip model. Ensures invalid transitions (e.g., IDLE -> COMPLETED) are safely rejected without exception bloat. |
| **Concurrency & Safety** | 35% | Protects driver allocation with a fine-grained locking mechanism (RLock/ReentrantLock). Prevents double assignment without unnecessarily blocking the entire MatchingEngine globally. |
| **Spatial Calculation** | 20% | Correctly identifies and sorts idle drivers via Euclidean or Haversine distances. Understands the difference between naive iteration and spatial indices (e.g., quad trees). |
| **Pricing Engine Strategy** | 20% | Threads safe supply/demand updates properly. Keeps logic separated from the matching orchestration. Evaluates edge cases (division by zero, negative capacity). |

## Performance bands

- **Strong Hire**: Implements all features fully thread-safe. Avoids deadlocks by not locking the global `MatchingEngine` while locking a driver or trip. Code is clean and modular. Tests cover concurrent thread race conditions perfectly.
- **Hire**: Completes most functionality. Might use slightly less optimal locking (e.g., locking the entire engine to assign a trip instead of individual driver locks). Understands state machine patterns.
- **No Hire**: Fails to understand or handle concurrent requests (resulting in duplicate trip assignments to a single driver). Does not accurately implement FSM logic or the spatial sorting algorithm.

## Weak vs Strong per Dimension
- **FSM:** weak answers set state fields directly; strong answers route every change through a guarded transition with expected-current validation.
- **Concurrency:** weak answers lock the engine for the whole request; strong answers snapshot candidates globally and lock per driver only for the transition.
- **Spatial:** weak answers stop at the O(N) scan; strong answers name the geohash/quad-tree upgrade and what it changes asymptotically.
- **Pricing:** weak answers divide by supply without the zero case; strong answers keep counters thread-safe and the multiplier a pure step function.

## Red Flags
- Find-and-assign as two unlocked steps.
- A surge formula with no `availableDrivers == 0` branch.
- Nested driver and trip locks taken in inconsistent order.
- A driver left in ACCEPTED when trip creation fails.

## Mid-Interview Probes
- Two riders, one driver, same millisecond: which line of code decides the winner, and what does the loser do?
- Demand spikes while supply is zero: what multiplier, and where is that branch?
- A driver flips to ACCEPTED, then trip creation throws: what is the driver's state one second later?

## Anchoring a Score
Score concurrency on the allocation moment alone; a candidate can survive weak spatial code but not a double-assignment.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner makes matching work once. A Staff candidate makes the allocation invariant hold under every interleaving, keeps pricing honest at the edges, and can carry the same invariant into a distributed store with a conditional write.

## What Separates Levels in Practice
The Hire line is the double-assignment test; candidates who cannot point at the guarding line rarely recover.

Strong Hire adds the rollback and the zero-supply branch: the two edges that only show up in production-shaped tests.
Use the same-millisecond probe to separate rehearsal from understanding.
Score what the transition guard does on an illegal edge, not the FSM diagram.
Keep band language behavioral; thresholds steer the conversation, not the verdict.
