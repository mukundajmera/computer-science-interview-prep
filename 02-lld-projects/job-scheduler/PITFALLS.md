# Job Scheduler - Common Pitfalls

## Common pitfalls
1. Combining schedule computation and execution side effects in one method.
2. Allowing illegal transitions such as `SUCCESS -> RUNNING`.
3. Unbounded queue growth under producer bursts.
4. Retry policies without a cap, backoff boundary, or dead-letter terminal state.
5. Using wall clock directly in tests, creating flaky trigger and retry behavior.

### More mistakes, with signs and fixes

6. **Off-by-one on retries.** In v1 `max_retries` counts retries, not attempts, so `max_retries = 2` means three runs. Notice it when a test expects two runs. Fix: say "attempts = retries + 1" aloud.
7. **Losing a retry silently.** When the queue is full the v1 retry is dropped and the job stays `RETRYING`. Notice it by a job that never finishes. Fix: a terminal state or a separate retry buffer.
8. **Cancelling a running job.** `cancelJob` accepts `CREATED`, `SCHEDULED` and `RETRYING`, and returns false for `RUNNING`. Candidates assume cancel always works. Fix: state which states can be cancelled and what the caller sees.
9. **Waiting for a failed parent.** A child of a `FAILED` parent stays in `CREATED` forever. Fix: name it as a deliberate rule and say who cleans it up.
10. **Checking cycles on the whole graph.** `hasCycle` walks every stored job, not only the new one, so each submit costs O(V + E). That is fine for an interview, but say it.

Candidates make these mistakes because they design the success path first. Ask what happens on the third failure, on a full queue and on a failed parent before you code.

## Why these fail interviews
- They hide correctness risks that appear under load.
- They make failure behavior impossible to reason about.
- They weaken confidence in deterministic tests and production-readiness.

## Mitigations
- Centralize transition validation in one state manager.
- Use a bounded queue and explicit admission policy.
- Keep trigger, retry/backoff, worker, and dead-letter behavior behind separate abstractions.
- Capture attempt metadata before deciding retry or DLQ handoff.
- Inject a clock/time source for deterministic tests.

- Write one test for each unhappy path: third failure, full queue on retry, failed parent, cancel of a running job.
- Log the status and attempt count on every move, so a stuck `RETRYING` job is visible.

- Say out loud which behavior is in the code and which is a design idea, so the interviewer can tell them apart.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Concurrency in LLD](../../00-theory/system-design-fundamentals/concurrency-in-lld.md)
