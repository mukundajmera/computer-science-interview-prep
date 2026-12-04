# Data Partitioning

Data partitioning splits a dataset into slices, each owned by one partition chosen from a partition key, so storage and traffic spread across nodes. This unit pairs the theory with a small partitioner in Java and Python that shows hash routing, range routing, and two ways to handle a hot key.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): partitioning strategies, hot keys and skew, rebalancing, and resharding without downtime.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Partitioning and resharding](./diagrams/partitioning-resharding.mmd): how a reshard moves data.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `DataPartitionerV2Test` and `DataPartitionerV3Test` in Java, and `test_partitioner_v2.py` and `test_partitioner_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Hash partitioning with CRC32 and range partitioning over ordered ranges. |
| v2 | `v2-extended` | Dedicated placement: `pin` sends a hot key to one chosen partition, and `route` uses the pin before the hash. |
| v3 | `v3-optimized` | Write salting: `spread(key, fanout)` splits a hot key's writes over `key#0` to `key#K-1`, and `readPartitions` lists every partition a read must visit. A key is pinned or spread, never both. |
