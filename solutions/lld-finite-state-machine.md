# 🏆 Coach Answer: Finite State Machine — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute
Design a reusable, domain-agnostic finite state machine (FSM) engine that starts from a single designated start state and can end in any of several configured terminal states. Callers configure states, transitions, guard predicates, and entry/exit/transition actions dynamically, then drive execution by firing events with a generic `<C> Context`.

## Requirements to confirm
- **Functional:** Fluent builder API to register states and transitions; `fire(event, context)` execution; conditional guards (`Predicate<Context>` in Java, `Callable[[Context], bool]` in Python); `onEntry`, `onExit`, and transition actions; and global/per-state `StateChangeListener` notifications.
- **Non-functional:** Domain-agnostic engine via generics (`<C> Context`), Open-Closed extensibility without modifying engine code, and state consistency when guards fail or actions throw.
- **Constraints:** Standard library only (Java 11+, Python 3.8+); if multiple transitions match an event from the current state, the first satisfied guard is selected.

## Core design
- **`StateMachine`:** The central engine holding configuration maps of states and transitions alongside the `currentState` pointer.
- **`StateMachineBuilder`:** A fluent Builder that registers states, transitions, guards, and actions, then seals an immutable runtime configuration on `build()`.
- **`State` and `Transition`:** `State` holds `onEntry`/`onExit` actions and a terminal flag; `Transition` connects states on a trigger event with an optional guard and transition actions.

During `fire(event, context)`, the engine runs a strict six-step lifecycle: (1) match the event and evaluate the guard (a false guard returns `false` with no actions run), (2) execute the current state's `onExit` actions, (3) execute the transition's actions, (4) update `currentState`, (5) execute the new state's `onEntry` actions, and (6) notify subscribed `StateChangeListener` observers.

## Key trade-offs
- **Table-driven builder vs. GoF State Pattern:** The polymorphic State Pattern scatters transition logic across state classes and forces class edits when flows change; a table-driven map centralizes transitions (Open-Closed), though per-state behavior is less co-located.
- **Synchronous `fire` vs. thread-safe actor queue:** Synchronous `fire` guarantees deterministic ordering and a simple mental model, leaving concurrency control to the caller (or an actor-queue wrapper).
- **Bubble-up exceptions vs. automatic `ERROR` state:** Letting action exceptions bubble up avoids partial rollback logic and keeps `currentState` intact, at the cost of requiring callers to handle failures or define wildcard error transitions.

## Failure modes and follow-ups
- **Partial side effects on action failure:** Because `onExit` and transition actions run before `currentState` updates, an exception leaves `currentState` safely unchanged, but earlier external side effects already executed—actions must be idempotent or externally transactional.
- **Listener exceptions:** `StateChangeListener` runs after `currentState` updates, so state remains consistent; interviewers may ask whether listener failures should bubble up or be isolated per listener.
- **Wildcards and runtime edits:** Any-state error transitions require defining lookup precedence (specific before wildcard), and runtime topology edits require building a new machine and migrating `currentState` and context.

## Go deeper
**[Read the Canonical Strong Answer](../02-lld-projects/finite-state-machine/STRONG-ANSWER.md)**
