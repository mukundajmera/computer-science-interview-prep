# Task Planner - Approach

## Entity Identification
- **Tasks**: An abstract `Task` concept with subclasses for `Story`, `Subtask`, `Bug`, `Feature`, etc.
- **Sprint**: Holds a collection of tasks and a status.
- **Service**: Orchestrates task creation, sprint management, and transitions.
- In the v3 code, `Epic extends Task` carries `storyPoints` and a `getChildren()` list, and `Sprint` exposes `addTask` / `removeTask` plus a guarded `SprintStatus`.

## Design Patterns
- **Composite Pattern**: Used for task hierarchies. A `Story` acts as a composite containing `Subtask` leaves. Completing a `Story` requires checking the status of all child `Subtask`s.
- **State Pattern**: Used to manage Task and Sprint lifecycle transitions, ensuring valid status changes (e.g., CREATED -> ACTIVE -> COMPLETED for sprints, OPEN -> IN_PROGRESS -> DONE for tasks).

## Step 1: Model the Hierarchy Once
- Only `Story` nests `Subtask`s in this version; bugs and features stay flat, per the clarifying answers.
- The composite's completion rule lives on `Story`, not in the service: a story with any open subtask refuses DONE.

## Step 2: Guard the Two System Constraints
- **Sprint Lifecycle Constraints**:
- Ensure a singleton-like state constraint at the system level: `TaskPlannerService` tracks the current active sprint. Attempting to start another sprint throws an exception.
- When completing a sprint, we iterate through its tasks to find uncompleted tasks and either unassign them (move to backlog) or immediately roll them into a newly created sprint.

## Rollover Strategies
- We can return delayed tasks on demand by checking the status of tasks attached to historical sprints.
- Rollover is a completion-time decision: auto-move to the next sprint, or return to backlog; make the choice a strategy, not a branch in the service.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Hierarchy | Composite on `Story` only | Matches the stated scope; keeps other task types simple. |
| One active sprint | Service-level guard | The invariant is global, so it lives above the `Sprint` object. |
| Delayed tasks | Computed query, not stored flag | Delay is derived from sprint completion plus task status, so it cannot go stale. |
| Rollover | Pluggable strategy at completion | Backlog vs next-sprint is a policy choice teams change. |

## Time-Boxed Plan (45 minutes)
- **0-10m:** Task type tree, composite scope, and the two constraints.
- **10-25m:** Task classes plus the story-completion block.
- **25-35m:** Sprint lifecycle with the single-active guard.
- **35-45m:** Rollover, delayed-task query, and the extensibility defense.

## Extensibility Story
- New task type: a new `Task` subclass; no service changes.
- New status: extend the state machine's transition table, not the call sites.
- Both follow the NFR: add behavior without modifying existing code.

## Risks to Name Early
- The single-active guard is a race window if split into check-then-set; make it atomic from the first draft.
- Storing "delayed" on the task creates a cleanup obligation; derive it instead.
Anchor every claim to the v3 class that implements it.
The two hard gates drive the design; everything else is support.
