# Finite State Machine - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | Strong signal |
| --- | --- | --- |
| **API Design & Generics** | 25% | Uses fluent interfaces (Builder), applies generics appropriately for the context without domain leakage, code reads cleanly. |
| **State Management** | 25% | Correctly handles the transition lifecycle (Exit -> Transition Actions -> State Update -> Entry). Prevents invalid transitions. |
| **Extensibility** | 20% | Open-closed principle is respected; adding states or transitions does not require modifying core logic classes. |
| **Testing & Robustness** | 20% | Thoroughly tests guards, multiple actions, missing states, and terminal condition boundaries. |
| **Clean Code** | 10% | Readable, DRY, good naming conventions, avoids massive nested conditionals. |

## Performance Bands

- **Strong Hire**: Implements a robust Builder pattern, handles generics flawlessly, correctly orchestrates entry/exit/transition actions, and includes comprehensive tests covering edge cases.
- **Hire**: Meets core functional requirements, uses an object-oriented approach, but API might be slightly clunky or missing fluent chaining. Generics might be loosely typed (e.g. `Object` instead of `<C>`).
- **Lean No Hire**: Core transitions work but code tightly couples the FSM to a specific domain model. Misses execution of actions during the correct lifecycle phase.
- **No Hire**: Fails to implement dynamic state additions (hardcodes transitions). 

## What Each Level Looks Like
| Dimension | Weak | Solid | Strong |
| --- | --- | --- | --- |
| API Design and Generics | Transitions hard-coded in `if` chains | Builder with `withState` and `withTransition` | Generic context type, no domain imports, a builder that rejects partial setups |
| State Management | Updates the pointer first | Exit, transition actions, state update, entry in that order | Also says what happens when an action throws and what is not undone |
| Extensibility | New state means editing the engine | New states and transitions come through the builder | Explains why a table beats the State pattern for dynamic flows (`APPROACH.md`) |
| Testing and Robustness | Only the happy path | Guard true and false, terminal state | Overlapping guards, unknown event, unknown destination, exception in an action |
| Clean Code | One long method | Named helpers | Small classes with one reason to change |

## Probe Questions
1. Two transitions match one event. Which wins? Expected: the first with a true guard (`PROBLEM.md`).
2. An entry action throws. What state is the machine in? Expected: the candidate names the rule and the side effects that stay.
3. Can a terminal state fire? Expected: no.

## Hard Failure Gates
- **Non-atomic state transitions**: Updating the internal `currentState` pointer before running exit actions or guard evaluations.
- **Terminal state violation**: Allowing a transition to fire when the engine is already in a terminal state.
- **Ignoring guard failures**: Executing state changes even when `evaluateGuard` returns false.

## Cross-links
- [Code Walkthrough](./CODE-WALKTHROUGH.md)
- [Pitfalls](./PITFALLS.md)
