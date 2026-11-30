# Task Planner - Follow-Up Questions

## Follow-up questions
1. **Story Point Velocity**: How would you modify the system to calculate the team's velocity (total story points of DONE tasks) over historical sprints?
   - *Expected direction:* velocity is a read-only aggregation over completed sprints: sum `storyPoints` for DONE tasks per sprint, keep it a query so history stays immutable.

2. **Dependency Blockers**: How would you implement a feature where Task B is blocked by Task A, preventing Task B from moving to IN_PROGRESS until A is DONE?
   - *Expected direction:* same shape as the story-completion block, generalized: a transition guard consults a depends-on edge; keep the edge data on the task, the rule in the transition.

3. **Custom Workflows**: What if different task types have different lifecycle states (e.g., Bug has "TO_REPRODUCE")?
   - *Expected direction:* per-type state machines behind one transition interface; the service asks the task whether a transition is legal instead of owning a global table.

## Variants and extensions
- **Gantt Chart Predecessors**: Implementing a directed acyclic graph (DAG) for task dependencies and detecting circular dependencies.
  - *Expected direction:* cycle detection runs at dependency-creation time (DFS over the new edge), so invalid graphs can never be stored.
- **Event Sourcing**: Storing every state transition as an immutable event to rebuild the current state and audit history.
  - *Expected direction:* the transition guard emits the event; replay rebuilds state, and the audit trail is free.

## Interviewer probes to prepare
- "If we have millions of tasks, how would you query delayed tasks efficiently?"
  - *Direction:* delayed = not-DONE in a completed sprint; index tasks by sprint and status so the query touches one completed sprint's open set, not the whole store.
- "How does your system handle concurrent users trying to start different sprints?"
  - *Direction:* the single-active guard must be atomic: one check-and-set in the service (lock or CAS), so two racing starts cannot both pass.

## Mid vs Senior vs Staff
- **Mid** probes features: velocity, blockers, custom states.
- **Senior** probes invariants: atomicity of the active-sprint guard, and where transition rules live.
- **Staff** probes history: event sourcing, auditability, and efficient queries over millions of tasks.

## Probes Worth Volunteering
- Rollover storms: a perpetually incomplete task ping-ponging across sprints; a policy (cap, escalation) belongs in the rollover strategy.
- Subtask depth: this version allows one level under Story; say so before being asked.

## Beginner vs Staff
A beginner builds classes that compile. A Staff candidate locates every business rule in exactly one place: hierarchy rules on the composite, sprint rules in the service, transition rules in the state machine, and shows a new rule slotting in without touching the others.

## Signals Interviewers Listen For
- The two hard gates (single active sprint, blocked story completion) described as atomic checks, not conventions.
- Delayed tasks computed, not stored.
- Rollover framed as a pluggable strategy.

## How to Run the Discussion
- Answer blockers and velocity with the same move: a query or guard over existing edges, never a new stored flag.
- Pick the extension the interviewer leans toward and trace where its rule lives.
Depth on one extension beats a tour of all four.
The concurrent-start probe is the deciding question; rehearse it.
Keep each answer anchored to a guard or query that exists.
Velocity is the warm-up; dependency DAGs are where the round is won.
Keep extension answers inside the existing pattern seams.
Rehearse the rollover-storm policy answer aloud.
