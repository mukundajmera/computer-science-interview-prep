# Flink

Flink is a stateful stream processor that runs a job as sources, operators and sinks, orders work by event time, and recovers from failure by restoring checkpoints. This unit pairs the theory with a small stream-job model in Java and Python that shows the source, operator and sink chain, late-event handling and checkpoint recovery.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): streams, windows, event time, checkpoints and failure behavior.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Stateful stream with checkpoints](./diagrams/stateful-stream-with-checkpoints.mmd): checkpoint barriers flowing through a keyed job.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `StreamJobV2Test` and `StreamJobV3Test` in Java, and `test_stream_job_skeleton_v2.py` and `test_stream_job_skeleton_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A source, operator and sink chain that handles one record per `run` call. |
| v2 | `v2-extended` | Event-time lateness: `run_stream` (`runStream` in Java) reads events with their event time until the source is empty, and an event older than the newest event minus `allowed_lateness_ms` is late. Late events skip the operator and the sink and come back in the result. |
| v3 | `v3-optimized` | Checkpoint recovery: the job saves a checkpoint (read position and event-time state) after every N records, and a restarted job resumes from it by skipping the records already covered. Output written after the last checkpoint and before the failure is written again, as at-least-once delivery does. |
