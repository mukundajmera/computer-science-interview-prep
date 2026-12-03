# Finite State Machine - Design

## System Architecture

The FSM Engine utilizes the Builder Pattern to construct the state transitions and encapsulate the runtime state inside a `StateMachine` instance. The design heavily relies on parameterized Generics (e.g. `<C> Context`) to remain domain-agnostic. 

We utilize the Observer Pattern to push transition notifications via `StateChangeListener`.

### Components and responsibilities

`StateMachineBuilder` assembles the tables. `StateMachine` holds the states by name, the transitions grouped by from-state, and a pointer to the current state. `State` holds a name, a terminal flag and its entry and exit actions. `Transition` holds the event, the destination, an optional guard and its actions. Listeners receive a notification after a successful change.

### Worked trace

Take states `A` (start), `B` and `C` (terminal), a transition `A -go-> B` with a guard that is true, and `B -done-> C`. `fire("go", ctx)` runs the guard, then `A.onExit`, the transition actions, moves to `B`, runs `B.onEntry`, and notifies listeners: 4 steps in that order, matching the lifecycle in `APPROACH.md`. If the guard returns false, `fire` returns false and nothing else runs. After `fire("done", ctx)` the machine is in terminal `C`, so every later `fire` returns false.

### Code details for the v3 Python engine

In `python/v3-optimized/state_machine.py`:
- `fire` returns false at once if there is no current state or it is terminal (lines 26 to 27).
- Transitions are looked up by the current state name and, if none matches, by the state's `parent` (line 60), so v3 supports parent states.
- If an exit, transition or entry action raises, the current-state pointer is put back to the original state and the exception is raised again (lines 57 to 59). This is stronger than the plain "bubble up" text in `APPROACH.md`. Side effects of actions that already ran are not undone.
- A notification goes out only when the global switch is on and the source state's own switch is on.

### Starting the machine

`start(context)` only runs the initial state's entry action; it does not fire an event. A machine built with an unknown initial name has no current state, and `fire` then returns false in the v3 Python code.

### Scaling and trade-offs

The tables are plain maps, so a lookup is a dictionary access plus a scan of that state's transitions. The engine keeps one mutable pointer, so concurrent `fire` calls need either one thread owning the machine or an outer lock (see `PITFALLS.md`).

## Class Diagram

```mermaid
classDiagram
    class StateMachine~C~ {
        -Map states
        -Map transitions
        -State currentState
        -List listeners
        +start(context: C)
        +fire(event: String, context: C) boolean
        +getCurrentState() String
        +isTerminal() boolean
    }
    
    class StateMachineBuilder~C~ {
        -Map states
        -Map transitions
        +withState(name: String, isTerminal: boolean)
        +withTransition() TransitionBuilder
        +build() StateMachine
    }
    
    class State~C~ {
        -String name
        -boolean isTerminal
        -List entryActions
        -List exitActions
        +onEntry(context: C)
        +onExit(context: C)
    }
    
    class Transition~C~ {
        -String fromState
        -String toState
        -String event
        -TransitionGuard guard
        +evaluateGuard(context: C) boolean
        +executeActions(context: C)
    }
    
    StateMachineBuilder --> StateMachine : creates
    StateMachine "1" *-- "many" State : manages
    StateMachine "1" *-- "many" Transition : manages
    Transition --> State : transitions between
```

## Sequence Diagram: Event Firing Lifecycle

```mermaid
sequenceDiagram
    participant Client
    participant FSM as StateMachine
    participant CurrentState as State (From)
    participant Trans as Transition
    participant NextState as State (To)
    
    Client->>FSM: fire("EVENT", context)
    FSM->>Trans: evaluateGuard(context)
    alt Guard allows
        Trans-->>FSM: true
        FSM->>CurrentState: onExit(context)
        FSM->>Trans: executeActions(context)
        FSM->>NextState: onEntry(context)
        FSM-->>Client: true (Transition successful)
    else Guard rejects
        Trans-->>FSM: false
        FSM-->>Client: false (Transition rejected)
    end
```

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Code Walkthrough](./CODE-WALKTHROUGH.md)
