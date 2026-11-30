# Task Planner - Code Walkthrough

## Class Map (v3-optimized, Java)
- `Task`: the abstract base every task type extends.
- `Epic extends Task`: adds `storyPoints` and `addChild(Task)` / `getChildren()`, showing the composite shape concretely.
- `Sprint`: holds tasks and a `SprintStatus`; `addTask` and `removeTask` keep membership explicit.
- `TaskPlannerService`: the orchestrator for creation, transitions, and sprint lifecycle.

## 1. Task Creation and Subtask Composition
The creation flow begins in `TaskPlannerService` which instantiates subclasses of `Task` (e.g. `Story`). When a user adds a `Subtask` to a `Story`, the `Story` uses the composite pattern to maintain a reference to the `Subtask`.

## 2. Sprint Lifecycle and Validation
When creating a sprint, its status is `CREATED`.
Calling `startSprint()` validates that no other sprint is in `ACTIVE` state.
Calling `completeSprint()` transitions the active sprint to `COMPLETED` and calculates rollover.

## 3. Story Completion Block
The `changeTaskStatus` method checks if the task is a `Story` and the target status is `DONE`. If so, it iterates over the nested `Subtasks`. If any subtask is not `DONE`, the operation fails, enforcing hierarchical integrity.

## 4. Delayed Task Calculation
When a sprint completes, any tasks still `OPEN` or `IN_PROGRESS` are classified as delayed. These tasks can either be rolled over into the next sprint automatically, or reported through a specific query method.

## One Flow, End to End
1. A `Story` and two `Subtask`s are created and linked.
2. A sprint is created (CREATED), started after the single-active check passes, and the story is added.
3. The first subtask moves OPEN -> IN_PROGRESS -> DONE.
4. Attempting to mark the story DONE fails while the second subtask is open.
5. The second subtask completes; the story now accepts DONE.
6. `completeSprint()` marks the sprint COMPLETED; any stragglers are rolled over or returned to backlog per the strategy.

## Correctness Invariants
- At most one ACTIVE sprint exists at any moment, enforced by the service.
- A story reaches DONE only when every subtask is DONE.
- A task belongs to at most one sprint at a time, per the clarifying answers.
- A COMPLETED sprint is frozen: no task additions or status changes against it.

## Reading Order for the Code
1. `Task` and one subclass to see the polymorphism boundary.
2. `Sprint` for status plus membership.
3. The service's transition methods, where all three constraints actually live.

## Interview Pacing (45 minutes)
- **0-10m:** Walk the task type tree and the composite boundary.
- **10-25m:** Trace a story blocked by an open subtask.
- **25-35m:** Start two sprints concurrently in discussion; the guard rejects the second.
- **35-45m:** Complete a sprint with mixed task states and narrate the rollover.

## What to Point at in the Room
- The story-completion guard inside `changeTaskStatus`: one method holding the hierarchy invariant.
- The atomic active-sprint check: the line the concurrency probe targets.
- The rollover branch at `completeSprint()`: where policy meets lifecycle.
