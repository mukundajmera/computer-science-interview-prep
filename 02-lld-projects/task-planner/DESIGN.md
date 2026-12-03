# Task Planner - Design

## System Architecture
The Task Planner consists of three main layers:
1. **Domain Entities**: `Task`, `Story`, `Subtask`, `Sprint`
2. **Business Logic Layer**: `TaskPlannerService` which enforces constraints.
3. **Data/State Layer**: In-memory data structures keeping track of tasks and sprints.

### Components and responsibilities
- **Domain entities**: `Task` (abstract in Java, concrete in Python, which instantiates it directly for Feature and Bug: id, title, type, status, assignee), `Story` (owns a list of `Subtask`s and refuses DONE while any subtask is unfinished), `Subtask` (points back to its parent `Story`), and in v3 `Epic` (accepts only `Story`, `Feature` or `Bug` children). `Sprint` holds an ordered task list and a `CREATED -> ACTIVE -> COMPLETED` status.
- **`TaskPlannerService`**: the only mutator. It owns the `tasks` and `sprints` maps, the `backlog` list and the single `activeSprint` reference, and it enforces the service-level constraints: duplicate ids are rejected, a second concurrent sprint cannot start, and only a `CREATED` sprint can start. Other constraints live on the entities: the subtask-DONE guard on `Story`, the child-type rule on `Epic` and the v3 dependency-DONE guard on `Task`.
- **Data/state layer**: two `HashMap`/`dict` indexes give O(1) lookup by task id and sprint id. Everything is in memory; there is no persistence.

### Data flow
`createTask` inserts into the `tasks` map and appends to `backlog`. `addTaskToSprint` moves a task out of the backlog into a sprint's list. `startSprint` flips the sprint to `ACTIVE` after checking no other sprint is active. `completeSprint` requires the sprint to be the active one, marks it `COMPLETED`, then moves every task that is not DONE back to the backlog (the only option in v1; the fallback in v2 and v3) or, in v2 and v3, into a named rollover sprint when one is given. `getDelayedTasks` scans completed sprints and returns their unfinished tasks.

### Data model
Each `Story` keeps its own `Subtask` list, so the subtask check on DONE is a local scan, not a service query. In v3 each `Task` also keeps a `dependencies` list; `setStatus(DONE)` throws when any dependency is not DONE, and the service's `addDependency` runs a depth-first search from the new dependency back to the dependent task and rejects the edge when a path already exists (the entity's own `addDependency` is a bare append), which keeps the dependency graph acyclic.

### Scaling and failure handling
Lookups are O(1); the scans are `getDelayedTasks` (every task of every completed sprint) and the v3 cycle check (O(tasks + dependency edges) per added edge). Both are fine in memory and are the first candidates for an index if task counts grow. Invalid operations fail loudly with exceptions (`IllegalArgumentException`/`IllegalStateException` in Java, `ValueError`/`RuntimeError` in Python) rather than silent no-ops. Most operations validate before mutating, but `completeSprint`/`complete_sprint` marks the sprint COMPLETED and clears the active-sprint reference before validating the rollover sprint (v2 and v3, both languages), so a bad rollover id throws after the flip; adding the stranded tasks afterwards is also rejected when the rollover sprint is already COMPLETED (`Sprint.addTask`/`add_task`).

### Trade-offs and worked numbers
A single `activeSprint` field enforces one-active-sprint in O(1) but hard-codes a global rule. Anonymous `Task` subclasses stand in for `Feature` and `Bug` in Java, which keeps the hierarchy small at the cost of no type-specific behavior. Velocity, introduced in v2, is the sum of story points of DONE tasks in a sprint: a sprint carrying tasks worth 5, 3 and 8 points with the 5- and 3-point tasks DONE reports a velocity of 8.

## Class Diagram

```mermaid
classDiagram
    class TaskType {
        <<enumeration>>
        EPIC, STORY, FEATURE, BUG, SUBTASK
    }
    class TaskStatus {
        <<enumeration>>
        OPEN, IN_PROGRESS, DONE
    }
    class SprintStatus {
        <<enumeration>>
        CREATED, ACTIVE, COMPLETED
    }
    class Task {
        +String id
        +String title
        +TaskType type
        +TaskStatus status
        +String assignee
        +changeStatus()
    }
    class Story {
        +List~Subtask~ subtasks
        +addSubtask()
        +changeStatus()
    }
    class Subtask {
        +Story parent
    }
    class Sprint {
        +String id
        +SprintStatus status
        +List~Task~ tasks
        +start()
        +complete()
    }
    class TaskPlannerService {
        +createTask()
        +createSprint()
        +startSprint()
        +completeSprint()
        +changeTaskStatus()
    }

    Task <|-- Story
    Task <|-- Subtask
    Story "1" *-- "*" Subtask
    Sprint "1" o-- "*" Task
    TaskPlannerService --> Sprint
    TaskPlannerService --> Task
```

## Sequence Diagrams

### Sprint Start Validation

```mermaid
sequenceDiagram
    actor User
    participant TaskPlannerService
    participant Sprint

    User->>TaskPlannerService: startSprint(sprintId)
    TaskPlannerService->>TaskPlannerService: checkActiveSprintExists()
    alt Active sprint exists
        TaskPlannerService-->>User: Throw Exception
    else No active sprint
        TaskPlannerService->>Sprint: setStatus(ACTIVE)
        Sprint-->>TaskPlannerService: OK
        TaskPlannerService-->>User: Success
    end
```

### Story Status Change (Checking Subtasks)

```mermaid
sequenceDiagram
    actor User
    participant TaskPlannerService
    participant Story
    participant Subtask

    User->>TaskPlannerService: changeTaskStatus(storyId, DONE)
    TaskPlannerService->>Story: changeStatus(DONE)
    Story->>Subtask: checkStatus()
    alt Subtasks not DONE
        Story-->>TaskPlannerService: Throw Exception
        TaskPlannerService-->>User: Error: Pending Subtasks
    else All Subtasks DONE
        Story->>Story: setStatus(DONE)
        Story-->>TaskPlannerService: Success
        TaskPlannerService-->>User: OK
    end
```
