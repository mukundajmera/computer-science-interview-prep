# SQL Fundamentals

SQL databases store rows in tables, enforce keys and constraints, and answer queries with filters, joins and grouping. Indexes decide whether a lookup touches a few rows or the whole table. See [THEORY.md](THEORY.md) for the concepts and [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions.

## Code versions

The small relational engine in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `RelationalQueryEngineTest` / `test_relational_query_engine.py`, v2 is `IndexedQueryEngineV2Test` / `test_indexed_query_engine_v2.py`, v3 is `TransactionalEngineV3Test` / `test_transactional_engine_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Tables with types, primary key and unique checks, insert, update, delete, select with a predicate, a nested-loop inner join and COUNT / SUM grouping. |
| v2 | `v2-extended` | Secondary indexes. `create_index` maps a column value to row ids, `select_eq` uses it instead of scanning, and unique and primary key checks use the index too. Indexes stay correct through update and delete, and a `rows_scanned` counter shows the saving. `index_join` probes an index on the right table instead of a nested loop. |
| v3 | `v3-optimized` | Transactions on a single connection: `begin`, `commit` and `rollback` replay an undo log in reverse, restoring rows and their order. `savepoint` and `rollback_to` undo part of a transaction. A statement that fails (such as a constraint error on the third of five rows) undoes its own partial effect. |

## Run

```bash
cd python && python3 -m pytest tests/test_indexed_query_engine_v2.py tests/test_transactional_engine_v3.py
```
