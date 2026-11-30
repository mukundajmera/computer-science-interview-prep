# Multi-Agent Orchestrator

## 🚀 Follow-Ups (Optional Extensions)

The current baseline orchestrator proves the fundamental concepts of state management, routing, and termination bounds. The following features are strictly **optional, unimplemented extensions** that can be discussed as advanced follow-ups in an architectural interview setting.

### 1. Hierarchical Agent Topologies (Unimplemented)
**Concept:** The current implementation uses a flat routing registry—a single `SupervisorOrchestrator` routes messages sequentially between a `Researcher`, `Coder`, and `Reviewer`. As system complexity grows, a flat topology can become a routing bottleneck.
**Extension:** Implement nested supervisors. A top-level "Manager" orchestrator delegates sub-goals to lower-level specialized orchestrators (e.g., a "Code Base Supervisor" managing its own mini-loop of researchers, developers, and QA bots). This requires standardizing `BaseAgent` and `SupervisorOrchestrator` such that an orchestrator can recursively register as an agent inside another orchestrator.

### 2. Human-in-the-Loop Review Checkpoints (Unimplemented)
**Concept:** Currently, the system runs autonomously from `turn=1` to `max_turns` without stopping unless it hits a termination condition. For high-risk actions (e.g., executing code or dropping a database), human oversight is critical.
**Extension:** Introduce a checkpointing mechanism. If a `ReviewerAgent` flags a high-risk change, it halts execution, returning an intermediate state to the frontend UI. The system serializes the `AgentState` to a database and waits. A human operator reviews the change and manually injects a continuation message back into the orchestrator to resume the loop from the saved state.

### 3. Async Parallel Tool Calling (Unimplemented)
**Concept:** The orchestrator loop currently yields single messages sequentially (`agent.process(...)`). If a task requires calling five different APIs to gather research, it does so one at a time.
**Extension:** Implement a scatter-gather concurrency pattern. The `SupervisorOrchestrator` could dispatch a message to multiple worker agents simultaneously (e.g., using Python's `asyncio.gather()`). The results are awaited concurrently and then written to the thread-safe blackboard, drastically reducing overall latency for heavily I/O-bound parallelizable sub-tasks.

## Expected direction per extension

1. **Hierarchical topologies**: the key move is making `SupervisorOrchestrator` satisfy the same `BaseAgent` interface it routes to, so nesting needs no special cases. Watch for termination: each level needs its own turn budget, and a cycle in a child must not burn the parent's budget silently.
2. **Human-in-the-loop**: the hard part is not pausing but resuming. `AgentState` must be serializable (history + blackboard + `step_index`), and the continuation message must re-enter the loop at the exact next routing step, not restart it.
3. **Async parallel calls**: `asyncio.gather()` is the easy half. The follow-up that separates candidates is what happens to the blackboard: concurrent writers need either a lock, a copy-on-write snapshot per agent, or a merge policy for conflicting writes.

## Additional follow-ups to prepare

1. **How would you catch semantic (not exact-string) cycles?**
   - *Answer strategy*: Replace exact signature matching with similarity over recent messages (embedding distance or normalized text overlap), or track state-level progress signals (e.g., blackboard diff per turn) and halt when no progress is made for N turns.
2. **How do you make a run debuggable after the fact?**
   - *Answer strategy*: The append-only `history` already is the audit log. Persist it per run with the final `AgentState`, and support replay from any `step_index` for deterministic reproduction.
3. **How would you add per-agent tool permissions?**
   - *Answer strategy*: Extend the registry entry with an allowed-tool set; the supervisor rejects a dispatched message whose implied action exceeds the agent's grant, halting with a policy violation reason distinct from `Cycle detected`.

## Level expectations

- **Mid-level**: explains the blackboard vs history split and why termination bounds matter.
- **Senior**: designs human-in-the-loop resume correctly and identifies the blackboard race before being asked.
- **Staff**: frames the supervisor as a deterministic engine around stochastic agents, and scopes semantic cycle detection without hand-waving.

## Interviewer probes to prepare

- *Probe*: "Your cycle detector fires on exact strings. A paraphrasing reviewer defeats it. What now?"
  - *Response*: Exact-match detection is a floor, not a ceiling; add a no-progress heuristic over the blackboard so any loop, semantic or not, eventually halts.
- *Probe*: "What does the supervisor do with a message to a recipient that is not registered?"
  - *Response*: It halts immediately with an unknown-recipient reason; silently dropping or rerouting would corrupt the audit trail.

## Questions to ask back

- "Is the agent set fixed at startup, or can agents register mid-run?"
- "Should a halted run be resumable, or is halt terminal?"
- "Who owns the turn budget: the supervisor globally, or per agent?"

## Extension interactions

- Hierarchical supervisors multiply the cycle-detection problem: signatures must be scoped per orchestrator, or a child loop fools the parent detector.
- Human-in-the-loop and async parallel calls conflict on ordering: a paused run with in-flight parallel writes needs a defined merge point before serialization.
- Semantic cycle detection composes with turn budgets: the no-progress heuristic becomes a third, cheaper halt reason between cycle detection and exhaustion.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)
- [Pitfalls](./PITFALLS.md)
