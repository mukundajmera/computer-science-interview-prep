# Strong Answer: Online Code Judge

## Verbal Pacing Target (45 Minutes)
- **00-05 mins:** Clarifying Requirements & Scoping. Acknowledge this is a trusted fake execution-adapter simulation, not a real sandbox.
- **05-15 mins:** Entity Modeling & Strategy Pattern (Problem, Submission, Verdict, LanguageRunner).
- **15-30 mins:** Core Execution Logic & Concurrency Design (Producer-Consumer, Thread Safety in `v3-optimized`).
- **30-40 mins:** Correctness Invariants (Fast-fail Evaluation) & Complexity.
- **40-45 mins:** Production Trade-offs, Failure Traces & Review (VM/container isolation bounds).

## 1. Entity Modeling & Strategy Pattern

**Say:** "I will start by defining the core entities: `Submission`, `Problem`, `TestCase`, and a `Verdict` enum. To support multiple languages cleanly, I'll employ the Strategy Pattern with a `LanguageRunner` interface. Our simulated execution adapters will return TLE/MLE verdicts based on fake runtimes, rather than executing arbitrary files on the host."

## 2. Data Structure Rationale & Indexing Trade-offs

**Say:** "For local simulations, I'll use a `ConcurrentHashMap` to store submissions. This provides fast $O(1)$ lookups for the API. In a distributed environment, this would be replaced with an indexed database table (e.g., indexed by user and problem IDs)."

## 3. Concurrency Defense & State Synchronization

**Say:** "To avoid synchronous blocking, I will use a Producer-Consumer pattern. Submissions are enqueued into a thread-safe queue. Background worker threads poll this queue. Thread-safe maps ensure that updating a verdict from `PENDING` to `AC` is atomic and visible to callers without race conditions."

## 4. Failure Handling, VM Isolation, & Production Trade-offs

**Say:** "We must fast-fail evaluations: if a test case yields `WA` or `TLE`, we immediately halt execution of subsequent cases.
Furthermore, while this implementation simulates MLE and TLE via adapter reports, standard library timeouts are not a security sandbox. In production, we require a separately approved VM/container boundary (like Firecracker) with strict filesystem, network, CPU, memory, output, and process controls."

## Facts to Have on Call
- The pipeline: API accepts and returns immediately, queue buffers, workers poll and judge, verdict store records.
- The verdict set: AC, WA, TLE, MLE, CE, all adapter-reported and fixture-driven in this simulation.
- The state machine: pending, running, terminal; terminal verdicts are immutable against duplicate, late, or cancelling callbacks.
- Fast-fail: the first failing test case ends the run and names the verdict.
- Per-problem limits travel as data (`time_limit_ms`, `memory_limit_kb` in the example), not engine constants.

## Failure Mode to Volunteer
The stranded pending: a worker crashes mid-run with a blocking queue read, and the submission hangs in `PENDING` forever while the API reports healthy. The fix is worker-side exception handling that fails the submission loudly or re-queues it, plus monitoring on pending depth.

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| In-memory queue | Submissions lost on restart | Simulation scope; durability is the distributed-broker extension. |
| Fast-fail on first failure | Less diagnostic detail per submission | Judge compute is the scarce resource during a contest spike. |
| Fake adapters | No real code runs | Executing untrusted code needs an approved boundary that is explicitly out of this repo's scope. |

## What Not to Claim
- No real sandbox: stdlib timeouts and resource labels are simulation conveniences, never isolation.
- No verdict retraction: terminal is terminal, by requirement.
- No synchronous judging: the API never waits on execution.

## Questions to Expect and One-Line Answers
- *Why a queue?* "Acceptance and execution have different latency budgets; the queue is where they decouple."
- *Why immutable verdicts?* "Retries and late callbacks are facts of any async pipeline; the state machine absorbs them."
- *Why strategy for languages?* "The cost of a new language is the design's report card; one new adapter class is a passing grade."

## Closing Line
"A judge is a state machine with a queue in front of it and an honest boundary around it: accept fast, judge asynchronously, never let a verdict move backwards, and never call a timeout a sandbox."
