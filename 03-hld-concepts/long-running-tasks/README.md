# Long-Running Tasks

Long-running tasks split request acceptance from heavy execution. The caller submits work, gets a task ID at once, and polls for status, progress or cancellation while a worker runs it. This unit pairs the theory with a small task tracker in Java and Python.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): why heavy work leaves the request path, workers, retries and status tracking.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Submit, poll and worker lifecycle](./diagrams/submit-poll-worker-lifecycle.mmd): how a task moves from submit to a final state.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `TaskTrackerV2Test` and `TaskTrackerV3Test` in Java, and `test_task_tracker_v2.py` and `test_task_tracker_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A tracker that runs submitted tasks on worker threads, reports status and progress, supports cancel, and shuts down cleanly. |
| v2 | `v2-extended` | Retry on failure: `submit_task` (`submitTask` in Java) takes `max_retries`. A failed attempt runs again, progress restarts at 0, `attempts` counts the runs, and a cancelled task is not retried. A negative value is rejected. |
| v3 | `v3-optimized` | Purge of old finished tasks on top of v2 retries: finished tasks get a `finished_at` time, and `purge_finished` removes those older than a given age and returns how many it removed. Running tasks are never removed. The clock can be injected. |
