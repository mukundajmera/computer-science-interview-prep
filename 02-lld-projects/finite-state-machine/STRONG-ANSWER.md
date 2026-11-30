# LLD Solution: Finite State Machine

**Time Target:** 45 minutes

## 1. Requirements Clarification & Boundary Defense
**Say:** "The core requirement is to orchestrate a deterministic flow across a set of states connected by valid transitions. The machine must support a single start state, multiple terminal states, and dynamic extensible additions of states and transitions. I will ensure we can conditionally evaluate transitions via guards and execute side-effects via entry, exit, and transition actions."

## 2. API Design & Generics
**Say:** "To keep the core logic domain-agnostic, I will heavily use parameterized generics (e.g., `<C> Context` in Java) throughout the components. This prevents business models from polluting the FSM engine. I will use a fluent `StateMachineBuilder` API to encapsulate construction, ensuring the engine remains in a valid, immutable configuration at runtime."

## 3. Data Structure & Pattern Rationale
**Say:** "Instead of the classic polymorphic State Pattern—which tightly couples state logic and scatters transition logic, violating the Open-Closed Principle when adding new flows—I will use a Table-Driven Builder approach. The engine centralizes the configuration maps (states and transitions) into the `StateMachine` which evaluates the rules without modifying existing state classes."

## 4. Atomic State Transition Lifecycle
**Say:** "State transitions will follow a strict, sequential lifecycle during the `fire(event, context)` loop:
1. Validate the event matches a transition and evaluate the predicate guard.
2. If allowed, execute the current state's `onExit` actions.
3. Execute the transition's actions.
4. Update the internal `currentState` pointer.
5. Execute the new state's `onEntry` actions.
6. Notify subscribed `StateChangeListener` observers."

## 5. Failure Handling & Concurrency Discussion
**Say:** "If a guard condition fails, the transition simply rejects (`fire` returns false). If a runtime exception occurs during action execution (like an exit or transition action), standard implementations should let it bubble up, disrupting the flow without advancing the machine. Because volatile actions run before updating the `currentState` pointer, the state machine avoids partial rollbacks and remains safely in the original state."

## Facts to have on call

- The engine is table-driven: states, transitions, guards, and actions live in configuration maps inside `StateMachine`, built once via `StateMachineBuilder`.
- Generics (`<C> Context`) keep the engine domain-agnostic; business models never appear in engine signatures.
- The fire lifecycle is six ordered steps: match and guard, onExit, transition actions, pointer update, onEntry, listener notification.
- The `currentState` pointer updates only after exit and transition actions succeed, so an exception leaves the machine in the original state.
- A failed guard is not an error: `fire` returns false and nothing runs.

## Trade-offs to name unprompted

| Choice | Benefit | Cost |
|---|---|---|
| Table-driven builder over State Pattern | Open-closed: new flows add config, not classes | Transition logic is centralized, not co-located with each state |
| Synchronous `fire` | Simple, deterministic ordering | Concurrency is the caller's problem |
| Bubble-up exceptions | No partial rollback, simple mental model | Caller must handle failures; no automatic ERROR state |
| Wildcard transitions | Any-state ERROR handling without N edges | Lookup order must be defined (specific before wildcard) |

## Failure mode to volunteer

"One thing I would call out myself: because actions run before the pointer update, a side effect in an exit action has already happened if a later action throws. The state is safely unchanged, but the outside world may have seen a partial effect. The honest answer is that actions should be idempotent or externally transactional; the FSM guarantees state consistency, not side-effect atomicity."

## What not to claim

- Do not claim the machine is thread-safe: `fire` as described is single-threaded; say so and offer the actor-queue extension.
- Do not claim side effects roll back: only the state pointer is protected.
- Do not present the table-driven approach as strictly better: acknowledge the State Pattern wins when per-state behavior is rich and cohesive.

## Likely follow-up Q&A

- **Q: Why not the State Pattern?** A: It scatters transition logic across state classes, so adding a flow touches many classes; the table keeps the flow readable in one place.
- **Q: How do you add a state at runtime?** A: The builder seals configuration at `build()`; a runtime change means building a new machine and migrating `currentState` and context, or explicitly extending the map API with validation.
- **Q: What if a listener throws?** A: The pointer already updated, so the state is consistent; policy choice between bubbling and per-listener isolation.

## Closing line

"This design buys determinism and extensibility by centralizing the transition table and fixing the fire lifecycle; its two honest boundaries are single-threaded firing and side-effect atomicity, and both are deliberate."
