# Multi-Agent Orchestrator

## 📝 Rubric

The following rubric provides candidate-created guidance for grading an orchestrator implementation. This is not an official company scorecard, but rather a reference for observable dimensions and performance signals.

| Dimension | 1-2 (Needs Improvement) | 3 (Meets Bar) | 4-5 (Strong/Exceptional) |
| --- | --- | --- | --- |
| **Architecture & Structure** | Orchestration logic is tightly coupled with agent logic (e.g., agents calling each other directly without a supervisor). Missing blackboard pattern or message envelope structure. | Implements a central `SupervisorOrchestrator` acting as the ReAct loop engine. Agents implement a common `BaseAgent` interface. Clear separation of `history` and `blackboard` in `AgentState`. | Highly decoupled. Supervisor logic is completely independent of specific agent implementations. Clean, immutable `AgentMessage` design. Blackboard keys are well-defined and predictably scoped. |
| **Safety & Loop Bounds (Correctness)** | Vulnerable to infinite loops. Lacks cycle detection or a maximum turn budget. System hangs if an agent continually responds with bad output. | Enforces a `max_turns` budget (causing `Turn exhaustion`) to bound execution. Implements basic cycle detection to halt on redundant loops (e.g., checking if `(sender, recipient, content)` matches any in a `seen_signatures` set). | Exhaustive safety invariants. Differentiates clearly between deterministic loop failures (`Cycle detected`, `Turn exhaustion`) and success. Gracefully handles unparseable agent responses or missing registry roles. |
| **State Consistency & Consensus** | Blackboard state is overwritten destructively or race conditions exist (in async models). System fails to halt correctly when agents reach agreement. | Maintains an append-only `history` of `AgentMessage` objects. Detects early termination when a consensus keyword like `CONSENSUS_REACHED` is returned to the supervisor. | Perfect state serializability. `AgentState` is easily exportable (e.g., for front-end rendering or debugging). Precise tracking of sequence depth via `step_index`. Demonstrates deep understanding of shared memory vs. message passing tradeoffs. |

### Key Code Invariants to Validate
- **Unknown Recipient:** The orchestrator checks `if current_msg.recipient not in self.agents`. If true, execution halts with `f"Unknown recipient: {current_msg.recipient}"`.
- **Cycle Detection:** A `msg_signature` containing `(next_msg.sender, next_msg.recipient, next_msg.content)` is generated and checked against a `seen_signatures` set. If found, execution halts with `"Cycle detected"`.
- **Max Turn Budget:** The loop from `1` to `max_turns` terminates with a `"Turn exhaustion"` reason if the budget is reached before consensus.
- **Consensus Handling:** The supervisor actively checks if `next_msg.content == "CONSENSUS_REACHED"` to gracefully return success and halt early.

## Weak vs strong by dimension

- **Architecture & Structure**: a weak answer puts routing logic inside agents (agents know each other); a strong answer keeps agents dumb message processors and the supervisor as the only router.
- **Safety & Loop Bounds**: a weak answer adds `max_turns` as an afterthought; a strong answer enumerates every halt path and can say exactly what each proves.
- **State Consistency & Consensus**: a weak answer passes one growing dict around; a strong answer separates the append-only audit log (`history`) from the shared workspace (`blackboard`) and can justify the split.

## Red flags

- No cycle detection of any kind, or cycle detection presented as sufficient alone.
- Consensus detected by substring search over arbitrary content.
- The supervisor catches agent exceptions and retries forever.
- Blackboard described as "just a dict" with no ownership model.

## Probes that separate bands

- "Name every reason your loop can exit." (3-band: two; 5-band: all four, unprompted.)
- "What happens if two agents both claim the same blackboard key?" 
- "Replay this run deterministically. What do you need to have stored?"

## Borderline calls

- Exact-string cycle detection alone sits between 2 and 3 on Safety: it catches the tested cycle but not semantic loops; award 3 only if the candidate names the limitation.
- A correct supervisor with agents that call each other directly "for convenience" caps Architecture at 2.

## Evidence to ask for

- The `seen_signatures` structure and its exact tuple.
- The `AgentState` definition and which fields are mutable.
- A walkthrough of one halted run, naming the halt reason.

*Note: band thresholds and weights in this rubric are grading artifacts for interview calibration, not measurements of any production system.*

## How to use this rubric

- Score each dimension independently; a brilliant supervisor with coupled agents still caps Architecture.
- Weigh halt-path completeness heavily: termination is the property this system exists to provide.
- Treat unprompted naming of limitations (exact-match blindness, magic-string consensus) as a strong signal in every dimension it touches.

## Calibrating borderline candidates

- When torn between bands, ask the candidate to trace a failing run end to end; the trace, not the pitch, sets the band.
- A candidate who volunteers the semantic-cycle blind spot earns the benefit of the doubt on one other dimension.
