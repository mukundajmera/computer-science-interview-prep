# Rubric: Online Code Judge

Evaluates behavior and defensible trade-offs.

| Level | Criteria | Example Case |
|---|---|---|
| **L4 (Good)** | Intuitive minimum example. Working synchronous code judge with hardcoded languages. | Implements `v1-basic` correctly. fast-fails test cases on first WA/RE/CE. |
| **L5 (Strong)** | Clean Strategy Pattern & Trade-offs. Asynchronous queue used with proper producer-consumer setup and graceful shutdown. | Implements `v2-extended` and `v3-optimized`. Explains in-memory hash map vs distributed DB trade-offs. |
| **L6/L7 (Staff)** | Optional failure trace with assumptions. Handles concurrent state corruption. Distinguishes simulations/proof sketches from deployed systems/formal verification. | Identifies deadlocks, handles worker thread exceptions, clearly bounds VM/container isolation outside of standard library limits. |

## Weak vs Strong by Dimension
- **Execution model:** weak answers run everything synchronously in the request; strong answers accept fast, queue, and judge asynchronously.
- **Language support:** weak answers branch on language names; strong answers define a `LanguageRunner` strategy interface so new languages are new adapters.
- **Verdict integrity:** weak answers let any callback write the verdict; strong answers enforce the pending/running/terminal state machine, so terminal verdicts are immutable.
- **Resource policy:** weak answers run all test cases to the end; strong answers fast-fail on the first WA/RE/CE/TLE and can say what that saves during a contest spike.
- **Boundary honesty:** weak answers call stdlib timeouts a sandbox; strong answers name the separately approved VM/container boundary and mark everything here as simulation.

## Red Flags
- An HTTP handler that waits for a verdict.
- A verdict field overwritten by whichever callback arrives last.
- "It's safe because we time it out."
- A switch statement on language inside the engine core.
- Workers with no crash handling: silent `PENDING` buildup.

## Mid-Interview Probes
- "Walk a submission from POST to verdict, naming every queue and state transition." Strong answers produce: accepted, `PENDING`, dequeued, running, terminal, immutable.
- "A callback arrives twice, once as WA and once as AC." The terminal guard decides; the strong answer says which write wins and why.
- "Where exactly does untrusted code run in production?" In a separately approved boundary with filesystem, network, CPU, memory, output, and process controls; never in this process.

## Evidence to Ask For
- The line where the submit handler returns before judging starts.
- The terminal-state guard on the verdict write, in code.
- The sentence in the design that marks the adapter as simulation and names the external boundary.
- The early exit in the test-case loop.

## What "Trade-offs" Means Here
Each L5+ claim should arrive with its cost: the in-memory queue is simple but loses submissions on restart; the distributed broker survives but adds delivery duplicates the verdict guard must absorb; fast-fail saves compute but reports less diagnostic detail per submission. Naming the cost is the difference between a pattern and a decision.

## Anchoring a Score
The L5/L6 line is the concurrency-and-honesty pair: producer-consumer with graceful worker failure on one side, and an explicit simulation-versus-isolation boundary on the other. A candidate strong on both is Staff-track even if the data structures are plain.

## Common Borderline Calls
- Asynchronous queue but blocking `take()` with no shutdown path: L5 minus; graceful shutdown is part of the pattern, not polish.
- Fast-fail implemented but all limits global constants: credit the policy, note that per-problem limits (as in the example's `time_limit_ms`/`memory_limit_kb`) are the L5 shape.

Rubric levels and example cases are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Evidence Weighting
Boundary honesty is binary: a candidate either knows stdlib timeouts are not isolation or does not, and no amount of clean queue code compensates for claiming they are. Weight it as a gate for L6/L7, not a percentage.

## Beginner vs Staff
A beginner builds a compiler wrapper. A Staff candidate builds a state machine with a queue in front of it, and says the word "simulated" precisely where the security boundary begins.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
