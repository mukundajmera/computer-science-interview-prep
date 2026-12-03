# Job Scheduler - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies one-time vs recurring jobs, pause/resume/cancel, retry, and observability scope |
| Domain model quality | 20% | Separates job definition, trigger, run attempt, worker pool, retry policy, and DLQ |
| Coordination correctness | 25% | Uses bounded producer-consumer handoff with explicit saturation behavior |
| Failure handling | 25% | Enforces retry caps, terminal states, dead-letter handoff, and safe recovery semantics |
| Extensibility and communication | 15% | Explains v1 to v3 evolution toward metrics, leases, recovery, and distributed ownership |

### What each level looks like

**Requirements clarity.** Weak: starts coding a loop. Solid: asks about recurring jobs and retries. Strong: also asks what happens to dependents when a parent fails and whether pause is needed.

**Domain model quality.** Weak: one class with a list of jobs. Solid: separate job, store and executor. Strong: adds a clock interface, a retry policy and a status enum with validated moves.

**Coordination correctness.** Weak: unbounded queue, threads polling with no lock. Solid: a priority queue ordered by due time and a worker pool. Strong: exactly one worker takes a due job, saturation behavior is chosen and explained.

**Failure handling.** Weak: retries forever. Solid: a retry cap and a failed state. Strong: shows what happens when the retry cannot be queued, and how a dependent is held back.

**Extensibility and communication.** Weak: cannot say what changes for many machines. Strong: describes leases, idempotent handlers and a persistent store, and says the in-memory version loses all jobs on a crash.

### Worked scoring example

A candidate with a clean bounded queue and a retry cap but no answer for a dropped retry might get 4 out of 5 on failure handling (illustrative). Naming the dropped-retry case and a fix moves it to 5.

## Performance bands
- `1/5`: single loop with mixed responsibilities and undefined failure paths.
- `3/5`: functional scheduler with retries but weak concurrency boundaries.
- `5/5`: strong coordination model, deterministic transitions, and scalable evolution story.

- `4/5`: everything in `3/5`, plus a bounded queue with an explicit full-queue rule and a retry cap that ends in a terminal state.
- A candidate who claims pause, resume or dead-letter behavior should be asked to point at the code, because the v1 code has none of them.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Concurrency in LLD](../../00-theory/system-design-fundamentals/concurrency-in-lld.md)
