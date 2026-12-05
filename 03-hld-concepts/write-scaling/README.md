# Write Scaling

Write-heavy systems batch writes, buffer them in a queue, spread hot keys over partitions, and push back on producers when the database falls behind. See [THEORY.md](THEORY.md) for the techniques and the fsync math, [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions, and [the hot-key decision diagram](diagrams/hot-key-shard-split-decision.mmd).

## Code versions

The code in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `WriteBatcherTest` / `test_write_batcher.py`, v2 is `SaltedRouterV2Test` / `test_salted_router_v2.py`, v3 is `BackpressureBufferV3Test` / `test_backpressure_buffer_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A threaded batcher that flushes when the batch is full or the wait time is up, and refuses writes when its buffer is full. |
| v2 | `v2-extended` | Hot-key salting. A key past its write threshold rotates over salted names, so its writes spread over several partitions, and reads of that key visit all of them. |
| v3 | `v3-optimized` | Back-pressure with two marks. The buffer tells producers to slow down when it reaches the high mark, keeps saying so until it drains to the low mark, and rejects only when full. |

v2 and v3 are single-threaded on purpose, so each rule can be tested with exact numbers.

## Run

```bash
cd python && python3 -m pytest tests/test_salted_router_v2.py tests/test_backpressure_buffer_v3.py
```
