# MongoDB

MongoDB is a document database for data that fits an aggregate-shaped document, where the main reads and writes can be served by indexed lookups. This unit pairs the theory with a small in-memory document store in Java and Python: collections, nested fields, query operators, projection and secondary indexes.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the document model, indexes, replica sets and write concerns.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Replica set election](./diagrams/replica-set-election.mmd) and [Write concern acknowledgement](./diagrams/write-concern-acknowledgement.mmd): how a primary is chosen and when a write counts as safe.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 are named `DocumentStoreEngineV2Test` in Java and `test_document_store_engine_v2.py` in Python; the v3 tests repeat them and are named `V3` / `_v3` the same way.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Collections of documents with generated or given ids, nested field paths, the `$eq`, `$gt`, `$in` and `$elemMatch` operators, include and exclude projection, and secondary indexes that narrow equality queries. |
| v2 | `v2-extended` | Delete: `delete(collection, query)` removes every matching document, returns how many it removed, and removes each one from every index so indexed reads stay correct. An empty query matches everything. |
| v3 | `v3-optimized` | `$in` is served from the index: the matching ids are the union of the per-value index lookups, intersected with any other indexed condition. The index is skipped when the list holds a null, a non-list value, or an unhashable item. `last_scanned` (Java `getLastScanned()`) reports how many documents the last `find` examined. |
