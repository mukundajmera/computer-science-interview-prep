# CAP Theorem

CAP theorem frames what a distributed system does during a network partition: it cannot give every request both a linearizable read and an answer. This unit pairs the theory with a small simulator in Java and Python that shows the CP or AP choice.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the CAP trade-off, the CA myth, partitions versus crashes, and operation-scoped decisions.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Partition decision](./diagrams/partition-decision.mmd): the decision flow during a partition.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `CapSystemV2Test` and `CapSystemV3Test` in Java, and `test_cap_mode_v2.py` and `test_cap_mode_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | One CP or AP mode for the whole system. |
| v2 | `v2-extended` | The mode is chosen per operation: a default plus per-operation overrides, so one system can be CP for billing and AP for a feed. |
| v3 | `v3-optimized` | A staleness bound for AP operations: a stale read is served only while the partition is younger than the bound, then it is rejected. CP operations are unchanged. |
