# Task Planner - Common Pitfalls

## 1. Flat Task Models
- **Failure Signal**: Implementing all task types as a single `Task` class with a `type` string and self-referential `parentId` without clear behavior separation.
- **Root Cause**: Over-reliance on database-driven design rather than domain-driven object models.
- **Mitigation**: Use polymorphism or the Composite pattern. Have a distinct `Story` class that manages a list of `Subtask` objects.
- **Validation**: Adding a new task type requires no edits to existing classes, only a new subclass.

## 2. Hardcoded State Transitions
- **Failure Signal**: Giant switch statements or if-else blocks checking string states.
- **Root Cause**: Ignoring the State Pattern or finite state machine design.
- **Mitigation**: Use enums with transition rules or explicit state machine definitions.
- **Validation**: Adding a status is a data change to the transition table, not a hunt through call sites.

## 3. Mutable Completed Sprints
- **Failure Signal**: Tasks can still be added to or modified in a `COMPLETED` sprint.
- **Root Cause**: Missing immutability or finalization checks on sprint objects.
- **Mitigation**: Add validation hooks on all task modification methods that check if the task's parent sprint is active.
- **Validation**: After `completeSprint()`, every mutating call against that sprint is rejected.

## 4. Racing Sprint Starts
- **Failure Signal**: Two sprints end up ACTIVE at once under concurrent starts.
- **Root Cause**: The single-active check is a read followed by a set, and two threads pass the read together.
- **Mitigation:** One atomic check-and-set in `TaskPlannerService` (a lock or CAS around the active-sprint slot).
- **Validation**: Hammer `startSprint()` from many threads; exactly one succeeds.

## 5. Story DONE With Open Subtasks
- **Failure Signal**: A story shows DONE while its board still lists open subtasks.
- **Root Cause**: Status changes applied per task with no hierarchy consultation.
- **Mitigation**: The completion guard iterates the composite's children before accepting DONE, as `changeTaskStatus` does.
- **Validation**: Any open subtask blocks the story; the error names the blocker.

## 6. Stale Delayed-Task Flags
- **Failure Signal**: Tasks reported as delayed long after rolling into a new sprint and progressing.
- **Root Cause:** "Delayed" stored as a boolean on the task instead of derived from sprint completion plus status.
- **Mitigation**: Compute delayed status in the query; never store it.
- **Validation**: A rolled-over task that completes in the next sprint disappears from the delayed report without a cleanup pass.

## Pattern Across the Six
Every pitfall is a rule stored in the wrong place or checked non-atomically. The fixes share one shape: put each invariant behind exactly one guarded door.

## Rehearsal Traces
- Two concurrent `startSprint()` calls interleaved line by line.
- A story completion attempted one subtask too early, then retried after the last subtask closes.
Six pitfalls, one shape: one invariant, one guarded door.
Lead with pitfall 4; it is the gate most often missed.
Each validation line maps to a runnable test.
Point at where each fix lives in the v3 tree.
