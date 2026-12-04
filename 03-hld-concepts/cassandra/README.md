# Cassandra

Cassandra is a masterless wide-column database built for high write throughput: rows live in partitions, deletes are writes, and the newest timestamp wins. This unit pairs the theory with a small table model in Java and Python that shows tombstones and their cleanup.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the data model, the write path, tombstones, and when to pick Cassandra.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Write path and compaction](./diagrams/write-path-compaction.mmd): how a write reaches disk and how compaction merges it.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `CassandraConceptV2Test` and `CassandraConceptV3Test` in Java, and `test_cassandra_concept_v2.py` and `test_cassandra_concept_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | An in-memory table with partitions, clustering order and a delete that removes the row in place. |
| v2 | `v2-extended` | Deletes become tombstones and writes carry timestamps: the newest write wins, a tombstone wins a tie, and a late old write cannot bring back a deleted row. |
| v3 | `v3-optimized` | Compaction with a gc grace period: `compact(now, gcGrace)` purges tombstones that are old enough. A purge frees space but lets a late old write bring the row back. |
