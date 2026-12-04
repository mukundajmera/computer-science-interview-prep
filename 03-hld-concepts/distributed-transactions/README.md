# Distributed Transactions

A distributed transaction keeps several services or databases in step, so either every one applies a change or none does. This unit pairs the theory with a two-phase commit coordinator and a saga orchestrator in Java and Python, and adds commit retries.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): two-phase commit, sagas, and their trade-offs.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 are named `TwoPhaseCommitV2Test` in Java and `test_two_phase_commit_v2.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A two-phase commit coordinator with a write-ahead log, and a saga orchestrator that compensates finished steps in reverse. |
| v2 | `v2-extended` | Commit retries: once every participant has voted yes, a commit that fails or throws is retried up to `max_commit_retries` more times (default 2) and each retry is written to the log. |
