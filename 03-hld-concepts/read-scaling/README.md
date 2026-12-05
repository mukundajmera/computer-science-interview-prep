# Read Scaling

Read scaling keeps user-facing reads fast and reliable as traffic grows much faster than writes, by combining replication and caching so the same data can be served at high QPS without overloading the primary database. This unit's code simulates a read-replica router: it sends writes to the primary and spreads reads over replicas that are healthy, fresh enough, and caught up on the reader's own writes.

## Code versions

The read replica router in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `ReadReplicaRouterTest` / `test_read_replica_router.py`, v2 is `ReadReplicaRouterV2Test` / `test_read_replica_router_v2.py`, v3 is `ReadReplicaRouterV3Test` / `test_read_replica_router_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Round-robin reads over replicas that are healthy and under a lag threshold, writes always to the primary, and a time-based read-your-writes guard: after a write, the user's reads skip replicas whose lag is older than the write. |
| v2 | `v2-extended` | A selectable routing strategy: `round_robin` (the v1 behavior) or `least_lag`, which sends every read to the eligible replica with the smallest lag, keeping list order on ties. Unknown strategies are rejected. |
| v3 | `v3-optimized` | Read-your-writes tokens: every write issues a token, replicas report how far they have replayed, and a user's reads only go to replicas that have replayed that user's last write (otherwise the primary). |


See [THEORY.md](./THEORY.md) for the full read-scaling ladder and the consistency trade-offs, and [INTERVIEW-QA.md](./INTERVIEW-QA.md) for interview-style questions.
