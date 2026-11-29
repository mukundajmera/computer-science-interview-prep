# Online Code Judge — Common Interview Pitfalls

Common failure patterns when designing an Online Code Judge and stronger alternatives grounded in the `v1-basic`, `v2-extended`, and `v3-optimized` implementations.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [RUBRIC](./RUBRIC.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## 1. Running All Test Cases After an Early Failure

- **Pitfall**: Continuing to evaluate all remaining `TestCase` items after the first `WA`, `TLE`, `MLE`, or `RE` failure.
- **Why it hurts**: Wastes worker CPU and memory on doomed submissions, inflating queue wait times for other contestants during peak traffic.
- **Better**: Short-circuit immediately on the first non-`AC` verdict (as `CodeJudge.process` and `OnlineCodeJudge._process` do across `v1-v3`), reserving full-suite runs only for explicit subtask-scoring problems.

## 2. Synchronous Execution Blocking the Caller Thread

- **Pitfall**: Evaluating submissions directly inside `submit(Submission)` on the caller/API thread (as in `v1-basic` and `v2-extended` `CodeJudge`).
- **Why it hurts**: Slow or heavy submissions tie up request threads, causing HTTP timeouts and collapsing intake throughput under burst load.
- **Better**: Decouple intake from evaluation using a producer-consumer queue (`LinkedBlockingQueue` in Java / `queue.Queue` in Python) and background worker threads (`OnlineCodeJudge` in `v3-optimized`), returning `PENDING` immediately.

## 3. Swallowing Worker Exceptions or Leaving Submissions Stuck in `PENDING` / `RUNNING`

- **Pitfall**: Letting an unhandled exception kill a background `Worker` thread, or catching and ignoring exceptions inside `workerLoop` without transitioning the submission out of `PENDING` / `RUNNING`.
- **Why it hurts**: Dead workers cause the queue to back up silently, and ignored exceptions leave the caller polling `getVerdict` forever on a stuck `RUNNING` state.
- **Better**: Catch exceptions around `process(submission)` per job, record an explicit internal/runtime error verdict (or bounded retry), and keep the worker loop alive until `stop()` drains the queue cleanly.

## 4. Ignoring Sandbox and Security Isolation Boundaries

- **Pitfall**: Running untrusted user code with host `eval()`, `exec()`, `subprocess`, or `Runtime.exec()`, or assuming stdlib timeouts/resource labels act as a security sandbox.
- **Why it hurts**: Malicious submissions can read host secrets, open network sockets, fill disk, or launch fork bombs; in this codebase, `TLE` and `MLE` are strictly `LanguageRunner` adapter-reported simulations, not real isolation.
- **Better**: Keep host tests strictly on trusted fake adapters (`PythonRunner`, `JavaRunner`, `FakeRunner`) and explicitly document a separately approved VM/container boundary (filesystem, network, CPU, memory, output, and process controls) for production execution.

## 5. Non-Atomic Verdict Transitions Allowing Overwrites

- **Pitfall**: Mutating `submission.verdict` with a plain field assignment without checking terminal state or synchronizing concurrent updates (as in `v1-basic` / `v2-extended` if accessed from multiple threads).
- **Why it hurts**: Duplicate callbacks, late timeouts, or concurrent workers can overwrite a final verdict (`AC` -> `TLE` or `WA` -> `AC`), breaking leaderboard integrity.
- **Better**: Enforce single terminal transition atomically using `AtomicReference<Verdict>` with a CAS loop (`v3-optimized` Java `Submission.updateVerdict`) or a per-submission `threading.Lock` (`v3-optimized` Python `Submission.update_verdict`).

## 6. Hard-Coding Language Execution Inside `CodeJudge`

- **Pitfall**: Embedding language-specific branching and execution checks directly inside `CodeJudge.process` (as in `v1-basic`).
- **Why it hurts**: Every new language or runtime version requires editing core judging logic, risking regressions across existing languages.
- **Better**: Use the Strategy + Factory patterns via `LanguageRunner` and `RunnerFactory.getRunner` (introduced in `v2-extended`), and inject or resolve runners via the factory in `v3-optimized` as well rather than hard-coding `new FakeRunner()`.

## 7. Unbounded Submission Queues and Silent Duplicate ID Overwrites

- **Pitfall**: Using an unbounded `LinkedBlockingQueue` / `queue.Queue` and calling `submissions.put(id, submission)` without checking whether `id` already exists (both present as simplifications in `v3-optimized`).
- **Why it hurts**: A contest spike can trigger `OutOfMemoryError`, and reusing a `submissionId` overwrites the tracked `Submission` reference while an older copy is still in the queue.
- **Better**: Cap queue capacity with explicit rejection/backpressure (`429`/`503`) and use `putIfAbsent` (or locked existence check) to enforce submission ID uniqueness.

## 8. Abrupt Shutdown Dropping Queued Submissions or Leaking Threads

- **Pitfall**: Using daemon threads that terminate mid-evaluation on exit, or stopping workers without draining accepted items in `submission_queue`.
- **Why it hurts**: Accepted submissions disappear without a terminal verdict, or non-daemon threads hang process exit when `stop()` is never called.
- **Better**: Loop workers on `while (active || !queue.isEmpty())` with a timed poll (`100ms`), set `active = false` in `OnlineCodeJudge.stop()`, and `join` workers with a bounded timeout (e.g., `2000ms` / `2.0s`).

## 9. Allowing `RUNNING -> RUNNING` Re-Entry on Re-Queued Submissions

- **Pitfall**: Checking only `isTerminal(current)` when transitioning a submission to `RUNNING` (in `v3-optimized`, `PENDING` and `RUNNING` are both non-terminal, so `updateVerdict(Verdict.RUNNING)` returns `true` even if already `RUNNING`).
- **Why it hurts**: If a submission is accidentally enqueued twice, two workers can pass the `RUNNING` gate simultaneously and race to execute the same test cases.
- **Better**: Provide a dedicated `claimForExecution()` method that atomically transitions strictly `PENDING -> RUNNING` and rejects any already-`RUNNING` submission.

---

## Quick Self-Check Before You Present

1. Does your judge short-circuit immediately on the first `RE`, `TLE`, `MLE`, or `WA`?
2. Are terminal verdicts immutable against duplicate callbacks, timeouts, and concurrent workers?
3. Did you clearly distinguish the fake `LanguageRunner` simulation from a production VM/container security boundary?
4. Does your worker pool handle exceptions and `stop()` shutdown cleanly without leaking threads or dropping queued jobs?

---

## Variants and Extensions You Should Mention

1. Separate compilation stage (`CE`) before iterating over `TestCase` items.
2. Pluggable `OutputComparator` strategies (epsilon float tolerance, custom checkers).
3. Subtask / partial-scoring evaluation mode alongside fast-fail.
4. Distributed worker fleet with broker visibility timeouts and conditional database verdict writes.

---

## Cross-Links

- Pattern refresher: [01-design-patterns](../../01-design-patterns/README.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related pitfalls: [Notification Service Pitfalls](../notification-service/PITFALLS.md)
- Related pitfalls: [In-Memory Event Bus Pitfalls](../in-memory-event-bus/PITFALLS.md)
