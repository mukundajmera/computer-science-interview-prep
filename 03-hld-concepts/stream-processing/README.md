# Stream Processing

Stream processing turns an unbounded flow of events into windowed results. See [THEORY.md](THEORY.md) for the model, [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions, [exactly-once semantics](exactly-once-semantics.md), [watermarks and event time](watermarks-and-event-time.md), and [the event-time pipeline diagram](diagrams/event-time-pipeline.mmd).

## Code versions

The windowing code in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `SlidingWindowAggregatorTest` / `test_sliding_window_aggregator.py`, v2 is `SessionWindowAggregatorV2Test` / `test_session_window_aggregator_v2.py`, v3 is `CheckpointedAggregatorV3Test` / `test_checkpointed_aggregator_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Sliding windows over event time with a watermark and allowed lateness. |
| v2 | `v2-extended` | Session windows per key. A session grows while events arrive within the gap, sessions that overlap merge, and a session closes when the watermark passes its end plus lateness. |
| v3 | `v3-optimized` | Tumbling windows with checkpoints. `snapshot()` and `restore()` save the state, and event ids are deduplicated per window, so replaying the source after a crash gives the same totals when no watermark advance happens between the snapshot and the replay. |

## Run

```bash
cd python && python3 -m pytest tests/test_session_window_aggregator_v2.py tests/test_checkpointed_aggregator_v3.py
```
