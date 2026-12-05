# SQL vs NoSQL

Choosing a store starts from the workload: transactions, joins, schema change, scale and access pattern. See [THEORY.md](THEORY.md) for the storage families and trade-offs, [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions, and [the decision tree](diagrams/storage-choice-decision-tree.mmd).

## Code versions

The store-selection code in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `StoreSelectorTest` / `test_store_selector.py`, v2 is `RankedStoreSelectorV2Test` / `test_ranked_store_selector_v2.py`, v3 is `CapacityPlannerV3Test` / `test_capacity_planner_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Four yes/no needs pick SQL or NoSQL with fixed rules. |
| v2 | `v2-extended` | Five storage families (relational, document, key-value, wide-column, graph) are scored against seven needs. The result is a ranking with the points behind each score, and ties keep a fixed order so no needs picks relational. |
| v3 | `v3-optimized` | Capacity planning from numbers. Reads per second, writes per second and data size are checked against node limits with headroom, and the plan gives shards for writes and data and read replicas per shard. |

## Run

```bash
cd python && python3 -m pytest tests/test_ranked_store_selector_v2.py tests/test_capacity_planner_v3.py
```
