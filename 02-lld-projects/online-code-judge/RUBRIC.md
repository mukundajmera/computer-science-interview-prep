# Online Code Judge — Interview Scoring Rubric

Use this rubric to evaluate domain modeling, concurrency rigor, security-boundary awareness, and defensible trade-offs across `v1-basic`, `v2-extended`, and `v3-optimized`.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Scoring Dimensions

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| Requirements and security-boundary clarity | 20% | Assumes host `eval`/`subprocess` + stdlib timeouts are a safe sandbox; skips verdict lifecycle | Clarifies verdicts (`AC`, `WA`, `TLE`, `MLE`, `CE`, `RE`) and async execution; mentions containers briefly | Explicitly bounds trusted fake `LanguageRunner` simulation vs. external VM/container sandbox (filesystem, network, CPU, memory, output, PID controls) and terminal verdict rules |
| Domain modeling and extensibility | 20% | Hard-codes language and evaluation logic inside a single `CodeJudge` class | Separates `Problem`, `TestCase`, `Submission`, and `Verdict`, with partial coupling to runner selection | Clean Strategy + Factory boundaries (`LanguageRunner`, `PythonRunner`/`JavaRunner`/`FakeRunner`, `RunnerFactory`, `ExecutionResult`) plus hooks for custom checkers and compile steps |
| Behavioral correctness and state machine | 25% | Evaluates all test cases after a failure or allows terminal verdicts to be overwritten | Fast-fails on first non-`AC` verdict on happy path, but misses concurrent or duplicate transition edge cases | Fast-fail evaluation with atomic single-write terminal `Verdict` (`AtomicReference` CAS / lock), strict `PENDING -> RUNNING` claim, and safe missing-problem handling |
| Concurrency, queueing, and lifecycle | 20% | Blocks caller thread synchronously or leaks worker threads on shutdown/exceptions | Uses producer-consumer queue (`LinkedBlockingQueue` / `queue.Queue`) and worker pool, but ignores bounded capacity or worker crashes | Thread-safe `ConcurrentHashMap` / locked stores, graceful drain on `stop()`, exception-safe `workerLoop`, bounded queue backpressure, and duplicate submission ID protection |
| Code quality, testing, and trade-offs | 15% | Unclear APIs, no complexity analysis, confuses local simulation with production verification | Walks through `v1` -> `v3` evolution and basic tests; light on failure traces | Crisp walkthrough referencing real classes, deterministic fake-adapter tests across all verdicts, and explicit trade-offs with labeled sizing assumptions |

---

## Level Calibration

| Level | Criteria | Example Case |
|---|---|---|
| **L4 (Good)** | Intuitive minimum example. Working synchronous code judge with hardcoded languages. | Implements `v1-basic` (`CodeJudge`, `Problem`, `Submission`, `TestCase`, `Verdict`) correctly; fast-fails test cases on first `WA`/`RE`/`TLE`/`MLE`. |
| **L5 (Strong)** | Clean Strategy Pattern & trade-offs. Asynchronous queue with proper producer-consumer setup and graceful shutdown. | Implements `v2-extended` (`LanguageRunner`, `RunnerFactory`, `ExecutionResult`) and `v3-optimized` (`OnlineCodeJudge`, `Worker`, `stop`). Explains in-memory map vs. distributed DB trade-offs. |
| **L6/L7 (Staff)** | Failure trace with assumptions. Prevents concurrent state corruption. Distinguishes adapter simulations from deployed sandbox isolation. | Identifies `RUNNING -> RUNNING` re-entry, unbounded queue risks, worker crash recovery, and clearly bounds VM/container isolation outside standard library limits. |

---

## Red Flags vs. Green Flags

### Red Flags (Cap Score When Present)
- Proposes executing user-submitted code on the host via `eval`, `exec`, or raw `subprocess` with only a stdlib timeout as "security."
- Runs every `TestCase` in a problem even after the first `WA`, `TLE`, `MLE`, or `RE`.
- Evaluates submissions synchronously on the intake thread in the final design.
- Allows duplicate callbacks, cancellations, or late timeouts to overwrite a terminal `Verdict`.
- Lets uncaught worker exceptions kill background threads or ignores graceful queue drain on `stop()`.

### Green Flags (Strong Hire Signals)
- Explicitly states that `TLE`/`MLE` in `PythonRunner` / `FakeRunner` are deterministic adapter-reported simulations and specifies the production VM/container boundary (cgroups, namespaces, read-only rootfs, no network, seccomp).
- Protects `Submission.updateVerdict` with `AtomicReference<Verdict>` CAS (Java) or a per-submission lock (Python) and identifies tightening `PENDING -> RUNNING` claims.
- Discusses separating a one-time compile phase (`CE`) from per-test-case execution and adding pluggable `OutputComparator` strategies.
- Spots that `v3-optimized` `LinkedBlockingQueue` / `queue.Queue` is unbounded and explains backpressure + distributed worker scaling with labeled arithmetic.
- Writes deterministic tests covering `AC`, `WA`, `TLE`, `MLE`, `RE`, `CE`, terminal verdict immutability, and clean `stop()`.

---

## Hard Gates (Failing Any Gate Caps Score)

1. Treats host execution or stdlib timeouts as a valid security sandbox.
2. No fast-fail short-circuit on non-`AC` test case verdicts.
3. No asynchronous producer-consumer decoupling in the optimized design.
4. No atomic protection preventing terminal `Verdict` overwrites.

---

## Cross-Links

- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Pattern recap: [01-design-patterns](../../01-design-patterns/README.md)
- Theory recap: [00-theory](../../00-theory/README.md)
- Related LLD rubric: [Parking Lot Rubric](../parking-lot/RUBRIC.md)
- Related LLD rubric: [Notification Service Rubric](../notification-service/RUBRIC.md)
