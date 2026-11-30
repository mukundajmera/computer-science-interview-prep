# Pitfalls: Online Code Judge

1. **Running all test cases on WA**: A common mistake is executing all 100 test cases even if the first one fails. The judge should short-circuit and return `WA` or `TLE` immediately upon the first failure to save resources.
   - **Signal**: a `WA` verdict that arrives only after the full test suite's runtime has elapsed.
   - **Validation**: a submission wrong on case 1 of 100 finishes in roughly one case's time, and the verdict names the first failing case.

2. **Synchronous Execution**: Blocking the HTTP request/caller thread while compiling and executing code. Submissions must be handled asynchronously.
   - **Signal**: the API response time grows with judge runtime; a slow submission stalls the web tier.
   - **Validation**: submit, receive an immediate acceptance with `PENDING`, and observe the verdict arrive later via the worker path.

3. **Deadlocks in Queue**: If the queue blocks forever and background workers crash, submissions hang in `PENDING`. Graceful error handling in workers is crucial.
   - **Signal**: a growing count of `PENDING` submissions with healthy-looking API metrics.
   - **Validation**: kill a worker mid-run; its submission is retried or failed loudly, never stranded.

4. **Ignoring Sandbox/Security Isolation Boundaries**: Assuming stdlib timeouts/resource labels are a security sandbox. Candidates must understand that MLE/TLE are adapter-reported simulations here, not unproven isolation. Real isolation requires a separately approved VM/container boundary with filesystem/network/CPU/memory/output/process controls.
   - **Signal**: the words "safe because we have a timeout" anywhere in the design.
   - **Validation**: the design doc names the external boundary explicitly and marks everything inside this repo as simulation.

5. **Mutable Verdicts**: Letting a late or duplicate callback overwrite a terminal verdict, so a judged `AC` flips back to `WA` or `PENDING`.
   - **Signal**: a verdict field written unconditionally by every callback.
   - **Fix**: guard the write with the state machine: terminal states accept no further transitions (per the requirements' immutability constraint).
   - **Validation**: deliver the same callback twice and out of order; the terminal verdict stands.

6. **Language Support by If-Else**: Branching on language name inside the judge engine, so every new language edits the core.
   - **Signal**: a growing switch statement in the execution path.
   - **Fix**: the `LanguageRunner` strategy interface; new languages are new adapters, registered, not patched in.
   - **Validation**: adding a fake language touches exactly one new class and a registration line.

## Pattern Across the Six
Three failure families recur: time (blocking where you should queue, running past the first failure), state (stranded pendings, mutable verdicts), and honesty about boundaries (timeouts are not sandboxes). The first two are engineering; the third is the one interviewers weight most.

## How to Catch Each in a Review
- Find the test-case loop: does it `break` or `return` on the first non-AC verdict? No early exit is pitfall 1.
- Trace the submit endpoint: does it wait on execution? Any await of a judge result in the request path is pitfall 2.
- Look at the worker loop's exception handling: an unguarded `poll` is pitfall 3 waiting for its first crash.
- Grep for verdict writes: every one should pass through the terminal-state guard, or pitfall 5 is live.

## Prevention Checklist While Designing
1. Separate the tiers on paper first: API accepts, queue buffers, workers judge, store records.
2. Write the verdict state machine (pending, running, terminal) before any execution detail.
3. Mark every simulated component as simulated; the boundary note is a design element, not a disclaimer.

## Interview Recovery Moves
- Caught on synchronous execution: restate the decoupling, "accept fast, judge asynchronously," and move execution behind the queue.
- Caught on the sandbox question: never defend timeouts as isolation; name the external VM/container boundary and what it controls.
- Caught on verdict overwrites: state the invariant (terminal is terminal) and the one-line guard that enforces it.

## Review Questions That Expose These
- "What happens to submission 1001 when worker 2 dies mid-run?" Anything short of retry-or-fail-loud is the stranded-pending bug.
- "Which component would an attacker actually be inside if they escaped your sandbox?" If the answer involves this repo's code, the boundary was never drawn.

## Beginner vs Staff
A beginner's judge runs code. A Staff candidate's judge moves submissions through states, reports simulated verdicts honestly, and can point at the exact line where a real system would hand off to an approved isolation boundary.
