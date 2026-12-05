# ZooKeeper

ZooKeeper is a small, highly available coordination service: a tree of znodes with ephemeral nodes, sequential names and one-shot watches. This unit pairs the theory with a leader election model, a fair distributed lock and a config watcher, in Java and Python.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the znode tree, sessions, watches, ZAB and the recipes built on top.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Ensemble write and watch](./diagrams/ensemble-write-and-watch.mmd): how a write reaches the ensemble and fires a watch.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `ZkLockV2Test` and `ConfigWatcherV3Test` in Java, and `test_zk_lock_v2.py` and `test_config_watcher_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A simulated ensemble and a leader elector: the lowest sequential ephemeral node leads. |
| v2 | `v2-extended` | A fair distributed lock: each waiter creates an ephemeral sequential node and watches only its predecessor, so release or session expiry hands the lock to the next waiter in order. |
| v3 | `v3-optimized` | A config watcher: it re-arms the one-shot watch after each event, skips repeated versions, reports a deleted node as `(None, -1)`, and supports stop, start and refresh. Stop forgets the last reported value, so a later start reports the current state again. |

## ▶️ Run

Python, from `python/`: `python3 -m pytest tests`. Java, from `java/`: compile a version folder together with its test and run it with JUnit 5.
