# MySQL

MySQL is a relational database for transactional workloads, with InnoDB as its default storage engine. This unit pairs the theory with a small InnoDB simulator in Java and Python: buffer pool, redo and undo logs, MVCC reads, row locks, and commit and rollback.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the InnoDB mental model, data modeling, isolation, scaling, and failure modes.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Primary replica and write path](./diagrams/primary-replica-and-write-path.mmd): how a write moves from redo log to replicas.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `InnoDBEngineSimulatorV2Test` / `InnoDBEngineSimulatorV3Test` in Java and `test_innodb_engine_simulator_v2.py` / `test_innodb_engine_simulator_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | An in-memory InnoDB sketch: an LRU buffer pool with dirty pages and flush, redo and undo logs, MVCC snapshot reads, row locks with timeout, and commit and rollback. |
| v2 | `v2-extended` | Per-transaction isolation levels: `start_transaction(isolation)` (Java `startTransaction(String)`) accepts `REPEATABLE READ` (the default, v1 behavior) or `READ COMMITTED`, where every read sees the latest committed version, including one from a younger transaction. |
| v3 | `v3-optimized` | Crash recovery: `commit` appends a COMMIT record to the redo log, and `recover()` replays the log after a simulated crash, applying only the WRITE entries of committed transactions to disk and dropping the buffer pool. |
