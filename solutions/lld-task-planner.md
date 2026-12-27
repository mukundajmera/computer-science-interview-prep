# 🏆 Coach Answer: Task Planner — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Medium  
> **Time Target:** 45 minutes

---

## The problem in one minute

Design an object-oriented task-planning backend (like Jira or Trello) supporting hierarchical work items (`Epic`, `Story`, `Bug`, `Subtask`), task dependencies, and sprint lifecycles. The system must enforce strict domain invariants: subtasks bind only to stories, epics cannot nest epics or subtasks, dependency graphs remain acyclic (DAG), and at most one sprint is `ACTIVE` at any time.

## Requirements to confirm

- **Functional:** `createTask`, `createSubtask`, `addToEpic`, `addDependency(taskId, dependsOnId)`, `createSprint`, `startSprint`, and `completeSprint(sprintId, rolloverSprintId)` on `TaskPlannerService`.
- **Non-functional:** Reject duplicate IDs and invalid parent-child links before mutating state; detect dependency cycles on edge insertion in `O(V + E)` time; prevent concurrent races when completing stories or sprints.

## Core design

`TaskPlannerService` orchestrates an abstract `Task` hierarchy (`Epic`, `Story`, `Subtask`) and `Sprint` (`CREATED`, `ACTIVE`, `COMPLETED`). Using the **Composite Pattern**, `Story` holds `List<Subtask>` and overrides status transitions so it cannot move to `DONE` while subtasks remain open, while `Epic` holds Stories and Bugs. Implicit **State Pattern** guards ensure tasks transition (`OPEN` → `IN_PROGRESS` → `DONE`) only when dependencies are satisfied.

Across versions, `v1-basic` covers core tasks and statuses, `v2-extended` adds sprint rollover and story-point velocity, and `v3-optimized` adds DFS cycle detection in `addDependency` plus hierarchical validation across Epics, Stories, and Subtasks.

## Key trade-offs

- **Cycle check on `addDependency` vs. deferred check at execution time:** Running DFS on insertion guarantees the graph is always a valid DAG at `O(V + E)` write cost, optimizing for frequent reads and status checks.
- **Adjacency list on `Task` vs. central graph in `TaskPlannerService`:** Storing dependencies inside `Task` speeds up single-task lookups, though massive fan-out increases per-entity memory.
- **Optimistic versioning (ETag) vs. `ReentrantReadWriteLock` on `Story`:** Version checks avoid server-side lock contention for read-heavy APIs, whereas locks simplify strong in-memory consistency.

## Failure modes and follow-ups

- **Story-completion race:** If one user marks a `Story` `DONE` while another concurrently adds an `OPEN` `Subtask`, an inconsistent state occurs unless guarded by a per-`Story` `ReentrantReadWriteLock` or optimistic version check.
- **Cyclic dependency rollback:** If `addDependency` detects a cycle via DFS, it throws `IllegalStateException` / `RuntimeError` before appending the edge, preserving the prior valid DAG.
- **Deep dependency stack overflow:** Recursive DFS can hit stack limits on pathological chains of thousands of tasks; mitigating this requires iterative DFS or a maximum depth cap.

## Go deeper

Please see the [Task Planner Strong Answer](../02-lld-projects/task-planner/STRONG-ANSWER.md) for the complete 45-minute interview guide, code examples, and edge-case tests.


 