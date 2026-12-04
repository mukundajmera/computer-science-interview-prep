# Distributed Coordination

Distributed coordination is how separate processes agree on who may act, for example which one holds a lock or leads a job, even when clocks drift and processes pause. This unit pairs the theory with a lease-based lock service in Java and Python that shows fencing tokens.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): leases, fencing tokens, leader election, and coordination services.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 are named `DistributedLockV2Test` in Java and `test_distributed_lock_v2.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A lease lock server that hands out a fencing token with each grant, and a client with a heartbeat that renews the lease. |
| v2 | `v2-extended` | Fencing enforcement: `FencedStore` remembers the highest token per key and rejects a write with an older token, so an expired holder cannot overwrite the new holder. The server also takes a clock so expiry can be tested without sleeping. |
