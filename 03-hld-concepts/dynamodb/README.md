# DynamoDB

DynamoDB is a key-value and document store that spreads items across partitions by partition key and keeps them sorted by sort key inside a partition. This unit pairs the theory with a small table model in Java and Python that shows keyed reads, range queries, global secondary indexes, conditional writes and an index that updates asynchronously.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): data model, partitioning, indexes and capacity.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Key routing and replication](./diagrams/key-routing-and-replication.mmd): how a key reaches its partition and replicas.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `DynamoDbV2Test` and `DynamoDbV3Test` in Java, and `test_dynamodb_v2.py` and `test_dynamodb_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A table of items keyed by partition key and sort key, with get, put, delete, partition query, sort-key range query, scan paging and a global secondary index. |
| v2 | `v2-extended` | Conditional writes: `put_item_if` (`putItemIf` in Java) writes only if the item is absent, or if the item exists and every expected attribute matches, and returns whether it wrote. |
| v3 | `v3-optimized` | An asynchronous index: writes and deletes queue index updates, `apply_gsi_updates` (`applyGsiUpdates` in Java) applies them oldest first, and `query_gsi` reads only what has been applied, as an eventually consistent index does. |
