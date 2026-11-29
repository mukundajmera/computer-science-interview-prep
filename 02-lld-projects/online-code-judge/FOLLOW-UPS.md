# Online Code Judge — Follow-Up Questions

Use these variants to probe architecture, concurrency, security-boundary, and scaling depth after the baseline Online Code Judge design. Questions are grouped by difficulty and reference the real `v1-basic`, `v2-extended`, and `v3-optimized` classes.

> Related: [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) · [PITFALLS](./PITFALLS.md) · [RUBRIC](./RUBRIC.md)

---

## Core (L4)

### 1. How would you add a new language (such as C++ or Go) without modifying `CodeJudge` / `OnlineCodeJudge`?

- Implement the `LanguageRunner` interface (`ExecutionResult execute(String code, String input)` in Java / `execute(self, code: str, input_str: str) -> ExecutionResult` in Python), following how `v2-extended` defines `PythonRunner` (and `JavaRunner` in Python) and `v3-optimized` defines `FakeRunner`.
- Register the new runner in `RunnerFactory.getRunner(language)` (or a `Map<String, Supplier<LanguageRunner>>` registry) and note that `v3-optimized` Java currently instantiates `new FakeRunner()` directly in `process`, so routing through `RunnerFactory` keeps language selection open for extension without touching the evaluation loop.

### 2. Why should the judge distinguish `CE` (Compilation Error) from `RE` (Runtime Error) before running test cases?

- In `v1-basic`, `v2-extended`, and `v3-optimized`, `CodeJudge.process` / `OnlineCodeJudge._process` loops over `problem.getTestCases()` and returns `RE` on `res.isError()`, while only using `CE` when `problem == null`.
- For compiled languages, compilation happens **once** per submission before any `TestCase` executes. Separating a `compile(code)` step (or returning a compile-stage status in `ExecutionResult`) avoids repeating compilation `T` times across `T` test cases and reports `CE` cleanly.

### 3. How would you support custom output checkers (e.g., floating-point tolerance or multiple valid answers)?

- Currently `v2-extended` and `v3-optimized` check exact string equality (`!res.getOutput().equals(tc.getExpectedOutput())` / `res.output != tc.expected_output`).
- Introduce an `OutputComparator` strategy attached to `Problem` (defaulting to exact/trimmed string comparison), with pluggable implementations for epsilon float comparison, whitespace-normalized comparison, or custom problem-specific validators.

---

## Intermediate (L5)

### 4. How does `v3-optimized` prevent duplicate callbacks, cancellations, or worker races from overwriting a terminal `Verdict`?

- In `v3-optimized` Java, `Submission` stores `AtomicReference<Verdict>` and uses a CAS loop inside `updateVerdict(Verdict newVerdict)` that rejects updates once `isTerminal(current)` is true (any state other than `PENDING` or `RUNNING`). Python `v3-optimized` enforces the same invariant under `self._lock` in `Submission.update_verdict`.
- To also prevent two workers from evaluating the same submission concurrently, `process` checks `if (!submission.updateVerdict(Verdict.RUNNING)) return;` — however, note that in `v3-optimized`, `isTerminal(RUNNING)` is `false`, so two workers could both transition `RUNNING -> RUNNING` if a submission were queued twice. Tightening `Submission.claimForExecution()` to CAS strictly `PENDING -> RUNNING` closes that race.

### 5. How would you bound `submission_queue` / `LinkedBlockingQueue` and handle backpressure during a contest spike?

- Both `v3-optimized` Java (`new LinkedBlockingQueue<>()`) and Python (`queue.Queue()`) currently use unbounded queues, so a traffic burst can exhaust heap memory.
- Pass an explicit max capacity (e.g., `new LinkedBlockingQueue<>(maxQueueSize)`), reject or rate-limit excess `submit()` calls with a clear backpressure status (such as HTTP 429 / 503), and expose queue-depth metrics to drive worker autoscaling.

### 6. How would you support per-submission cancellation and stuck-worker timeouts?

- Add a `CANCELLED` terminal `Verdict` and a monotonic `attemptGeneration` counter on `Submission`.
- If a user cancels while `PENDING`, atomically transition `PENDING -> CANCELLED` so workers skip it immediately on dequeue (`claimForExecution` fails). If already `RUNNING`, signal the external sandbox runner to terminate the execution handle; any late callback carrying a stale generation is rejected because `isTerminal` is already true.

### 7. How would you add partial scoring (subtasks / test-case points) without breaking fast-fail mode?

- Add a `JudgeMode` policy on `Problem` (`FAST_FAIL` vs. `SUBTASK_SCORING`).
- In `FAST_FAIL` mode (current `v1-v3` behavior), stop immediately on the first non-`AC` `TestCase`. In `SUBTASK_SCORING` mode, group `TestCase` items into `Subtask` objects with point weights, fast-fail within a failed subtask, continue independent subtasks, and record per-test-case `ExecutionResult` telemetry plus an aggregate score on `Submission`.

---

## Advanced / Staff (L6+)

### 8. How would you distribute workers across multiple machines?

- Replace the in-memory `LinkedBlockingQueue` / `queue.Queue` with a durable message broker (such as Kafka or RabbitMQ) and replace the in-memory `problems` and `submissions` maps with persistent storage (e.g., PostgreSQL/DynamoDB for submission metadata and object storage for large test-case files).
- Stateless API nodes accept `submit()`, persist `Submission` as `PENDING`, publish the `submissionId` to the broker, and return `202 Accepted`. Remote worker nodes pull jobs, fetch cached test cases, run them in isolated sandboxes, and perform a conditional write (`WHERE verdict IN ('PENDING', 'RUNNING')`) to commit the terminal verdict once.

### 9. How do you safely handle malicious submissions (infinite loops, fork bombs, or resource exhaustion attacks)?

- As documented in `LanguageRunner` and `PROBLEM.md`, standard-library timeouts and adapter-reported `timeTakenMs` / `memoryUsedKb` values are **simulations, not a security sandbox** — never execute untrusted code via host `eval`, `exec`, compilers, or shell commands.
- Production execution requires a separately approved external VM or container boundary (such as Firecracker microVMs or hardened containers with gVisor/Kata) enforcing:
  - **Filesystem:** Read-only rootfs and ephemeral size-capped scratch directory.
  - **Network:** Fully air-gapped network namespace (no egress/ingress).
  - **CPU/Memory/PIDs:** Strict cgroups limits (`cpu.max`, `memory.max`, `pids.max` to block fork bombs) and `seccomp-bpf` syscall filters.
  - **Output & Wall Time:** Bounded stdout/stderr pipe limits and a supervisor kill switch that forcefully terminates runaway processes and maps the exit status to `TLE` or `MLE`.

### 10. How would you scale and size the worker fleet for peak coding contest traffic?

- Size capacity with explicit labeled assumptions and arithmetic:
  - Assume a contest peak of 500 submissions/sec, an average of 20 test cases per submission (10 executed on average due to fast-fail), and 50 ms average execution time per test case = `0.5 s` per submission.
  - Required concurrent worker slots = `500 submissions/sec * 0.5 s = 250` active workers at 100% utilization, or `250 / 0.70 ~= 358` workers targeting 70% headroom.
- Auto-scale worker pools based on broker queue depth and p95 wait latency, prioritize live contest queues over practice queues, and pre-warm sandbox images + read-only test-case caches on worker hosts.

### 11. How do you prevent a duplicate submission ID or lost worker crash from leaving a submission stuck in `PENDING` or `RUNNING`?

- In `v3-optimized`, `submit` overwrites `submissions.put(submission.getId(), submission)` without checking for duplicate IDs, and if a worker dies mid-evaluation, the submission remains `RUNNING` forever.
- Use `putIfAbsent` on `submissions` to reject duplicate submission IDs idempotently, and in distributed workers attach a visibility timeout / lease to each claimed job so a watchdog re-queues stale `RUNNING` submissions whose worker heartbeat expired (while conditional verdict writes prevent the dead worker from overwriting a newer attempt).

---

## Follow-Up Scoring Signals

1. Candidate clearly separates the trusted fake `LanguageRunner` simulation from a production VM/container security sandbox.
2. Candidate spots subtle concurrency gaps in `v3-optimized` (e.g., `RUNNING -> RUNNING` re-entry, unbounded queue, `submit` overwriting duplicate IDs).
3. Candidate uses explicit assumptions and arithmetic when sizing queues/workers and preserves `Submission` terminal-verdict immutability when scaling out.

---

## Cross-Links

- Approach flow: [APPROACH](./APPROACH.md)
- Strong answer walkthrough: [STRONG-ANSWER](./STRONG-ANSWER.md)
- Related queue/worker set: [Notification Service Follow-Ups](../notification-service/FOLLOW-UPS.md)
- Related messaging/backpressure set: [In-Memory Event Bus Follow-Ups](../in-memory-event-bus/FOLLOW-UPS.md)
- Pattern library: [01-design-patterns](../../01-design-patterns/README.md)
