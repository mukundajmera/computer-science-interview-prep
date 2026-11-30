# Multi-Agent Orchestrator

## ⚠️ Pitfalls

When designing and extending multi-agent systems, several common pitfalls can derail execution reliability and performance.

### 1. Infinite Agent Ping-Pong (Strict Cycles vs. Semantic Cycles)
**The Pitfall:** Agents get trapped in an endless loop of rejecting and retrying the same incorrect output, draining the turn budget without making progress.
**Concrete Counterexample:** In the current implementation, if the `coder` produces code labeled `"bad_code"`, the `reviewer` explicitly responds with the exact string `"cycle_trigger"`, which in turn causes the `coder` to produce `"bad_code"` again. 
**Current Mitigation:** The system computes an exact tuple `(next_msg.sender, next_msg.recipient, next_msg.content)` and checks it against a `seen_signatures` set, immediately halting with `"Cycle detected"`.
**Remaining Vulnerability:** Because the check relies on *exact string equality*, it is blind to semantic cycles. If the `reviewer` slightly alters the rejection text each time (e.g., appending a timestamp or rephrasing), the string equality check fails, the loop bounds are not triggered early, and the system continues ping-ponging until it hits `"Turn exhaustion"`.

### 2. Blackboard Race Conditions (Async Environments)
**The Pitfall:** If agents were extended to operate in parallel, multiple agents writing to the shared `blackboard` concurrently could cause race conditions.
**Concrete Counterexample:** A concurrent `coder_a` and `coder_b` both try to read `state.blackboard['turn_count']`, increment it, and write it back. Without a mutex lock or thread-safe atomic operations on the dictionary, the updates will overwrite each other destructively.
**Current Mitigation:** The existing baseline implementation is strictly sequential and synchronous. The `SupervisorOrchestrator` only processes one `current_msg` and dispatches to one `agent` at a time, so no race conditions exist. If parallel tool calling or async agent processing is added (optional extension), the blackboard dictionary must become thread-safe.

### 3. Unbounded Context Explosion
**The Pitfall:** Storing massive amounts of generated data directly in the linear `history` array can quickly exceed the context window limits of an LLM.
**Concrete Counterexample:** If a `researcher` agent downloads a 10MB CSV file, passing that 10MB payload directly inside `content` via the message routing `history` would bloat the prompt and cause an immediate token limit exception.
**Current Mitigation:** The `blackboard` pattern is utilized so that bulky artifacts (`research_data`, `code`, `review`) can be stored centrally by reference. The message `history` remains lightweight, acting primarily as a routing envelope (e.g., passing `"Research data for: <topic>"`).

## Additional pitfalls to prepare

### 4. Consensus Keyword Collision
**The Pitfall:** Using a magic string like `CONSENSUS_REACHED` as the halt signal means any agent that accidentally emits that text (e.g., inside generated prose or code) terminates the run early with a false "success".
**Signal:** A run halts with consensus far earlier than expected, with a blackboard that is clearly incomplete.
**Fix:** Use a structured signal: a dedicated message field or a strict envelope format, validated by the supervisor, rather than substring or equality checks on free-form content.

### 5. Treating Turn Exhaustion as Failure Handling
**The Pitfall:** Letting `Turn exhaustion` be the only backstop. By the time the budget burns out, you have paid for N LLM calls that produced nothing, and you still have no diagnosis.
**Signal:** Cost per run drifts up while success rate stays flat.
**Fix:** Layer the bounds: cycle detection first, no-progress detection second, turn budget last. Each earlier bound is cheaper and more informative.

### 6. Implicit Coupling via Blackboard Keys
**The Pitfall:** Agents start reading blackboard keys that were never part of any contract (e.g., `coder` peeking at `review` drafts mid-turn), creating hidden dependencies that break when any agent's write order changes.
**Signal:** Tests pass only when agents run in one specific order.
**Fix:** Declare blackboard key ownership per agent and enforce scoping in review; the rubric's "predictably scoped keys" standard exists for exactly this.

## The pattern underneath

Every pitfall here is the same shape: a stochastic component (the agents) wrapped in a deterministic engine (the supervisor) where the engine's invariants were assumed instead of enforced. The fix is always to move the invariant into the engine: halt reasons, budgets, scoping, and validation belong to the supervisor, never to agent goodwill.

## Review cues

- Can the candidate name the halt reason for every termination path (consensus, cycle, exhaustion, unknown recipient)?
- Do they distinguish a loop the detector catches from one it cannot?
- When they add async, do they reach for blackboard locking before or after being prompted?

## Recovery moves

- If an interview answer hangs on "the agents will figure it out", redirect: the engine must terminate on its own authority.
- If blackboard design goes vague, ask for the key list and who writes each one.
- If cycle detection is exact-match only, ask what a paraphrasing agent does to it.

## Pre-submission checklist

- [ ] Every loop path has a deterministic bound.
- [ ] Consensus cannot be triggered by incidental content.
- [ ] Blackboard keys have declared owners.
- [ ] The unknown-recipient path halts loudly.
- [ ] Bulky artifacts live on the blackboard, not in message history.
