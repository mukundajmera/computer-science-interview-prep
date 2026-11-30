# Rideshare Matching Engine - Common Pitfalls

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Design Document](DESIGN.md)

### Global Lock Contention
- **Signal**: Performance degrades significantly as concurrent ride requests increase. The entire matching engine is locked during driver search.
- **Root Cause**: Over-using `synchronized` on global methods or locking the parent `MatchingEngine` class while searching and assigning.
- **Mitigation**: Use fine-grained locking. Lock the global collection only to snapshot available drivers, then lock individual `Driver` objects during assignment evaluation.
- **Validation**: Load tests using multithreading will show high wait times vs quick rejections/matches under fine-grained locking.

### Division by Zero in Surge Pricing
- **Signal**: Application crashes or returns `NaN`/Infinity when calculating price with 0 available drivers.
- **Root Cause**: Failing to account for `availableDrivers == 0` when generating a ratio (`activeRequests / availableDrivers`).
- **Mitigation**: Add an explicit check and hardcoded return (e.g., multiplier of `2.0` if requests > 0, else `1.0`) when drivers = 0.
- **Validation**: Ensure unit tests cover cases where demand spikes while supply is completely zeroed out.

### Deadlocks During State Update
- **Signal**: Threads hang indefinitely during driver allocation.
- **Root Cause**: Two threads attempt to update a Trip and a Driver object simultaneously but acquire their locks in opposite orders.
- **Mitigation**: Maintain strict lock ordering, or decouple state updates so they never hold multiple nested locks across distinct resources.
- **Validation**: Use `RLock` in Python or `ReentrantLock` in Java, and strictly test concurrent assignments to flush out circular wait conditions.

### Invalid FSM Transitions
- **Signal**: A driver jumps from IDLE to COMPLETED, or a completed trip reopens; billing and dispatch disagree about reality.
- **Root Cause**: State setters that assign directly without checking the current state.
- **Mitigation:** Route every change through a guarded transition that names the expected current state and rejects anything else.
- **Validation**: Attempt every illegal edge in the FSM and confirm rejection with the state untouched.

### Ghost Drivers After Partial Failure
- **Signal**: Idle-seeming drivers never receive offers; their state says ACCEPTED but no trip references them.
- **Root Cause**: The driver state flips before the trip is linked, and a failure in between never rolls back.
- **Mitigation**: The design's failure-rollback contract: an assignment failure returns the driver to IDLE in the same guarded step.
- **Validation**: Inject a trip-creation failure after the state flip and confirm the driver is bookable again.

### Stale Candidate Snapshots
- **Signal**: Assignment attempts repeatedly fail on drivers who went IDLE-to-ACCEPTED between the snapshot and the attempt.
- **Root Cause**: Treating the snapshot as truth instead of as a hint.
- **Mitigation**: Expect staleness; the per-driver atomic transition is the real gate, and a failed attempt just moves to the next candidate.
- **Validation**: Under concurrent load, failed-first-attempts are common and harmless, and every trip still gets exactly one driver.

### Pattern Across the Seven
Each pitfall is the allocation invariant breaking at a different seam: before the atomic step (staleness), during it (lock order), or after it (rollback). The invariant is one sentence; holding it is the whole engine.
Seven pitfalls, one sentence: one driver, one trip, atomically.
Lead with the deadlock trace; lock ordering is the classic failure.
Each validation line maps to a deterministic fixture.
Point at the rollback branch in the v3 contract when asked about ghosts.
