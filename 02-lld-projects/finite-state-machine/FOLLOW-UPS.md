# Finite State Machine - Follow-Up Questions

## Follow-up questions

1. **How would you support "any" state transitions? (e.g., transition to ERROR from ANY state)**
   - *Answer strategy*: Discuss adding a special wildcard `*` state identifier to the transitions map, and updating the `fire` method to check wildcard transitions if no specific transition matches the event.

2. **How do you handle cyclic transitions where a state transitions to itself?**
   - *Answer strategy*: Explain that cyclic transitions are just standard transitions where `toState` == `fromState`. The FSM should normally run `onExit` and `onEntry` for these, unless explicitly configured as an "internal transition" which skips entry/exit actions.

## Variants and extensions

- **Hierarchical / Nested State Machines (Statecharts)**
  - Extend the design so that a `State` can internally contain an entire `StateMachine`. If an event is not handled by the nested state machine, it bubbles up to the parent machine.
- **Asynchronous Event Queues**
  - Wrap the StateMachine in an Actor pattern. Instead of `fire` executing synchronously on the caller's thread, events are placed in an inbox queue and processed strictly sequentially by a background worker, preventing concurrency issues natively.
- **Serialization and Persistent Hydration**
  - Discuss how to serialize a live state machine. Usually, you only need to serialize the `currentState` string and the `Context` data. The state machine topology (states, transitions, actions) is stateless code configuration built at startup.

## Interviewer probes to prepare

- *Probe*: "What happens if a transition action throws a runtime exception?"
  - *Response*: It disrupts the execution flow. Depending on requirements, we might want to catch these and trigger an automatic transition to an `ERROR` state, or let it bubble up, meaning the state remains unchanged (as the `currentState` pointer updates at the end).

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Pitfalls](./PITFALLS.md)

## Additional follow-ups to prepare

1. **How would you make `fire` thread-safe if multiple threads feed events?**
   - *Answer strategy*: Either document `fire` as single-threaded by contract and hand concurrency to an external actor/queue, or serialize `fire` with a lock. Discuss why locking inside the engine risks holding the lock across user-supplied actions (deadlock and reentrancy hazards).
2. **How do guards get access to business data without the engine knowing the domain?**
   - *Answer strategy*: The guard is a predicate over the generic `Context`; the engine passes context through and never inspects it. This keeps the engine domain-agnostic while guards stay strongly typed at the call site.
3. **How would you support multiple listeners, and what happens if one throws?**
   - *Answer strategy*: Iterate a listener list after the pointer update. Decide policy: let the exception bubble (state already advanced, so no rollback) or catch per-listener so one bad observer cannot silence the rest.
4. **How would you validate a machine configuration at build time?**
   - *Answer strategy*: In the builder, check for a single start state, unreachable states, transitions referencing unknown states, and terminal states with outbound transitions (if disallowed). Fail fast at `build()`, not at first `fire`.

## Level expectations

- **Mid-level**: answers the wildcard and cyclic questions with the map and entry/exit-action semantics, and can sketch the fire lifecycle from memory.
- **Senior**: raises thread-safety and exception policy unprompted, and distinguishes internal transitions from self-transitions.
- **Staff**: frames the design choices as contracts (who owns concurrency, who owns rollback), and can extend to hierarchical machines or persistent hydration without breaking the existing API.

## Extension interactions

- Hierarchical machines interact with the wildcard question: a `*` transition at the parent level becomes the natural fallback after nested machines decline an event.
- The async event queue interacts with the exception probe: a background worker turns action exceptions into a queue-processing policy question (drop, dead-letter, or stop the world).

## Questions to ask back

- "Do events need to be processed in strict arrival order, or is concurrent firing acceptable?"
- "Is the machine topology fixed at startup, or must states and transitions be added at runtime?"
- "Should a failed transition be silent, return a status, or throw?"
- "Are entry/exit actions allowed to fire further events (reentrancy), or is that forbidden by contract?"
